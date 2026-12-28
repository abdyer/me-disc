package com.andydyer.medisc.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.andydyer.medisc.shared.CIRCLE_1_M
import com.andydyer.medisc.shared.CIRCLE_2_M
import com.andydyer.medisc.shared.HoleFacts
import com.andydyer.medisc.shared.Position
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.ln

private const val LOAD_TIME_MS = 10_000L

/** The zoom buttons of the hole screen also operate on the Google map. */
class MapControls {
    val camera = CameraPositionState()
    var fitRequests by mutableStateOf(0)
        private set

    suspend fun zoom(steps: Float) = camera.animate(CameraUpdateFactory.zoomBy(steps))

    fun fit() {
        fitRequests++
    }
}

/**
 * The Google satellite map with the points of the player.
 *
 * The Google terms and the spec do not permit some functions here. The player cannot place or move a
 * point, the app saves nothing from the map, and the Google logo stays visible. There is no map ID,
 * because loads with a map ID can have a charge.
 */
@Composable
fun SatelliteMap(facts: HoleFacts, me: Me?, controls: MapControls, insets: Insets, onFailed: () -> Unit, onThrow: (Int) -> Unit) {
    val axes = remember(facts.teePosition, facts.basketPosition) { HoleAxes(facts, me) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOAD_TIME_MS)
        if (!ready) onFailed()
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val fitted = with(density) {
            fitCamera(facts, axes, me, maxWidth.toPx(), (maxHeight - insets.top - insets.bottom).toPx(), 0f, 0f, this.density)
        }
        LaunchedEffect(axes, controls.fitRequests) {
            val center = axes.toGeo(fitted.center)
            // At zoom 0, the world is 256 dp wide.
            val metersPerDp = density.density / fitted.scale
            val zoom = ln(156_543.034 * cos(Math.toRadians(center.lat)) / metersPerDp) / ln(2.0)
            controls.camera.position = CameraPosition(center.toLatLng(), zoom.toFloat(), 0f, axes.bearing)
        }
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = controls.camera,
            properties = MapProperties(mapType = MapType.SATELLITE),
            uiSettings = MapUiSettings(
                compassEnabled = false,
                mapToolbarEnabled = false,
                rotationGesturesEnabled = false,
                tiltGesturesEnabled = false,
                zoomControlsEnabled = false,
            ),
            contentPadding = PaddingValues(top = insets.top, bottom = insets.bottom),
            onMapLoaded = { ready = true },
        ) {
            val dashes = remember { listOf(Dash(20f), Gap(14f)) }
            facts.basketPosition?.let { basket ->
                Circle(basket.toLatLng(), radius = CIRCLE_1_M, fillColor = Color.Transparent, strokeColor = Color.White, strokeWidth = 4f)
                Circle(basket.toLatLng(), radius = CIRCLE_2_M, fillColor = Color.Transparent, strokeColor = Color.White, strokeWidth = 4f, strokePattern = dashes)
            }
            facts.throws.forEach { thrown ->
                val start = thrown.start ?: return@forEach
                val end = thrown.end ?: return@forEach
                Polyline(
                    listOf(start.toLatLng(), end.toLatLng()),
                    color = if (thrown.penalty == null) Color.White else GolfColors.penaltyLineOnMap,
                    pattern = if (thrown.penalty == null) null else dashes,
                    width = 7f,
                )
            }
            facts.teePosition?.let { Point(it.toLatLng(), "T", GolfColors.pictureInk, Color.White) }
            facts.basketPosition?.let { Point(it.toLatLng(), "+", GolfColors.basket, GolfColors.onBasket) }
            facts.throws.forEachIndexed { index, thrown ->
                val lie = thrown.lie ?: return@forEachIndexed
                val color = if (thrown.penalty == null) GolfColors.throwLine else GolfColors.penaltyLine
                Point(lie.toLatLng(), "${thrown.number}", color, Color.White) { onThrow(index) }
            }
            me?.let { Point(it.point.toLatLng(), "", GolfColors.me, Color.White) }
        }
    }
}

@Composable
private fun Point(at: LatLng, text: String, color: Color, ink: Color, onTap: () -> Unit = {}) {
    val density = LocalDensity.current
    val size = with(density) { (if (text.isEmpty()) 18.dp else 26.dp).roundToPx() }
    val icon = remember(text, color, size) { pointIcon(text, color, ink, size) }
    Marker(
        state = rememberUpdatedMarkerState(at),
        icon = icon,
        anchor = Offset(0.5f, 0.5f),
        draggable = false,
        onClick = { onTap(); true },
    )
}

private fun pointIcon(text: String, color: Color, ink: Color, size: Int): BitmapDescriptor {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val middle = size / 2f
    paint.color = android.graphics.Color.WHITE
    canvas.drawCircle(middle, middle, middle, paint)
    paint.color = color.toArgb()
    canvas.drawCircle(middle, middle, middle * 0.87f, paint)
    paint.color = ink.toArgb()
    paint.textAlign = Paint.Align.CENTER
    paint.textSize = size * 0.55f
    paint.typeface = Typeface.DEFAULT_BOLD
    canvas.drawText(text, middle, middle - (paint.ascent() + paint.descent()) / 2, paint)
    return BitmapDescriptorFactory.fromBitmap(bitmap)
}

private fun Position.toLatLng() = LatLng(lat, lng)

private fun GeoPoint.toLatLng() = LatLng(lat, lng)
