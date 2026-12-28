package com.andydyer.medisc.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andydyer.medisc.shared.Device
import com.andydyer.medisc.shared.HoleFacts
import com.andydyer.medisc.shared.Lie
import com.andydyer.medisc.shared.PhoneView
import com.andydyer.medisc.shared.Position
import com.andydyer.medisc.shared.Source
import com.andydyer.medisc.shared.circleOf
import com.andydyer.medisc.shared.distanceM

/** The lie stays below a fixed cross, and the player moves the plain drawing. */
@Composable
fun MoveLieScreen(ui: Ui, view: PhoneView, screen: Screen.MoveLie) {
    val hole = view.holeOf(screen.roundId, screen.holeId) ?: return
    val index = hole.throws.indexOfFirst { it.id == screen.throwId }
    if (index < 0) return
    val thrown = hole.throws[index]
    val old = thrown.lie?.let { GeoPoint(it.lat, it.lng) }
    val me = view.me(hole)
    // The axes stay the same while the player moves the drawing.
    val axes = remember { HoleAxes(hole.facts, me) }
    val camera = remember { CameraState() }
    val density = LocalDensity.current
    val window = LocalConfiguration.current
    if (camera.moved == null) {
        val start = old ?: startPoint(hole.facts, index, me, axes)
        val fitted = with(density) {
            fitCamera(hole.facts, axes, me, window.screenWidthDp.dp.toPx(), window.screenHeightDp.dp.toPx(), 180.dp.toPx(), 200.dp.toPx(), this.density)
        }
        camera.moved = Camera(axes.toHole(start), fitted.scale * 1.4)
    }
    val point = axes.toGeo(camera.moved!!.center)
    val moved = hole.facts.withLie(index, point)
    val result = moved.throws[index]
    val next = moved.throws.getOrNull(index + 1)

    Box(Modifier.fillMaxSize()) {
        PlainDrawing(moved, me, camera, Insets(180.dp, 200.dp), Modifier.fillMaxSize(), oldLie = old, axes = axes)
        Canvas(Modifier.align(Alignment.Center).size(64.dp)) {
            val middle = Offset(size.width / 2, size.height / 2)
            for (direction in listOf(Offset(1f, 0f), Offset(-1f, 0f), Offset(0f, 1f), Offset(0f, -1f))) {
                drawLine(Color.Black, middle + direction * 15.dp.toPx(), middle + direction * 32.dp.toPx(), 3.dp.toPx())
            }
        }
        Panel(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(10.dp)) {
            val verb = if (old == null) "Set" else "Move"
            Text("$verb the lie after throw ${thrown.number}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Line {
                Distance(feet(result.distanceM), "throw ${thrown.number}")
                Distance(feet(result.lieToBasketM), result.lieToBasketM?.let(::circleOf)?.label ?: "to the basket")
                Distance(feet(next?.distanceM), "next throw")
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).padding(10.dp)) {
            ZoomButtons({ camera.zoom(if (it) 1.5 else 1 / 1.5) }, onFit = { camera.moved = null })
        }
        Panel(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp)) {
            val distance = old?.let { " Moved ${feet(distanceM(it.lat, it.lng, point.lat, point.lng))}." }.orEmpty()
            Text("Drag the drawing. The cross stays in the center.$distance")
            if (hole.live) Tap("Use my position now", {
                ui.ask({ useMyPosition(screen.roundId, screen.holeId, screen.throwId) }) { ok ->
                    if (ok) ui.back() else ui.toast = "No good position. Try again."
                }
            }, Modifier.wide())
            Line {
                Tap("Cancel", ui::back, Modifier.weight(1f), height = 56.dp)
                Tap("Save", {
                    ui.run { moveLie(screen.roundId, screen.holeId, screen.throwId, point.lat, point.lng) }
                    ui.back()
                }, Modifier.weight(1f), Look.PRIMARY, height = 56.dp)
            }
        }
    }
    if (hole.live) GpsWhileVisible(ui, ui.gps.hasPermission)
}

@Composable
private fun RowScope.Distance(value: String, label: String) = Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    Small(label)
}

@Composable
private fun Panel(modifier: Modifier, content: @Composable () -> Unit) =
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = Color.White, shadowElevation = 4.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }

/** An unplaced throw starts halfway between the known lies before and after it. */
private fun startPoint(facts: HoleFacts, index: Int, me: Me?, axes: HoleAxes): GeoPoint {
    val before = facts.throws.take(index).lastOrNull { it.lie != null }?.lie ?: facts.teePosition
    val after = facts.throws.drop(index + 1).firstNotNullOfOrNull { it.lie } ?: facts.basketPosition
    return when {
        before != null && after != null -> GeoPoint((before.lat + after.lat) / 2, (before.lng + after.lng) / 2)
        before != null -> GeoPoint(before.lat, before.lng)
        after != null -> GeoPoint(after.lat, after.lng)
        else -> me?.point ?: axes.toGeo(HolePoint(0.0, 0.0))
    }
}

/** The facts of the hole with the lie at the cross. The app does not save them. */
private fun HoleFacts.withLie(index: Int, point: GeoPoint): HoleFacts {
    val position = Position("", point.lat, point.lng, Source.MOVED_BY_HAND, Device.PHONE, null, 0)
    val throws = play.throws.mapIndexed { i, thrown -> if (i == index) thrown.copy(lie = Lie.At(position)) else thrown }
    return HoleFacts(hole, play.copy(throws = throws))
}
