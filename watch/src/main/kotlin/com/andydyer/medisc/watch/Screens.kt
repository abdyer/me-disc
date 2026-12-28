package com.andydyer.medisc.watch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListScope
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.andydyer.medisc.shared.label
import com.andydyer.medisc.shared.Band
import com.andydyer.medisc.shared.Device
import com.andydyer.medisc.shared.HoleView
import com.andydyer.medisc.shared.MarkState
import com.andydyer.medisc.shared.PUTT_RANGES
import com.andydyer.medisc.shared.PenaltyReason
import com.andydyer.medisc.shared.PuttChoice
import com.andydyer.medisc.shared.Question
import com.andydyer.medisc.shared.Sign
import com.andydyer.medisc.shared.SiteKind
import com.andydyer.medisc.shared.WatchApp
import com.andydyer.medisc.shared.WatchView
import com.andydyer.medisc.shared.metersToFeet
import java.text.DateFormat
import java.util.Date

// Before the hole

@Composable
fun NoRoundScreen(view: WatchView) = DialScreen {
    if (view.updateBothApps) {
        Say("Update both apps", 0.3f, 17.sp, weight = FontWeight.Bold)
        Say("The phone app and the watch app have different versions.", 0.42f, 14.sp, Colors.dim, lines = 3)
    } else {
        Say("No round", 0.32f, 18.sp, weight = FontWeight.Bold)
        Say("Start the round on the phone", 0.45f, 15.sp, Colors.dim, lines = 2)
    }
    if (view.waiting > 0) Say("${view.waiting} waiting for the phone", 0.68f, 13.sp, Colors.sign)
}

@Composable
fun StartGpsScreen(hole: HoleView, onStart: () -> Unit) = DialScreen {
    Say("Hole ${hole.name}", 0.13f, 15.sp, Colors.dim)
    Tap("Start GPS", 0.1f, 0.28f, 0.8f, side * 0.4f, onStart, Colors.mark, Colors.markInk, 25.sp, RoundedCornerShape(40.dp))
    Say("Stay outdoors", 0.76f, 13.sp, Colors.dim)
}

@Composable
fun FindingGpsScreen(hole: HoleView, onOpen: () -> Unit) = DialScreen {
    Say("Finding GPS…", 0.2f, 18.sp, weight = FontWeight.Bold)
    Say("The watch vibrates when the GPS is ready", 0.33f, 13.sp, Colors.dim, lines = 2)
    Tap("Go to hole ${hole.name}", 0.15f, 0.6f, 0.7f, 50.dp, onOpen)
}

@Composable
fun BatterySaverScreen(onSettings: () -> Unit, onWithoutGps: () -> Unit) = DialScreen {
    Say("Battery Saver is on", 0.1f, 15.sp, Colors.sign, FontWeight.Bold)
    Say("It stops the GPS. Marks have no position.", 0.2f, 13.sp, lines = 3)
    Tap("Open settings", 0.1f, 0.42f, 0.8f, 52.dp, onSettings, Colors.mark, Colors.markInk, 16.sp)
    Tap("Play without GPS", 0.17f, 0.7f, 0.66f, 48.dp, onWithoutGps, size = 13.sp)
}

/** No distance shows here, because the system usually updates this screen only one time each minute. */
@Composable
fun AlwaysOnScreen(view: WatchView) = DialScreen {
    val hole = view.hole
    if (hole == null) {
        Say("me-disc", 0.45f, 16.sp, Colors.dim)
        return@DialScreen
    }
    Say(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()), 0.12f, 15.sp, Colors.dim)
    Say("Hole ${hole.name} · Par ${hole.par}", 0.27f, 15.sp, Colors.dim)
    Say("Score ${hole.score}", 0.44f, 26.sp, Colors.dim)
    Say(view.signs.text(), 0.7f, 13.sp, Colors.sign.copy(alpha = 0.7f), lines = 2)
}

// The hole

private sealed interface Open {
    data object Hole : Open
    data object More : Open
    data object Penalty : Open
    data class PenaltyLie(val reason: PenaltyReason) : Open
    data object PuttRange : Open
    data object AskEnd : Open
    data object Conflict : Open
    data object LastHole : Open
}

@Composable
fun HoleScreens(controller: WatchController, view: WatchView, onStartGps: () -> Unit) {
    val hole = view.hole!!
    var open by remember(hole.roundId, hole.holeId) { mutableStateOf<Open>(Open.Hole) }
    val close = { open = Open.Hole }
    fun tap(action: WatchApp.() -> Unit) {
        controller.update(action)
        close()
    }
    val next = {
        when {
            hole.nextHole == null -> open = Open.LastHole
            hole.started && !hole.ended -> open = Open.AskEnd
            else -> tap { nextHole() }
        }
    }
    BackHandler(enabled = open != Open.Hole, onBack = close)
    val conflict = hole.conflict
    if (conflict != null && open == Open.Hole && view.showConflict) open = Open.Conflict
    if (conflict == null && open == Open.Conflict) open = Open.Hole

    when (val shown = open) {
        Open.Hole -> when {
            hole.prompt != null -> PromptScreen(hole, hole.prompt!!, controller)
            hole.ended -> EndedScreen(hole, view.signs, controller, onNext = next, onList = { open = Open.More })
            else -> HoleScreen(hole, view.signs, controller) { open = Open.More }
        }
        Open.More -> MoreList(hole, controller, next, close, onOpen = { open = it }, onStartGps.takeIf { Sign.GpsOff in view.signs })
        Open.Penalty -> WatchList("Penalty: which reason?", close) {
            items(PenaltyReason.entries.size) { index ->
                val reason = PenaltyReason.entries[index]
                ListTap(reason.label, {
                    if (reason.asksForLie) open = Open.PenaltyLie(reason) else tap { penalty(reason, here = false) }
                }, color = Colors.penalty)
            }
        }
        is Open.PenaltyLie -> DialScreen {
            Say(shown.reason.label, 0.12f, 16.sp, weight = FontWeight.Bold)
            Say("Next throw from?", 0.21f, 14.sp, Colors.dim)
            Tap("Here", 0.08f, 0.33f, 0.84f, 56.dp, { tap { penalty(shown.reason, here = true) } }, Colors.mark, Colors.markInk, 20.sp)
            Tap("Previous lie", 0.12f, 0.63f, 0.76f, 52.dp, { tap { penalty(shown.reason, here = false) } }, size = 16.sp)
        }
        Open.PuttRange -> WatchList("Putt range", close) {
            val choices = PUTT_RANGES + PuttChoice.NOT_A_PUTT
            items(choices.size) { index ->
                val choice = choices[index]
                val color = if (hole.puttChoice?.choice == choice) Colors.selected else Colors.plain
                ListTap(choice.label, { hole.puttAfterThrowId?.let { id -> tap { answerPutt(id, choice) } } }, color = color)
            }
        }
        Open.AskEnd -> DialScreen {
            Say("Hole ${hole.name}", 0.1f, 15.sp, weight = FontWeight.Bold)
            Say("Last throw in the basket?", 0.2f, 14.sp)
            Say("Score ${hole.score + 1}", 0.31f, 14.sp, Colors.dim)
            Tap("Yes", 0.08f, 0.42f, 0.84f, 54.dp, { tap { nextHole(lastThrowInBasket = true) } }, Colors.basket, Colors.basketInk, 20.sp)
            Tap("No, not ended", 0.17f, 0.71f, 0.66f, 48.dp, { tap { nextHole() } }, size = 14.sp)
        }
        Open.Conflict -> if (conflict != null) DialScreen {
            Say("Hole ${hole.name}", 0.08f, 15.sp, weight = FontWeight.Bold)
            Say("Which is correct?", 0.17f, 15.sp)
            Tap("Watch\n${conflict.watch.score}", 0.07f, 0.3f, 0.42f, side * 0.36f, { tap { chooseVersion(Device.WATCH) } }, size = 22.sp)
            Tap("Phone\n${conflict.phone.score}", 0.51f, 0.3f, 0.42f, side * 0.36f, { tap { chooseVersion(Device.PHONE) } }, size = 22.sp)
            Tap("Later", 0.27f, 0.72f, 0.46f, 48.dp, { tap { later() } })
        }
        Open.LastHole -> DialScreen {
            Say(if (hole.ended) "Last hole ended" else "Last hole", 0.25f, 17.sp, weight = FontWeight.Bold)
            Say("Finish the round on the phone", 0.38f, 15.sp, Colors.dim, lines = 2)
            Tap("Back", 0.27f, 0.65f, 0.46f, 48.dp, close)
        }
    }
}

@Composable
private fun PromptScreen(hole: HoleView, site: SiteKind, controller: WatchController) = DialScreen {
    val name = site.label
    Say(if (hole.ended) "Hole ${hole.name} ended · Score ${hole.score}" else "Hole ${hole.name} · Par ${hole.par}", 0.11f, 13.sp, Colors.dim)
    Say("Stand at the $name", 0.21f, 16.sp)
    Tap("Mark the $name", 0.08f, 0.34f, 0.84f, 64.dp, { controller.update { markFirst(site) } }, Colors.mark, Colors.markInk, 19.sp)
    Tap("Skip", 0.27f, 0.7f, 0.46f, 48.dp, { controller.update { skipPrompt(site) } })
}

/** The crown opens the list. It never changes data. */
@Composable
private fun Modifier.crownOpens(onList: () -> Unit): Modifier {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    return onRotaryScrollEvent {
        if (it.verticalScrollPixels > 0) onList()
        true
    }.focusRequester(focus).focusable()
}

@Composable
private fun HoleScreen(hole: HoleView, signs: List<Sign>, controller: WatchController, onList: () -> Unit) {
    val mark = { controller.update { mark() } }
    DialScreen(Modifier.crownOpens(onList).doublePinch(mark)) {
        val distance = hole.distance
        val number = distance?.let { (if (it.approximate) "≈" else "") + metersToFeet(it.meters) } ?: "–"
        val large = distance?.approximate == true
        val question = hole.question
        Say(if (question == null) "Hole ${hole.name} · Par ${hole.par}" else "Hole ${hole.name} · $number ft", 0.045f, 13.sp, Colors.dim, width = 0.6f)
        when (question) {
            is Question.Fairway -> {
                Tap("Fairway", 0.1f, 0.125f, 0.395f, 48.dp, { controller.update { answerFairway(question.throwId, true) } }, Colors.fairway)
                Tap("Off", 0.505f, 0.125f, 0.395f, 48.dp, { controller.update { answerFairway(question.throwId, false) } }, Colors.off)
            }
            is Question.PuttRange -> PUTT_RANGES.forEachIndexed { index, range ->
                Tap(
                    listOf("0–11", "11–33", "33–66")[index], 0.105f + index * 0.265f, 0.125f, 0.26f, 48.dp,
                    { controller.update { answerPutt(question.afterThrowId, range) } },
                    if (range == question.suggested) Colors.selected else Colors.plain, size = 13.sp, shape = RoundedCornerShape(14.dp),
                )
            }
            null -> {
                Say(if (distance == null) number else "$number ft", 0.105f, 34.sp, if (large) Colors.sign else Color.White, FontWeight.Bold)
                val note = buildList {
                    if (large) add("GPS ±${metersToFeet(distance.errorM)} ft")
                    if (signs.isNotEmpty()) add(signs.text())
                }
                if (note.isEmpty()) Say("Score ${hole.score}", 0.285f, 13.sp, Colors.dim) else Say(note.joinToString(" · "), 0.285f, 12.sp, Colors.sign, width = 0.94f)
            }
        }
        val text = when (hole.markState) {
            MarkState.FINDING -> "Finding position…"
            MarkState.MARKED -> "Marked ✓"
            MarkState.READY -> if (hole.band == Band.MISSED_AND_BASKET) "Missed,\nMark" else "Mark"
        }
        val color = if (hole.markState == MarkState.READY) Colors.mark else Colors.markOff
        val height = side * 0.36f
        if (hole.band == Band.MARK) {
            val size = if (hole.markState == MarkState.FINDING) 19.sp else 26.sp
            Tap(text, 0f, 0.36f, 1f, height, mark, color, Colors.markInk, size, RoundedCornerShape(0.dp))
        } else {
            Tap(text, 0f, 0.36f, 0.49f, height, mark, color, Colors.markInk, 17.sp, RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
            Tap(
                "In the\nbasket", 0.51f, 0.36f, 0.49f, height, { controller.update { inBasket() } },
                Colors.basket, Colors.basketInk, 17.sp, RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
            )
        }
        Tap(
            "Undo", 0.14f, 0.745f, 0.35f, 48.dp, { controller.update { undo() } }, enabled = hole.canUndo, size = 14.sp,
            shape = RoundedCornerShape(10.dp, 10.dp, 10.dp, 40.dp),
        )
        Tap("Score ${hole.score}\nmore", 0.51f, 0.745f, 0.35f, 48.dp, onList, size = 13.sp, shape = RoundedCornerShape(10.dp, 10.dp, 40.dp, 10.dp))
    }
}

@Composable
private fun EndedScreen(hole: HoleView, signs: List<Sign>, controller: WatchController, onNext: () -> Unit, onList: () -> Unit) =
    DialScreen(Modifier.crownOpens(onList)) {
        val difference = hole.score - hole.par
        Say("Hole ${hole.name} · Par ${hole.par}", 0.07f, 13.sp, Colors.dim, width = 0.6f)
        Say("${hole.score}", 0.13f, 34.sp, weight = FontWeight.Bold)
        val result = if (difference > 0) "+$difference" else if (difference < 0) "−${-difference}" else "Par"
        Say(listOf(result, signs.text()).filter { it.isNotEmpty() }.joinToString(" · "), 0.32f, 13.sp, if (signs.isEmpty()) Colors.dim else Colors.sign, width = 0.96f)
        val part = 48.dp / side
        Tap("−", 0.05f, 0.42f, part, 48.dp, { controller.update { minus() } }, size = 22.sp)
        Tap("Undo", 0.29f, 0.42f, 0.42f, 48.dp, { controller.update { undo() } }, enabled = hole.canUndo)
        Tap("+", 0.95f - part, 0.42f, part, 48.dp, { controller.update { plus() } }, size = 22.sp)
        val text = hole.nextHole?.let { "Hole ${it.name} ›" } ?: "Last hole ›"
        Tap(text, 0f, 0.68f, 1f, side * 0.32f, onNext, Colors.mark, Colors.markInk, 20.sp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), lift = 12.dp)
    }

@Composable
private fun MoreList(
    hole: HoleView,
    controller: WatchController,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onOpen: (Open) -> Unit,
    onStartGps: (() -> Unit)?,
) {
    fun tap(action: WatchApp.() -> Unit) {
        controller.update(action)
        onBack()
    }
    WatchList("Hole ${hole.name} · Score ${hole.score}", onBack) {
        if (!hole.ended) {
            item { ListTap("In the basket", { tap { inBasket() } }, color = Colors.basket, ink = Colors.basketInk) }
            item { ListTap("Penalty", { onOpen(Open.Penalty) }, color = Colors.penalty) }
        }
        item { ListTap("Undo", { tap { undo() } }, enabled = hole.canUndo) }
        item {
            TwoTaps(
                "−", { controller.update { minus() } }, true,
                "+", { controller.update { plus() } }, true,
            )
        }
        if (hole.puttAfterThrowId != null) item { ListTap("Putt range", { onOpen(Open.PuttRange) }) }
        if (hole.conflict != null) item { ListTap("Which score is correct?", { onOpen(Open.Conflict) }) }
        if (onStartGps != null) item { ListTap("Start GPS", { onStartGps(); onBack() }, color = Colors.mark, ink = Colors.markInk) }
        item {
            TwoTaps(
                "‹ Hole", { tap { previousHole() } }, hole.previousHole != null,
                "Hole ›", onNext, true,
            )
        }
    }
}

@Composable
private fun TwoTaps(first: String, onFirst: () -> Unit, firstEnabled: Boolean, second: String, onSecond: () -> Unit, secondEnabled: Boolean) =
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ListTap(first, onFirst, Modifier.weight(1f), enabled = firstEnabled)
        ListTap(second, onSecond, Modifier.weight(1f), enabled = secondEnabled)
    }

/** The crown scrolls the list. */
@Composable
private fun WatchList(title: String, onBack: () -> Unit, content: ScalingLazyListScope.() -> Unit) {
    val state = rememberScalingLazyListState(initialCenterItemIndex = 1)
    ScreenScaffold(scrollState = state) {
        ScalingLazyColumn(Modifier.fillMaxWidth(), state = state, horizontalAlignment = Alignment.CenterHorizontally) {
            item { Text(title, Modifier.padding(8.dp), fontSize = 14.sp, textAlign = TextAlign.Center) }
            content()
            item { ListTap("Back", onBack) }
        }
    }
}

// The words of the screens

/** Two signs do not have space for the word "waiting". */
private fun List<Sign>.text() = joinToString(" · ") { if (size > 1) it.label.removeSuffix(" waiting") else it.label }

private val Sign.label
    get() = when (this) {
        is Sign.NoPhone -> if (waiting == 0) "no phone" else "no phone · $waiting waiting"
        Sign.Check -> "check"
        Sign.FindingGps -> "finding GPS"
        Sign.GpsOff -> "GPS off"
        Sign.BatterySaver -> "Battery Saver"
    }
