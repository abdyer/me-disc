package com.andydyer.medisc.shared

import kotlin.math.abs

/** One position from the GPS of a device. Only the watch gives the number of satellites. */
data class GpsFix(
    val lat: Double,
    val lng: Double,
    val accuracyM: Double,
    val timeMs: Long,
    val provider: String = "gps",
    val isMock: Boolean = false,
    val satellitesInUse: Int? = null,
    val satellitesTimeMs: Long? = null,
)

/**
 * The values for a good position. The user confirmed them after the first round, in ticket 08.
 * Do not use a copy of these numbers in a different file.
 */
object GpsLimits {
    /**
     * This rejects only very bad positions. The watch reports 3.79 m for almost all positions,
     * thus a smaller limit does not find the true error.
     */
    const val MAX_GOOD_ERROR_M = 10.0

    const val MAX_AGE_MS = 2_000L

    const val MIN_SATELLITES = 4

    const val MAX_SATELLITE_AGE_MS = 5_000L

    /** The time that a device looks for a good position after a mark. */
    const val SEARCH_MS = 10_000L

    /** The app ignores a second mark during this time. */
    const val DOUBLE_MARK_MS = 5_000L

    /** A distance on the screen can use a position of this age, because positions can have short gaps. */
    const val MAX_DISPLAY_AGE_MS = 5_000L
}

/** True if the position comes from the GPS of this device. Its error can be large. */
fun GpsFix.isFrom(device: Device, nowMs: Long, maxAgeMs: Long = GpsLimits.MAX_AGE_MS): Boolean {
    if (provider != "gps" || isMock) return false
    if (abs(nowMs - timeMs) > maxAgeMs) return false
    if (device == Device.PHONE) return true
    val satellites = satellitesInUse ?: return false
    val satelliteTime = satellitesTimeMs ?: return false
    return satellites >= GpsLimits.MIN_SATELLITES &&
        abs(nowMs - satelliteTime) <= GpsLimits.MAX_SATELLITE_AGE_MS
}

fun GpsFix.isGood(device: Device, nowMs: Long): Boolean =
    isFrom(device, nowMs) && accuracyM <= GpsLimits.MAX_GOOD_ERROR_M

fun GpsFix.toPosition(id: String, device: Device) =
    Position(id, lat, lng, Source.MARKED, device, accuracyM, timeMs)
