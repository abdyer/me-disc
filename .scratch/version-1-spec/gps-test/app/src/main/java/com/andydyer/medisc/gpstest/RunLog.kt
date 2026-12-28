package com.andydyer.medisc.gpstest

import android.content.Context
import android.location.Location
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Writes one CSV file for each run. Each row goes to the file immediately. */
class RunLog(private val context: Context, mode: Mode) {
    private val battery = context.getSystemService(BatteryManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)

    val file = File(
        context.getExternalFilesDir(null),
        LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss")) + "_${mode.id}.csv",
    )
    private val writer = file.bufferedWriter()

    init {
        writer.write(COLUMNS.joinToString(",") + "\n")
        writer.flush()
    }

    @Synchronized
    fun row(event: String, location: Location?, sky: Sky, phone: String, note: String = "") {
        val now = SystemClock.elapsedRealtime()
        val values = listOf(
            event,
            System.currentTimeMillis(),
            now,
            location?.time,
            location?.elapsedRealtimeMillis,
            location?.let { String.format(Locale.US, "%.7f", it.latitude) },
            location?.let { String.format(Locale.US, "%.7f", it.longitude) },
            location?.takeIf { it.hasAccuracy() }?.accuracy,
            location?.takeIf { it.hasAltitude() }?.altitude,
            location?.takeIf { it.hasSpeed() }?.speed,
            location?.provider,
            location?.isMock,
            location?.extras?.getInt("satellites", -1)?.takeIf { it >= 0 },
            sky.inView,
            sky.used,
            String.format(Locale.US, "%.1f", sky.meanSignal),
            if (sky.elapsedMs == 0L) null else now - sky.elapsedMs,
            battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
            battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER),
            battery.isCharging,
            power.isInteractive,
            phone,
            "\"" + note.replace("\"", "'").replace("\n", " ") + "\"",
        )
        // If the file fails, the app stops. A run without data must not look correct.
        writer.write(values.joinToString(",") { it?.toString() ?: "" } + "\n")
        writer.flush()
    }

    @Synchronized
    fun close() = writer.close()

    companion object {
        val COLUMNS = listOf(
            "event", "received_utc_ms", "received_elapsed_ms", "fix_utc_ms", "fix_elapsed_ms",
            "lat", "lon", "accuracy_m", "altitude_m", "speed_mps", "provider", "mock",
            "extras_satellites", "sats_in_view", "sats_used", "mean_cn0_used_dbhz", "gnss_status_age_ms",
            "battery_pct", "battery_charge_uah", "charging", "screen_on", "phone", "note",
        )
    }
}

/** The most recent satellite status from the GPS chip of this device. */
data class Sky(val inView: Int = 0, val used: Int = 0, val meanSignal: Double = 0.0, val elapsedMs: Long = 0)

enum class Mode(val id: String, val label: String, val intervalMs: Long) {
    GPS_1S("gps1s", "GPS 1 s", 1_000),
    GPS_5S("gps5s", "GPS 5 s", 5_000),
    FUSED_1S("fused1s", "Fused 1 s", 1_000),
    BASELINE("baseline", "No GPS", 0),
}
