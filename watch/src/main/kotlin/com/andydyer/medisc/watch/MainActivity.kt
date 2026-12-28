package com.andydyer.medisc.watch

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.compose.material3.AppScaffold
import com.andydyer.medisc.shared.WatchPage
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val controller = (application as WatchApplication).controller
        // A check on a phone emulator does not have the ambient mode of a watch.
        val isWatch = packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)
        setContent {
            MeDiscTheme {
                val ambient = isWatch && rememberAmbientModeManager().currentAmbientMode is AmbientMode.Ambient
                // Only the lists show the time. The top of the hole screen has the name of the hole.
                AppScaffold(timeText = {}) { WatchRoot(controller, ambient) }
            }
        }
    }
}

@Composable
private fun WatchRoot(controller: WatchController, ambient: Boolean) {
    val view = controller.view.collectAsStateWithLifecycle().value ?: return
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val live = view.page != WatchPage.NO_ROUND
    LaunchedEffect(live) {
        if (live) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                controller.update { tick() }
                delay(1000)
            }
        }
    }
    val start = {
        if (GpsService.isPermitted(context)) GpsService.start(context) else controller.update { openHole(withoutGps = true) }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { start() }

    if (ambient) {
        AlwaysOnScreen(view)
        return
    }
    when (view.page) {
        WatchPage.NO_ROUND -> NoRoundScreen(view)
        WatchPage.START_GPS -> StartGpsScreen(view.hole!!) {
            if (GpsService.isPermitted(context)) {
                start()
            } else {
                ask.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ),
                )
            }
        }
        WatchPage.FINDING_GPS -> FindingGpsScreen(view.hole!!) { controller.update { openHole() } }
        WatchPage.BATTERY_SAVER -> BatterySaverScreen(
            onSettings = {
                try {
                    context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
                } catch (_: ActivityNotFoundException) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            },
            onWithoutGps = { controller.update { openHole(withoutGps = true) } },
        )
        WatchPage.HOLE -> HoleScreens(controller, view, onStartGps = {
            if (GpsService.isPermitted(context)) start() else ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        })
    }
}
