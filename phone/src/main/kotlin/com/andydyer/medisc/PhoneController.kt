package com.andydyer.medisc

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.andydyer.medisc.data.MeDiscDatabase
import com.andydyer.medisc.data.RoomPhoneStore
import com.andydyer.medisc.platform.DataLayerLink
import com.andydyer.medisc.platform.PhoneGps
import com.andydyer.medisc.platform.Vibrations
import com.andydyer.medisc.shared.PhoneApp
import com.andydyer.medisc.shared.PhoneView
import com.andydyer.medisc.shared.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Connects the rules to the parts of Android. All rules run on one background thread, because each
 * tap goes into the database before the screen shows the result.
 */
class PhoneController(context: Context) {
    private val thread = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + thread)
    private val link = DataLayerLink(context, BuildConfig.VERSION_CODE)
    private val app: PhoneApp by lazy {
        val database = Room.databaseBuilder<MeDiscDatabase>(context, MeDiscDatabase.FILE)
            .setDriver(BundledSQLiteDriver())
            .build()
        // Android does not include this directory in the automatic backup.
        val store = RoomPhoneStore(database.dao(), File(context.noBackupFilesDir, "safety"))
        PhoneApp(
            appVersion = BuildConfig.VERSION_CODE,
            store = store,
            link = link,
            clock = SystemClock,
            newId = { UUID.randomUUID().toString() },
            feedback = Vibrations(context)::play,
        )
    }

    private val mutableView = MutableStateFlow<PhoneView?>(null)

    /** Null until the app reads its data. */
    val view: StateFlow<PhoneView?> = mutableView

    val gps = PhoneGps(context) { fix -> run { onFix(fix) } }

    init {
        run { }
        link.listen(
            onChange = { scope.launch { receiveFromWatch() } },
            onConnection = { connected -> run { onConnection(connected) } },
        )
    }

    /** Runs a tap, saves it, and then shows the new state. */
    fun run(tap: PhoneApp.() -> Unit) {
        scope.launch { ask(tap) }
    }

    /** The same as [run], with an answer. */
    suspend fun <T> ask(tap: PhoneApp.() -> T): T = withContext(thread) {
        app.tap().also { mutableView.value = app.view() }
    }

    /** Reads all data of the watch. The rules ignore an item that they already have. */
    suspend fun receiveFromWatch() {
        val (status, items) = link.read()
        ask {
            status?.let { onWatchStatus(it.appVersion, it.value) }
            items.forEach(::onWatchItem)
        }
    }
}
