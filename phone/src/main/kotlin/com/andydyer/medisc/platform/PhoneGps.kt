package com.andydyer.medisc.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import com.andydyer.medisc.shared.GpsFix

/** The platform GPS of the phone. It operates only while the live round is visible. */
class PhoneGps(private val context: Context, private val onFix: (GpsFix) -> Unit) {
    private val manager = context.getSystemService(LocationManager::class.java)
    private val listener = LocationListener { onFix(it.toFix()) }
    private var started = false

    val hasPermission: Boolean
        get() = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start() {
        if (started || !hasPermission || LocationManager.GPS_PROVIDER !in manager.allProviders) return
        val request = LocationRequest.Builder(1000).setQuality(LocationRequest.QUALITY_HIGH_ACCURACY).build()
        manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, request, context.mainExecutor, listener)
        started = true
    }

    fun stop() {
        manager.removeUpdates(listener)
        started = false
    }

    private fun Location.toFix() = GpsFix(
        lat = latitude,
        lng = longitude,
        accuracyM = if (hasAccuracy()) accuracy.toDouble() else Double.MAX_VALUE,
        // The GPS clock and the phone clock can be different, thus use the age of the position.
        timeMs = System.currentTimeMillis() - elapsedRealtimeAgeMillis,
        provider = provider.orEmpty(),
        isMock = isMock,
    )
}
