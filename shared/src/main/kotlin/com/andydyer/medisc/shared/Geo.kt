package com.andydyer.medisc.shared

import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val METERS_PER_FOOT = 0.3048
const val CIRCLE_1_M = 10.0
const val CIRCLE_2_M = 20.0
private const val SHORT_PUTT_M = 11 * METERS_PER_FOOT
private const val EARTH_RADIUS_M = 6_371_008.8

fun metersToFeet(meters: Double): Int = (meters / METERS_PER_FOOT).roundToInt()

fun distanceM(a: Position, b: Position): Double = distanceM(a.lat, a.lng, b.lat, b.lng)

fun distanceM(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val h = sin(dLat / 2).let { it * it } +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).let { it * it }
    return 2 * EARTH_RADIUS_M * asin(sqrt(h.coerceAtMost(1.0)))
}

/** A point in meters east and north of an origin. The plain drawing uses it. */
data class Offset(val east: Double, val north: Double)

/** Changes positions into meters around one origin. This is accurate for the size of a hole. */
class LocalPlane(private val originLat: Double, private val originLng: Double) {
    private val metersPerDegree = EARTH_RADIUS_M * PI / 180
    private val metersPerDegreeLng = metersPerDegree * cos(Math.toRadians(originLat))

    fun toOffset(lat: Double, lng: Double) =
        Offset((lng - originLng) * metersPerDegreeLng, (lat - originLat) * metersPerDegree)

    fun lat(offset: Offset) = originLat + offset.north / metersPerDegree

    fun lng(offset: Offset) = originLng + offset.east / metersPerDegreeLng
}

/** The circle of a distance to the basket. A distance at a limit goes into the nearer circle. */
fun circleOf(distanceM: Double): Zone? = when {
    distanceM <= CIRCLE_1_M -> Zone.CIRCLE_1
    distanceM <= CIRCLE_2_M -> Zone.CIRCLE_2
    else -> null
}

/** The putt range of a distance to the basket. A distance at a limit goes into the nearer range. */
fun puttRangeOf(distanceM: Double): PuttChoice? = when {
    distanceM <= SHORT_PUTT_M -> PuttChoice.FT_0_11
    distanceM <= CIRCLE_1_M -> PuttChoice.FT_11_33
    distanceM <= CIRCLE_2_M -> PuttChoice.FT_33_66
    else -> null
}
