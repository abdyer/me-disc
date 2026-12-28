package com.andydyer.medisc.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andydyer.medisc.shared.CIRCLE_1_M
import com.andydyer.medisc.shared.CIRCLE_2_M
import com.andydyer.medisc.shared.HoleFacts
import com.andydyer.medisc.shared.LocalPlane
import com.andydyer.medisc.shared.Offset as GroundOffset
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

data class GeoPoint(val lat: Double, val lng: Double)

/** The place of the player, with the GPS error. */
data class Me(val point: GeoPoint, val errorM: Double)

/** Meters from the center line of the hole: [along] goes from the tee to the basket. */
data class HolePoint(val along: Double, val across: Double)

/** Turns the hole, thus the tee is at the bottom and the basket is at the top. */
class HoleAxes(facts: HoleFacts, me: Me?) {
    private val tee = facts.teePosition?.let { GeoPoint(it.lat, it.lng) }
    private val basket = facts.basketPosition?.let { GeoPoint(it.lat, it.lng) }
    private val origin = tee ?: basket
        ?: facts.throws.firstNotNullOfOrNull { it.lie }?.let { GeoPoint(it.lat, it.lng) }
        ?: me?.point ?: GeoPoint(0.0, 0.0)
    private val plane = LocalPlane(origin.lat, origin.lng)
    private val up: GroundOffset

    init {
        val toBasket = if (tee != null && basket != null) plane.toOffset(basket.lat, basket.lng) else null
        val length = toBasket?.let { hypot(it.east, it.north) } ?: 0.0
        up = if (toBasket == null || length < 1) {
            GroundOffset(0.0, 1.0)
        } else {
            GroundOffset(toBasket.east / length, toBasket.north / length)
        }
    }

    /** The compass direction from the tee to the basket, for the Google map. */
    val bearing: Float = Math.toDegrees(kotlin.math.atan2(up.east, up.north)).toFloat().let { if (it < 0) it + 360 else it }

    fun toHole(point: GeoPoint): HolePoint {
        val p = plane.toOffset(point.lat, point.lng)
        return HolePoint(p.east * up.east + p.north * up.north, p.east * up.north - p.north * up.east)
    }

    fun toGeo(point: HolePoint): GeoPoint {
        val offset = GroundOffset(
            east = point.along * up.east + point.across * up.north,
            north = point.along * up.north - point.across * up.east,
        )
        return GeoPoint(plane.lat(offset), plane.lng(offset))
    }
}

/** The part of the hole that the picture shows. [scale] is in pixels for each meter. */
data class Camera(val center: HolePoint, val scale: Double)

/** Null means that the picture fits the full hole. */
@Stable
class CameraState {
    var moved by mutableStateOf<Camera?>(null)
    var shown = Camera(HolePoint(0.0, 0.0), 1.0)
        internal set

    fun zoom(factor: Double) {
        moved = shown.copy(scale = (shown.scale * factor).coerceIn(0.2, 400.0))
    }

    fun fit() {
        moved = null
    }
}

/** The part of the picture that no panel hides. */
data class Insets(val top: Dp, val bottom: Dp)

fun fitCamera(facts: HoleFacts, axes: HoleAxes, me: Me?, width: Float, height: Float, top: Float, bottom: Float, density: Float): Camera {
    val points = buildList {
        facts.teePosition?.let { add(axes.toHole(GeoPoint(it.lat, it.lng))) }
        facts.throws.mapNotNull { it.lie }.forEach { add(axes.toHole(GeoPoint(it.lat, it.lng))) }
        facts.basketPosition?.let {
            val basket = axes.toHole(GeoPoint(it.lat, it.lng))
            add(HolePoint(basket.along + CIRCLE_2_M / 2, basket.across - CIRCLE_2_M / 2))
            add(HolePoint(basket.along, basket.across + CIRCLE_2_M / 2))
        }
        if (isEmpty() && me != null) add(axes.toHole(me.point))
        if (isEmpty()) add(HolePoint(0.0, 0.0))
    }
    val margin = 48 * density
    val space = max(height - top - bottom - 2 * margin, 40f)
    val length = max(points.maxOf { it.along } - points.minOf { it.along }, 20.0)
    val spread = max(points.maxOf { it.across } - points.minOf { it.across }, 20.0)
    val scale = min(space / length, (width - 2 * margin) / spread).coerceAtMost(12.0 * density)
    val middle = (points.maxOf { it.along } + points.minOf { it.along }) / 2
    return Camera(
        HolePoint(middle + (top - bottom) / 2 / scale, (points.maxOf { it.across } + points.minOf { it.across }) / 2),
        scale,
    )
}

/**
 * The plain drawing of a hole, from the saved positions only.
 */
@Composable
fun PlainDrawing(
    facts: HoleFacts,
    me: Me?,
    camera: CameraState,
    insets: Insets,
    modifier: Modifier = Modifier,
    oldLie: GeoPoint? = null,
    axes: HoleAxes = remember(facts.teePosition, facts.basketPosition, facts.throws.isEmpty() && me != null) { HoleAxes(facts, me) },
    onThrow: ((Int) -> Unit)? = null,
) {
    val measurer = rememberTextMeasurer()
    val colors = golfColors
    BoxWithConstraints(modifier.clipToBounds()) {
        val density = LocalDensity.current
        val width = with(density) { maxWidth.toPx() }
        val height = with(density) { maxHeight.toPx() }
        val view = camera.moved ?: with(density) {
            fitCamera(facts, axes, me, width, height, insets.top.toPx(), insets.bottom.toPx(), this.density)
        }
        camera.shown = view
        val currentFacts by rememberUpdatedState(facts)
        val tap by rememberUpdatedState(onThrow)

        fun place(point: HolePoint, on: Camera) = Offset(
            (width / 2 + (point.across - on.center.across) * on.scale).toFloat(),
            (height / 2 - (point.along - on.center.along) * on.scale).toFloat(),
        )

        Canvas(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Drawing of the hole" }
                .pointerInput(axes, width, height) {
                    detectTransformGestures { center, pan, zoom, _ ->
                        val old = camera.shown
                        val scale = (old.scale * zoom).coerceIn(0.2, 400.0)
                        // The point below the fingers stays below the fingers.
                        val x = center.x - width / 2
                        val y = center.y - height / 2
                        camera.moved = Camera(
                            HolePoint(
                                along = old.center.along - y / old.scale + (y + pan.y) / scale,
                                across = old.center.across + x / old.scale - (x + pan.x) / scale,
                            ),
                            scale,
                        )
                        camera.shown = camera.moved!!
                    }
                }
                .pointerInput(axes, width, height) {
                    detectTapGestures { finger ->
                        val near = currentFacts.throws.withIndex().mapNotNull { (index, thrown) ->
                            val end = (if (thrown.inBasket) thrown.end else thrown.lie) ?: return@mapNotNull null
                            val point = place(axes.toHole(GeoPoint(end.lat, end.lng)), camera.shown)
                            index to (point - finger).getDistance()
                        }.minByOrNull { it.second }
                        if (near != null && near.second < 28.dp.toPx()) tap?.invoke(near.first)
                    }
                },
        ) {
            drawHole(facts, me, oldLie, measurer, colors, view.scale) { place(axes.toHole(it), view) }
        }
    }
}


private fun DrawScope.drawHole(
    facts: HoleFacts,
    me: Me?,
    oldLie: GeoPoint?,
    measurer: TextMeasurer,
    colors: GolfColors,
    scale: Double,
    place: (GeoPoint) -> Offset,
) {
    drawRect(colors.paper)
    val dashes = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx()))
    fun meters(value: Double) = (value * scale).toFloat()

    fun text(value: String, at: Offset, color: Color, size: Int = 13, halo: Boolean = true) {
        val style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight.Bold)
        val layout = measurer.measure(value, style)
        val corner = at - Offset(layout.size.width / 2f, layout.size.height / 2f)
        if (halo) drawRect(colors.paper.copy(alpha = 0.8f), corner, Size(layout.size.width.toFloat(), layout.size.height.toFloat()))
        drawText(layout, topLeft = corner)
    }

    val basket = facts.basketPosition?.let { place(GeoPoint(it.lat, it.lng)) }
    if (basket != null) {
        drawCircle(colors.circle, meters(CIRCLE_2_M), basket)
        drawCircle(colors.pictureInk, meters(CIRCLE_2_M), basket, style = Stroke(1.5.dp.toPx(), pathEffect = dashes))
        drawCircle(colors.pictureInk, meters(CIRCLE_1_M), basket, style = Stroke(1.5.dp.toPx()))
        if (meters(CIRCLE_1_M) > 40.dp.toPx()) {
            text("33 ft", basket - Offset(0f, meters(CIRCLE_1_M)), colors.pictureNote, 11)
            text("66 ft", basket - Offset(0f, meters(CIRCLE_2_M)), colors.pictureNote, 11)
        }
    }

    for (thrown in facts.throws) {
        val from = thrown.start?.let { place(GeoPoint(it.lat, it.lng)) } ?: continue
        val to = thrown.end?.let { place(GeoPoint(it.lat, it.lng)) } ?: continue
        val penalty = thrown.penalty != null
        drawLine(
            if (penalty) colors.penaltyLine else colors.throwLine, from, to, 2.5.dp.toPx(),
            pathEffect = if (penalty) dashes else null,
        )
        if (thrown.distanceM != null && (to - from).getDistance() > 70.dp.toPx()) {
            text(feet(thrown.distanceM), (from + to) / 2f, colors.throwLine)
        }
    }

    facts.teePosition?.let {
        val tee = place(GeoPoint(it.lat, it.lng))
        val size = Size(22.dp.toPx(), 14.dp.toPx())
        drawRect(colors.pictureInk, tee - Offset(size.width / 2, size.height / 2), size)
        text(if (facts.hole.tees.size > 1) "Tee ${facts.tee.name}" else "Tee", tee + Offset(0f, 18.dp.toPx()), colors.pictureInk)
    }
    if (basket != null) {
        drawCircle(GolfColors.basket, 11.dp.toPx(), basket)
        drawCircle(GolfColors.onBasket, 11.dp.toPx(), basket, style = Stroke(2.dp.toPx()))
        val arm = 5.dp.toPx()
        drawLine(GolfColors.onBasket, basket - Offset(arm, 0f), basket + Offset(arm, 0f), 2.dp.toPx())
        drawLine(GolfColors.onBasket, basket - Offset(0f, arm), basket + Offset(0f, arm), 2.dp.toPx())
    }
    oldLie?.let {
        drawCircle(colors.penaltyLine, 13.dp.toPx(), place(it), style = Stroke(2.dp.toPx(), pathEffect = dashes))
    }
    for (thrown in facts.throws) {
        val lie = thrown.lie?.let { place(GeoPoint(it.lat, it.lng)) } ?: continue
        drawCircle(Color.White, 13.dp.toPx(), lie)
        drawCircle(if (thrown.penalty != null) GolfColors.penaltyMark else GolfColors.throwMark, 11.5.dp.toPx(), lie)
        text("${thrown.number}", lie, Color.White, halo = false)
    }
    me?.let {
        val point = place(it.point)
        drawCircle(GolfColors.me.copy(alpha = 0.2f), meters(it.errorM), point)
        drawCircle(Color.White, 9.dp.toPx(), point)
        drawCircle(GolfColors.me, 7.dp.toPx(), point)
    }
}
