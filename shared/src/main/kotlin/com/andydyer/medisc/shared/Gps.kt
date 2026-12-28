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
 * The first values for a good position. The test round of ticket 08 decides the final values.
 * Do not use a copy of these numbers in a different file.
 */
object GpsLimits {
    /** OPEN: ticket 08 must recommend this value. 10 m (33 ft) is only the example of the prototype. */
    const val MAX_GOOD_ERROR_M = 10.0

    /** OPEN */
    const val MAX_AGE_MS = 2_000L

    /** OPEN */
    const val MIN_SATELLITES = 4

    /** OPEN */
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
