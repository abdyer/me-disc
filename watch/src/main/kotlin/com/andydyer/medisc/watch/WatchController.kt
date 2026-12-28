package com.andydyer.medisc.watch

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.VibratorManager
import com.andydyer.medisc.shared.Feedback
import com.andydyer.medisc.shared.SystemClock
import com.andydyer.medisc.shared.WatchApp
import com.andydyer.medisc.shared.WatchView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Connects the rules to the parts of Android. All rules run on one background thread, because each
 * tap goes into a file before the screen shows the result.
 */
class WatchController(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Executors.newSingleThreadExecutor().asCoroutineDispatcher())
    private val link = DataLayerLink(context, BuildConfig.VERSION_CODE)
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator
    private val power = context.getSystemService(PowerManager::class.java)
    private val app by lazy {
        WatchApp(
            appVersion = BuildConfig.VERSION_CODE,
            store = FileWatchStore(File(context.filesDir, "watch.json")),
            link = link,
            clock = SystemClock,
            newId = { UUID.randomUUID().toString() },
            feedback = ::vibrate,
        )
    }

    private val mutableView = MutableStateFlow<WatchView?>(null)

    /** Null until the app reads its data. */
    val view: StateFlow<WatchView?> = mutableView

    init {
        update { onBatterySaver(power.isPowerSaveMode) }
        link.listen(
            onSync = { version, sync -> update { onSync(version, sync) } },
            onConnection = { connected -> update { onConnection(connected) } },
        )
        val batterySaver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = update { onBatterySaver(power.isPowerSaveMode) }
        }
        val change = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        context.registerReceiver(batterySaver, change, Context.RECEIVER_NOT_EXPORTED)
    }

    /** Runs a tap, saves it, and then shows the new state. */
    fun update(tap: WatchApp.() -> Unit) {
        scope.launch {
            app.tap()
            mutableView.value = app.view()
        }
    }

    /** One short: saved. Two short: ready, or something needs a look. Two long: a problem. */
    private fun vibrate(feedback: Feedback) {
        val pattern = when (feedback) {
            Feedback.SAVED -> longArrayOf(0, 60)
            Feedback.READY -> longArrayOf(0, 60, 120, 60)
            Feedback.PROBLEM -> longArrayOf(0, 500, 200, 500)
        }
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }
}
