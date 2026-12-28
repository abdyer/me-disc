package com.andydyer.medisc.watch

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.andydyer.medisc.shared.GpsFix
import com.andydyer.medisc.shared.WatchPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The GPS of the watch, with a position each second for the full round.
 *
 * OPEN: only the test round of ticket 08 can prove that this source gives the position of the watch
 * and not of the phone. This class is the only part that knows the source. Do not use the fused
 * location provider or Health Services, because they can give the position of the phone.
 */
class GpsService : Service() {
    private val manager by lazy { getSystemService(LocationManager::class.java) }
    private val controller by lazy { (application as WatchApplication).controller }
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var satellites = 0
    private var satellitesTimeMs = 0L
    private var started = false

    private val listener = LocationListener { location ->
        val fix = location.toFix()
        controller.update { onFix(fix) }
    }

    private val gnss = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            satellites = (0 until status.satelliteCount).count { status.usedInFix(it) }
            satellitesTimeMs = System.currentTimeMillis()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        if (started) return START_NOT_STICKY
        started = true
        val request = LocationRequest.Builder(1000).setQuality(LocationRequest.QUALITY_HIGH_ACCURACY).build()
        manager.registerGnssStatusCallback(mainExecutor, gnss)
        manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, request, mainExecutor, listener)
        controller.update { onGpsStarted() }
        scope.launch {
            // The search for a position ends after 10 seconds, also if no new position comes.
            while (true) {
                controller.update { tick() }
                delay(1000)
            }
        }
        scope.launch {
            // The phone finishes the round. The GPS then stops, to save the battery.
            controller.view.filterNotNull().first { it.page == WatchPage.NO_ROUND }
            stopSelf()
        }
        // The phone or the system cannot start the GPS again. The watch shows "Start GPS".
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        if (started) {
            manager.removeUpdates(listener)
            manager.unregisterGnssStatusCallback(gnss)
            controller.update { onGpsStopped() }
        }
        super.onDestroy()
    }

    private fun Location.toFix() = GpsFix(
        lat = latitude,
        lng = longitude,
        accuracyM = if (hasAccuracy()) accuracy.toDouble() else Double.MAX_VALUE,
        // The GPS clock and the watch clock can be different, thus use the age of the position.
        timeMs = System.currentTimeMillis() - elapsedRealtimeAgeMillis,
        provider = provider.orEmpty(),
        isMock = isMock,
        satellitesInUse = satellites,
        satellitesTimeMs = satellitesTimeMs,
    )

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, "Round", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_gps)
            .setContentTitle("me-disc")
            .setContentText("The round continues")
            .setContentIntent(open)
            .setOngoing(true)
        OngoingActivity.Builder(this, NOTIFICATION_ID, builder)
            .setStaticIcon(R.drawable.ic_gps)
            .setTouchIntent(open)
            .setStatus(Status.Builder().addTemplate("Round").build())
            .build()
            .apply(this)
        return builder.build()
    }

    companion object {
        private const val CHANNEL = "round"
        private const val NOTIFICATION_ID = 1

        fun isPermitted(context: Context) =
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

        /** Call this only while the app is visible. Android does not permit a different start. */
        fun start(context: Context) {
            context.startForegroundService(Intent(context, GpsService::class.java))
        }
    }
}
