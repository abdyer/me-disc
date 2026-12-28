package com.andydyer.medisc.watch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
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
import com.andydyer.medisc.shared.siteName
import com.andydyer.medisc.shared.WatchApp
import com.andydyer.medisc.shared.WatchView
import com.andydyer.medisc.shared.label
import com.andydyer.medisc.shared.metersToFeet
import java.text.DateFormat
import java.util.Date

private val colors @Composable get() = MaterialTheme.colorScheme
private val type @Composable get() = MaterialTheme.typography

// Before the hole

@Composable
fun NoRoundScreen(view: WatchView) = DialScreen {
    if (view.updateBothApps) {
        Say("Update both apps", 0.3f, type.titleMedium)
        Say("The phone app and the watch app have different versions.", 0.42f, type.bodyMedium, colors.onSurfaceVariant, lines = 3)
    } else {
        Say("No round", 0.32f, type.titleMedium)
        Say("Start the round on the phone", 0.45f, type.bodyMedium, colors.onSurfaceVariant, lines = 2)
    }
    if (view.waiting > 0) Say("${view.waiting} waiting for the phone", 0.68f, type.bodySmall, colors.sign)
}

@Composable
fun StartGpsScreen(hole: HoleView, onStart: () -> Unit) = DialScreen {
    Say("Hole ${hole.name}", 0.13f, type.bodyMedium, colors.onSurfaceVariant)
    Press("Start GPS", 0.1f, 0.28f, 0.8f, side * 0.4f, onStart, Look.PRIMARY, type.displaySmall)
    Say("Stay outdoors", 0.76f, type.bodySmall, colors.onSurfaceVariant)
}

@Composable
fun FindingGpsScreen(hole: HoleView, onOpen: () -> Unit) = DialScreen {
    Say("Finding GPS…", 0.2f, type.titleMedium)
    Say("The watch vibrates when the GPS is ready", 0.33f, type.bodySmall, colors.onSurfaceVariant, lines = 2)
    Press("Go to hole ${hole.name}", 0.15f, 0.6f, 0.7f, 50.dp, onOpen)
}

@Composable
fun BatterySaverScreen(onSettings: () -> Unit, onWithoutGps: () -> Unit) = DialScreen {
    Say("Battery Saver is on", 0.1f, type.titleSmall, colors.sign)
    Say("It stops the GPS. Marks have no position.", 0.2f, type.bodySmall, lines = 3)
    Press("Open settings", 0.1f, 0.42f, 0.8f, 52.dp, onSettings, Look.PRIMARY, type.titleMedium)
    Press("Play without GPS", 0.17f, 0.7f, 0.66f, 48.dp, onWithoutGps, style = type.labelSmall)
}

/** No distance shows here, because the system usually updates this screen only one time each minute. */
@Composable
fun AlwaysOnScreen(view: WatchView) = DialScreen {
    val hole = view.hole
    if (hole == null) {
        Say("MeDisc", 0.45f, type.titleMedium, colors.onSurfaceVariant)
        return@DialScreen
    }
    Say(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()), 0.12f, type.bodyMedium, colors.onSurfaceVariant)
    Say(hole.title, 0.27f, type.bodyMedium, colors.onSurfaceVariant)
    Say("Score ${hole.score}", 0.44f, type.displaySmall, colors.onSurfaceVariant)
    Say(view.signs.text(), 0.7f, type.bodySmall, colors.sign.copy(alpha = 0.7f), lines = 2)
}

// The hole

/** The name of the basket shows only if the hole has more than one. For example "Hole 1 · A · Par 3". */
private val HoleView.title
    get() = listOfNotNull("Hole $name", basketName.takeIf { facts.hole.baskets.size > 1 }, "Par $par").joinToString(" · ")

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
                }, look = Look.PENALTY)
            }
        }
        is Open.PenaltyLie -> DialScreen {
            Say(shown.reason.label, 0.12f, type.titleMedium)
            Say("Next throw from?", 0.21f, type.bodyMedium, colors.onSurfaceVariant)
            Press("Here", 0.08f, 0.33f, 0.84f, 56.dp, { tap { penalty(shown.reason, here = true) } }, Look.PRIMARY, type.titleLarge)
            Press("Previous lie", 0.12f, 0.63f, 0.76f, 52.dp, { tap { penalty(shown.reason, here = false) } }, style = type.titleMedium)
        }
        Open.PuttRange -> WatchList("Putt range", close) {
            val choices = PUTT_RANGES + PuttChoice.NOT_A_PUTT
            items(choices.size) { index ->
                val choice = choices[index]
                val look = if (hole.puttChoice?.choice == choice) Look.SELECTED else Look.PLAIN
                ListTap(choice.label, { hole.puttAfterThrowId?.let { id -> tap { answerPutt(id, choice) } } }, look)
            }
        }
        Open.AskEnd -> DialScreen {
            Say("Hole ${hole.name}", 0.1f, type.titleSmall)
            Say("Last throw in the basket?", 0.2f, type.bodyMedium)
            Say("Score ${hole.score + 1}", 0.31f, type.bodyMedium, colors.onSurfaceVariant)
            Press("Yes", 0.08f, 0.42f, 0.84f, 54.dp, { tap { nextHole(lastThrowInBasket = true) } }, Look.BASKET, type.titleLarge)
            Press("No, not ended", 0.17f, 0.71f, 0.66f, 48.dp, { tap { nextHole() } }, style = type.labelMedium)
        }
        Open.Conflict -> if (conflict != null) DialScreen {
            Say("Hole ${hole.name}", 0.08f, type.titleSmall)
            Say("Which is correct?", 0.17f, type.bodyMedium)
            Press("Watch\n${conflict.watch.score}", 0.07f, 0.3f, 0.42f, side * 0.36f, { tap { chooseVersion(Device.WATCH) } }, style = type.titleLarge)
            Press("Phone\n${conflict.phone.score}", 0.51f, 0.3f, 0.42f, side * 0.36f, { tap { chooseVersion(Device.PHONE) } }, style = type.titleLarge)
            Press("Later", 0.27f, 0.72f, 0.46f, 48.dp, { tap { later() } })
        }
        Open.LastHole -> DialScreen {
            Say(if (hole.ended) "Last hole ended" else "Last hole", 0.25f, type.titleMedium)
            Say("Finish the round on the phone", 0.38f, type.bodyMedium, colors.onSurfaceVariant, lines = 2)
            Press("Back", 0.27f, 0.65f, 0.46f, 48.dp, close)
        }
    }
}

@Composable
private fun PromptScreen(hole: HoleView, site: SiteKind, controller: WatchController) = DialScreen {
    val name = hole.facts.siteName(site)
    Say(if (hole.ended) "Hole ${hole.name} ended · Score ${hole.score}" else hole.title, 0.11f, type.bodySmall, colors.onSurfaceVariant)
    Say("Stand at $name", 0.21f, type.titleMedium)
    Press("Mark $name", 0.08f, 0.34f, 0.84f, 64.dp, { controller.update { markFirst(site) } }, Look.PRIMARY, type.titleLarge)
    Press("Skip", 0.27f, 0.7f, 0.46f, 48.dp, { controller.update { skipPrompt(site) } })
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
        Say(if (question == null) hole.title else "Hole ${hole.name} · $number ft", 0.045f, type.bodySmall, colors.onSurfaceVariant, width = 0.6f)
        when (question) {
            is Question.Fairway -> {
                val round = MaterialTheme.shapes.extraLarge
                Area("Fairway", 0.1f, 0.125f, 0.395f, 48.dp, { controller.update { answerFairway(question.throwId, true) } }, round, colors.primaryContainer)
                Area("Off", 0.505f, 0.125f, 0.395f, 48.dp, { controller.update { answerFairway(question.throwId, false) } }, round, colors.tertiaryContainer)
            }
            is Question.PuttRange -> PUTT_RANGES.forEachIndexed { index, range ->
                Area(
                    listOf("0–11", "11–33", "33–66")[index], 0.105f + index * 0.265f, 0.125f, 0.26f, 48.dp,
                    { controller.update { answerPutt(question.afterThrowId, range) } },
                    MaterialTheme.shapes.medium,
                    color = if (range == question.suggested) colors.secondaryContainer else colors.surfaceContainer,
                    style = type.labelSmall,
                )
            }
            null -> {
                Say(if (distance == null) number else "$number ft", 0.105f, type.displayMedium, if (large) colors.sign else colors.onSurface)
                val note = buildList {
                    if (large) add("GPS ±${metersToFeet(distance.errorM)} ft")
                    if (signs.isNotEmpty()) add(signs.text())
                }
                if (note.isEmpty()) Say("Score ${hole.score}", 0.285f, type.bodySmall, colors.onSurfaceVariant) else Say(note.joinToString(" · "), 0.285f, type.bodyExtraSmall, colors.sign, width = 0.94f)
            }
        }
        val text = when (hole.markState) {
            MarkState.FINDING -> "Finding position…"
            MarkState.MARKED -> "Marked ✓"
            MarkState.READY -> if (hole.band == Band.MISSED_AND_BASKET) "Missed,\nMark" else "Mark"
        }
        val color = if (hole.markState == MarkState.READY) colors.primary else colors.primaryDim
        val height = side * 0.36f
        if (hole.band == Band.MARK) {
            val style = if (hole.markState == MarkState.FINDING) type.titleLarge else type.displaySmall
            Area(text, 0f, 0.36f, 1f, height, mark, RectangleShape, color, colors.onPrimary, style)
        } else {
            val left = RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp)
            Area(text, 0f, 0.36f, 0.49f, height, mark, left, color, colors.onPrimary, type.titleMedium)
            Area(
                "In the\nbasket", 0.51f, 0.36f, 0.49f, height, { controller.update { inBasket() } },
                RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp), colors.tertiary, colors.onTertiary, type.titleMedium,
            )
        }
        Area(
            "Undo", 0.14f, 0.745f, 0.35f, 48.dp, { controller.update { undo() } },
            RoundedCornerShape(10.dp, 10.dp, 10.dp, 40.dp), enabled = hole.canUndo,
        )
        Area("Score ${hole.score}\nmore", 0.51f, 0.745f, 0.35f, 48.dp, onList, RoundedCornerShape(10.dp, 10.dp, 40.dp, 10.dp), style = type.labelSmall)
    }
}

@Composable
private fun EndedScreen(hole: HoleView, signs: List<Sign>, controller: WatchController, onNext: () -> Unit, onList: () -> Unit) =
    DialScreen(Modifier.crownOpens(onList)) {
        val difference = hole.score - hole.par
        Say(hole.title, 0.07f, type.bodySmall, colors.onSurfaceVariant, width = 0.6f)
        Say("${hole.score}", 0.13f, type.displayMedium)
        val result = if (difference > 0) "+$difference" else if (difference < 0) "−${-difference}" else "Par"
        Say(listOf(result, signs.text()).filter { it.isNotEmpty() }.joinToString(" · "), 0.32f, type.bodySmall, if (signs.isEmpty()) colors.onSurfaceVariant else colors.sign, width = 0.96f)
        val part = 48.dp / side
        Press("−", 0.05f, 0.42f, part, 48.dp, { controller.update { minus() } }, style = type.titleLarge)
        Press("Undo", 0.29f, 0.42f, 0.42f, 48.dp, { controller.update { undo() } }, enabled = hole.canUndo)
        Press("+", 0.95f - part, 0.42f, part, 48.dp, { controller.update { plus() } }, style = type.titleLarge)
        val text = hole.nextHole?.let { "Hole ${it.name} ›" } ?: "Last hole ›"
        Area(
            text, 0f, 0.68f, 1f, side * 0.32f, onNext, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            colors.primary, colors.onPrimary, type.titleLarge, lift = 12.dp,
        )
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
            item { ListTap("In the basket", { tap { inBasket() } }, look = Look.BASKET) }
            item { ListTap("Penalty", { onOpen(Open.Penalty) }, look = Look.PENALTY) }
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
        if (onStartGps != null) item { ListTap("Start GPS", { onStartGps(); onBack() }, look = Look.PRIMARY) }
        item {
            TwoTaps(
                "‹ Hole", { tap { previousHole() } }, hole.previousHole != null,
                "Hole ›", onNext, true,
            )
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
