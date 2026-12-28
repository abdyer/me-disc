package com.andydyer.medisc.gpstest

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.location.OnNmeaMessageListener
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.location.LocationRequest as FusedRequest

/** Records positions until the user stops it. All callbacks come on the main thread. */
class RecordService : Service() {
    private val locationManager by lazy { getSystemService(LocationManager::class.java) }
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(this) }
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var log: RunLog
    private var wakeLock: PowerManager.WakeLock? = null
    private var sky = Sky()
    private var phonePollMs = 0L

    private val gpsListener = LocationListener { onPosition(it) }

    private val fusedCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) = result.locations.forEach(::onPosition)
    }

    private val gnssCallback = object : GnssStatus.Callback() {
        override fun onStarted() = row("GNSS_START")
        override fun onStopped() = row("GNSS_STOP")
        override fun onFirstFix(ttffMillis: Int) = row("GNSS_FIRST_FIX", "ttff_ms=$ttffMillis")
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            val used = (0 until status.satelliteCount).filter { status.usedInFix(it) }
            sky = Sky(
                inView = status.satelliteCount,
                used = used.size,
                meanSignal = if (used.isEmpty()) 0.0 else used.map { status.getCn0DbHz(it).toDouble() }.average(),
                elapsedMs = SystemClock.elapsedRealtime(),
            )
            state = state?.copy(sky = sky)
        }
    }

    /** The GGA lines contain the position that the GPS chip calculated. */
    private val nmeaListener = OnNmeaMessageListener { message, _ ->
        if (message.startsWith("$") && message.drop(3).startsWith("GGA")) row("NMEA", message.trim())
    }

    private val sample = object : Runnable {
        override fun run() {
            row("SAMPLE")
            pollPhone()
            handler.postDelayed(this, 30_000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> if (state == null) start(
                Mode.valueOf(intent.getStringExtra(EXTRA_MODE)!!),
                intent.getBooleanExtra(EXTRA_AWAKE, false),
            )
            ACTION_MARK -> mark(intent.getStringExtra(EXTRA_NOTE)!!)
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission", "WakelockTimeout")
    private fun start(mode: Mode, keepAwake: Boolean) {
        startForeground(NOTIFICATION_ID, notification(mode), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        log = RunLog(this, mode)
        state = State(mode, SystemClock.elapsedRealtime(), log.file.name)
        row("RUN_START", describeDevice(mode, keepAwake))

        if (keepAwake) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "gpstest:record")
                .apply { acquire() }
        }
        // This callback only listens. It does not start the GPS chip.
        locationManager.registerGnssStatusCallback(mainExecutor, gnssCallback)
        when (mode) {
            Mode.GPS_1S, Mode.GPS_5S -> {
                locationManager.addNmeaListener(mainExecutor, nmeaListener)
                // The NMEA text answers a question about the origin. Ten minutes are sufficient.
                handler.postDelayed({ locationManager.removeNmeaListener(nmeaListener) }, 600_000)
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    LocationRequest.Builder(mode.intervalMs)
                        // Thus the interval filter of Android cannot drop a position that comes a little early.
                        .setMinUpdateIntervalMillis(mode.intervalMs / 2)
                        .setQuality(LocationRequest.QUALITY_HIGH_ACCURACY)
                        .setMinUpdateDistanceMeters(0f)
                        .setMaxUpdateDelayMillis(0)
                        .build(),
                    mainExecutor,
                    gpsListener,
                )
            }
            Mode.FUSED_1S -> fused.requestLocationUpdates(
                FusedRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, mode.intervalMs)
                    .setMinUpdateIntervalMillis(mode.intervalMs)
                    .setMaxUpdateDelayMillis(0)
                    .build(),
                mainExecutor,
                fusedCallback,
            ).addOnFailureListener { row("ERROR", "fused: $it") }
            Mode.BASELINE -> Unit
        }
        handler.post(sample)
    }

    private fun onPosition(location: Location) {
        val current = state ?: return
        state = current.copy(location = location, positions = current.positions + 1)
        row("FIX")
        // With the processor asleep, the timer can be late. A position also starts the check.
        if (SystemClock.elapsedRealtime() - phonePollMs > 30_000) pollPhone()
    }

    private fun mark(note: String) {
        val current = state ?: return
        row("MARK", note)
        state = current.copy(marks = current.marks + 1)
    }

    private fun pollPhone() {
        phonePollMs = SystemClock.elapsedRealtime()
        Wearable.getNodeClient(this).connectedNodes
            .addOnSuccessListener { nodes ->
                setPhone(if (nodes.any { it.isNearby }) "near" else if (nodes.isEmpty()) "no" else "far")
            }
            .addOnFailureListener { setPhone("unknown") }
    }

    private fun setPhone(value: String) {
        val current = state ?: return
        if (current.phone == value) return
        state = current.copy(phone = value)
        row("PHONE", value)
    }

    private fun row(event: String, note: String = "") {
        val current = state ?: return
        val location = if (event == "FIX" || event == "MARK") current.location else null
        log.row(event, location, sky, current.phone, note)
    }

    private fun describeDevice(mode: Mode, keepAwake: Boolean): String {
        val power = getSystemService(PowerManager::class.java)
        val gms = runCatching { packageManager.getPackageInfo("com.google.android.gms", 0).versionName }.getOrNull()
        return listOf(
            "mode=${mode.id}",
            "keep_awake=$keepAwake",
            "device=${Build.MODEL}",
            "build=${Build.DISPLAY}",
            "api=${Build.VERSION.SDK_INT_FULL}",
            "gms=$gms",
            "gnss=${locationManager.gnssHardwareModelName}",
            "has_gps=${packageManager.hasSystemFeature(PackageManager.FEATURE_LOCATION_GPS)}",
            "gps_enabled=${locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)}",
            "providers=${locationManager.allProviders.joinToString("+")}",
            "power_save=${power.isPowerSaveMode}",
            "location_power_mode=${power.locationPowerSaveMode}",
        ).joinToString("; ")
    }

    private fun notification(mode: Mode): android.app.Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Recording", NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_gps)
            .setContentTitle("GPS test")
            .setContentText("Recording: ${mode.label}")
            .setContentIntent(open)
            .setOngoing(true)
        OngoingActivity.Builder(this, NOTIFICATION_ID, builder)
            .setStaticIcon(R.drawable.ic_gps)
            .setTouchIntent(open)
            .setStatus(Status.Builder().addTemplate("GPS test").build())
            .build()
            .apply(this)
        return builder.build()
    }

    override fun onDestroy() {
        if (state != null) {
            handler.removeCallbacksAndMessages(null)
            locationManager.removeUpdates(gpsListener)
            locationManager.removeNmeaListener(nmeaListener)
            locationManager.unregisterGnssStatusCallback(gnssCallback)
            fused.removeLocationUpdates(fusedCallback)
            wakeLock?.release()
            row("RUN_STOP")
            state = null
            log.close()
        }
        super.onDestroy()
    }

    data class State(
        val mode: Mode,
        val startElapsedMs: Long,
        val fileName: String,
        val location: Location? = null,
        val sky: Sky = Sky(),
        val phone: String = "unknown",
        val positions: Int = 0,
        val marks: Int = 0,
    )

    companion object {
        const val ACTION_START = "start"
        const val ACTION_MARK = "mark"
        const val ACTION_STOP = "stop"
        const val EXTRA_MODE = "mode"
        const val EXTRA_AWAKE = "awake"
        const val EXTRA_NOTE = "note"
        private const val CHANNEL = "recording"
        private const val NOTIFICATION_ID = 1

        /** Null when no run is active. The screen reads this value. */
        @Volatile
        var state: State? = null
            private set
    }
}
