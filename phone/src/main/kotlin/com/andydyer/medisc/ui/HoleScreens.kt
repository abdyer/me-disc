package com.andydyer.medisc.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.andydyer.medisc.BuildConfig
import com.andydyer.medisc.R
import com.andydyer.medisc.platform.networkState
import com.andydyer.medisc.shared.Band
import com.andydyer.medisc.shared.HoleView
import com.andydyer.medisc.shared.MarkState
import com.andydyer.medisc.shared.PUTT_RANGES
import com.andydyer.medisc.shared.PenaltyReason
import com.andydyer.medisc.shared.PhoneView
import com.andydyer.medisc.shared.PuttChoice
import com.andydyer.medisc.shared.Question
import com.andydyer.medisc.shared.SavedMessage
import com.andydyer.medisc.shared.SiteKind
import com.andydyer.medisc.shared.choices
import com.andydyer.medisc.shared.siteName
import com.andydyer.medisc.shared.label
import com.andydyer.medisc.shared.metersToFeet
import com.andydyer.medisc.shared.total
import kotlinx.coroutines.launch

/** An open list or correction keeps its own hole. A move by the watch does not close it. */
sealed interface HoleSheet {
    data object Menu : HoleSheet
    data object Penalty : HoleSheet
    data class PenaltyLie(val reason: PenaltyReason) : HoleSheet
    data object AskEnd : HoleSheet
    data class Throws(val holeId: String) : HoleSheet
    data class Details(val holeId: String, val throwId: String) : HoleSheet
    /** [siteId] is the ID of a tee or a basket. */
    data class MarkAgain(val site: SiteKind, val siteId: String) : HoleSheet
    data object NewTee : HoleSheet
    data object NewBasket : HoleSheet
    data object Finish : HoleSheet
    data object Conflict : HoleSheet
    data object PastChoices : HoleSheet
}

@Composable
fun LiveScreen(ui: Ui, view: PhoneView) {
    val hole = view.hole
    if (hole == null) {
        // The round is finished, or an import replaced it.
        LaunchedEffect(Unit) { if (ui.screens.last() == Screen.Live) ui.only(Screen.Home) }
        return
    }
    var permission by remember { mutableStateOf(ui.gps.hasPermission) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permission = ui.gps.hasPermission
    }
    val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    LaunchedEffect(Unit) { if (!permission) ask.launch(permissions) }
    GpsWhileVisible(ui, permission)

    var sheet by remember { mutableStateOf<HoleSheet?>(null) }
    // An open sheet stays on its hole when the watch moves the phone.
    var sheetHoleId by remember { mutableStateOf(hole.holeId) }
    if (sheet == null || sheet == HoleSheet.Conflict) sheetHoleId = hole.holeId
    val next = {
        when {
            hole.nextHole == null -> sheet = HoleSheet.Finish
            hole.started && !hole.ended -> sheet = HoleSheet.AskEnd
            else -> ui.run { nextHole() }
        }
    }

    HoleFrame(
        view = view,
        hole = hole,
        note = hole.note("Total ${view.live!!.total().overPar()}"),
        onPrevious = hole.previousHole?.let { previous -> { ui.run { goTo(previous.id) } } },
        onNext = next,
        onName = { sheet = HoleSheet.Menu },
        onConflict = { sheet = HoleSheet.Conflict },
        onSheet = { sheet = it },
        extra = {
            if (!permission) Tap("Allow the precise position", { ask.launch(permissions) }, look = Look.PLAIN)
            view.watchHole?.let { watch ->
                Tap("Watch: hole ${watch.name}", { ui.run { goTo(watch.id) } }, iconAfter = R.drawable.ic_next)
            }
        },
    ) {
        view.device.messages.filterIsInstance<SavedMessage.BothMarked>().forEach { BothMarkedMessage(ui, it) }
        if (hole.ended) EndedControls(ui, hole, next) else PlayControls(ui, hole) { sheet = it }
    }

    val conflict = hole.conflict
    if (sheet == null && conflict != null && view.showConflict) sheet = HoleSheet.Conflict
    if (sheet == HoleSheet.Conflict && conflict == null) sheet = null
    HoleSheets(ui, view, view.holeOf(hole.roundId, sheetHoleId) ?: hole, sheet, onSheet = { sheet = it })
}

/** The picture fills the screen. The panels are above it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HoleFrame(
    view: PhoneView,
    hole: HoleView,
    note: String,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onName: () -> Unit,
    onConflict: () -> Unit,
    onSheet: (HoleSheet) -> Unit,
    extra: @Composable ColumnScope.() -> Unit = {},
    controls: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    var top by remember { mutableStateOf(150.dp) }
    var bottom by remember { mutableStateOf(230.dp) }
    val camera = remember(hole.roundId, hole.holeId) { CameraState() }
    val mapControls = remember(hole.roundId, hole.holeId) { MapControls() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val online by remember { networkState(context) }.collectAsState(initial = false)
    var wantsMap by rememberSaveable { mutableStateOf(true) }
    var mapFailed by remember(online) { mutableStateOf(false) }
    val mapPossible = BuildConfig.HAS_MAPS_KEY && online && !mapFailed
    val showMap = mapPossible && wantsMap
    val me = view.me(hole)
    val insets = Insets(top, bottom)
    val onThrow = { index: Int -> onSheet(HoleSheet.Details(hole.holeId, hole.throws[index].id)) }

    Box(Modifier.fillMaxSize()) {
        if (showMap) {
            SatelliteMap(hole.facts, me, mapControls, insets, onFailed = { mapFailed = true }, onThrow = onThrow)
        } else {
            PlainDrawing(hole.facts, me, camera, insets, Modifier.fillMaxSize(), onThrow = onThrow)
        }

        Column(Modifier.statusBarsPadding().padding(10.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Card(Modifier.onSizeChanged { top = with(density) { it.height.toDp() } + 60.dp }) {
                Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTap(R.drawable.ic_previous, "Previous hole", { onPrevious?.invoke() }, enabled = onPrevious != null)
                    Surface(onName, Modifier.weight(1f), shape = MaterialTheme.shapes.medium, color = Color.Transparent) {
                        Column(Modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Hole ${hole.name}", style = MaterialTheme.typography.titleLarge)
                                Icon(painterResource(R.drawable.ic_open_menu), null)
                            }
                            Text(
                                note, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                            )
                        }
                    }
                    IconTap(R.drawable.ic_next, "Next hole", { onNext?.invoke() }, enabled = onNext != null)
                }
            }
            Row(verticalAlignment = Alignment.Top) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (hole.live) DistanceCard(hole)
                    if (hole.conflict != null) Tap("check", onConflict, look = Look.BASKET, description = "check: two scores")
                    if (hole.live && !view.watchConnected) SignText("no watch")
                    if (BuildConfig.HAS_MAPS_KEY && !online) SignText("no network: plain drawing")
                    if (BuildConfig.HAS_MAPS_KEY && online && mapFailed) SignText("no map: plain drawing")
                    extra()
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (mapPossible) Choice(listOf(true, false), wantsMap, { if (it) "Map" else "Drawing" }, Modifier.width(190.dp)) { wantsMap = it }
                    ZoomButtons(
                        onZoom = { closer ->
                            if (showMap) scope.launch { mapControls.zoom(if (closer) 1f else -1f) } else camera.zoom(if (closer) 1.5 else 1 / 1.5)
                        },
                        onFit = { if (showMap) mapControls.fit() else camera.fit() },
                    )
                }
            }
        }

        Card(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { bottom = with(density) { it.height.toDp() } },
            BottomSheetDefaults.ExpandedShape,
        ) {
            Column(
                Modifier.navigationBarsPadding().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = controls,
            )
        }
    }
}

/** For example "Par 3 · Basket A · Total 0". */
private fun HoleView.note(last: String) = (listOf("Par $par") + facts.choices + last).joinToString(" · ")

/** The position of the phone, only for the live hole. */
fun PhoneView.me(hole: HoleView): Me? = position?.takeIf { hole.live }?.let { Me(GeoPoint(it.lat, it.lng), it.accuracyM) }

@Composable
private fun Card(modifier: Modifier = Modifier, shape: Shape = MaterialTheme.shapes.large, content: @Composable () -> Unit) =
    Surface(modifier, shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLow, shadowElevation = 3.dp, content = content)

@Composable
fun ZoomButtons(onZoom: (closer: Boolean) -> Unit, onFit: () -> Unit) = Card {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton({ onZoom(true) }) { Icon(painterResource(R.drawable.ic_add), "Zoom in") }
        IconButton({ onZoom(false) }) { Icon(painterResource(R.drawable.ic_remove), "Zoom out") }
        Tap("Fit", onFit, look = Look.TEXT)
    }
}

@Composable
private fun DistanceCard(hole: HoleView) = Card {
    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
        val distance = hole.distance
        val text = distance?.let { (if (it.approximate) "≈" else "") + "${metersToFeet(it.meters)} ft" } ?: "–"
        val color = if (distance?.approximate == true) golfColors.approximate else MaterialTheme.colorScheme.onSurface
        Text(text, style = MaterialTheme.typography.displaySmall, color = color)
        val note = when {
            hole.facts.basketPosition == null -> "no basket position"
            distance == null -> "finding GPS"
            distance.approximate -> "GPS ±${metersToFeet(distance.errorM)} ft"
            else -> "to the basket"
        }
        Small(note)
    }
}

@Composable
private fun ScoreRow(
    score: String, canUndo: Boolean, onMinus: () -> Unit, onPlus: () -> Unit, onUndo: () -> Unit,
    middle: @Composable () -> Unit = {},
) = Line {
    IconTap(R.drawable.ic_remove, "Score minus", onMinus)
    Column(Modifier.widthIn(min = 52.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Label("Score")
        Text(score, style = MaterialTheme.typography.headlineSmall)
    }
    IconTap(R.drawable.ic_add, "Score plus", onPlus)
    Spacer(Modifier.weight(1f))
    middle()
    Tap("Undo", onUndo, enabled = canUndo)
}

@Composable
private fun PlayControls(ui: Ui, hole: HoleView, onSheet: (HoleSheet) -> Unit) {
    if (hole.prompt == SiteKind.TEE) SitePrompt(ui, hole, SiteKind.TEE)
    when (val question = hole.question) {
        null -> Unit
        is Question.Fairway -> {
            Label("Where did the tee throw stop?")
            Line {
                Tap("Fairway", { ui.run { answerFairway(question.throwId, true) } }, Modifier.weight(1f))
                Tap("Off fairway", { ui.run { answerFairway(question.throwId, false) } }, Modifier.weight(1f))
            }
        }
        is Question.PuttRange -> {
            Label("Putt range of the next throw")
            Choice(PUTT_RANGES + PuttChoice.NOT_A_PUTT, question.suggested, { it.label }, Modifier.wide()) { choice ->
                ui.run { answerPutt(question.afterThrowId, choice) }
            }
        }
    }
    ScoreRow("${hole.score}", hole.canUndo, { ui.run { minus() } }, { ui.run { plus() } }, { ui.run { undo() } }) {
        Tap("Penalty", { onSheet(HoleSheet.Penalty) }, look = Look.PENALTY)
    }
    Line {
        val text = when (hole.markState) {
            MarkState.FINDING -> "Finding position…"
            MarkState.MARKED -> "Marked ✓"
            MarkState.READY -> if (hole.band == Band.MISSED_AND_BASKET) "Missed, Mark" else "Mark"
        }
        Tap(text, { ui.run { mark() } }, Modifier.weight(1.4f), Look.PRIMARY, height = 76.dp)
        Tap("In the\nbasket", { ui.run { inBasket() } }, Modifier.weight(1f), Look.BASKET, height = 76.dp, description = "In the basket")
    }
    if (hole.started) Tap("Throws (${hole.throws.size})", { onSheet(HoleSheet.Throws(hole.holeId)) }, Modifier.wide(), Look.TEXT)
}

@Composable
private fun EndedControls(ui: Ui, hole: HoleView, onNext: () -> Unit) {
    if (hole.prompt == SiteKind.BASKET) SitePrompt(ui, hole, SiteKind.BASKET)
    val difference = hole.score - hole.par
    Text(
        "Hole ${hole.name}: ${hole.score} (${overPar(difference)})", Modifier.wide(),
        textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge,
    )
    ScoreRow("${hole.score}", hole.canUndo, { ui.run { minus() } }, { ui.run { plus() } }, { ui.run { undo() } })
    val next = hole.nextHole
    val text = if (next == null) "Finish the round" else "Hole ${next.name}"
    Tap(text, onNext, Modifier.wide(), Look.PRIMARY, height = 76.dp, iconAfter = R.drawable.ic_next.takeIf { next != null })
}

@Composable
private fun SitePrompt(ui: Ui, hole: HoleView, site: SiteKind) {
    val name = hole.facts.siteName(site)
    val text = "${name.replaceFirstChar { it.uppercase() }} has no position. Stand at $name."
    Label(text)
    Line {
        Tap("Mark $name", { ui.mark { markFirst(site) } }, Modifier.weight(1f), Look.PRIMARY)
        Tap("Skip", { ui.run { skipPrompt(site) } })
    }
}

/** A hole of a past round. It has the same picture and the same corrections. */
@Composable
fun PastHoleScreen(ui: Ui, view: PhoneView, roundId: String, holeId: String) {
    val hole = view.holeOf(roundId, holeId) ?: return
    var sheet by remember { mutableStateOf<HoleSheet?>(null) }
    fun open(id: String) {
        ui.back()
        ui.open(Screen.PastHole(roundId, id))
    }
    HoleFrame(
        view = view,
        hole = hole,
        note = hole.note(date(view.data.state(roundId)!!.round.startedAtMs)),
        onPrevious = hole.previousHole?.let { { open(it.id) } },
        onNext = hole.nextHole?.let { { open(it.id) } },
        onName = { sheet = HoleSheet.PastChoices },
        onConflict = { sheet = HoleSheet.Conflict },
        onSheet = { sheet = it },
        extra = { Tap("Scorecard", ui::back, look = Look.PLAIN) },
    ) {
        ScoreRow(
            if (hole.started) "${hole.score}" else "–", hole.canUndo,
            { ui.run { minus(roundId, holeId) } }, { ui.run { plus(roundId, holeId) } }, { ui.run { undo(roundId, holeId) } },
        )
        Line {
            Tap("Throws (${hole.throws.size})", { sheet = HoleSheet.Throws(holeId) }, Modifier.weight(1f), Look.PRIMARY, height = 60.dp)
            if (!hole.ended) Tap("In the basket", { ui.run { endHole(roundId, holeId) } }, Modifier.weight(1f), Look.BASKET, height = 60.dp)
        }
    }
    if (sheet == HoleSheet.Conflict && hole.conflict == null) sheet = null
    HoleSheets(ui, view, hole, sheet, onSheet = { sheet = it })
}
