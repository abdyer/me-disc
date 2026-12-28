package com.andydyer.medisc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andydyer.medisc.shared.ConflictView
import com.andydyer.medisc.shared.Device
import com.andydyer.medisc.shared.HoleRef
import com.andydyer.medisc.shared.HoleView
import com.andydyer.medisc.shared.Lie
import com.andydyer.medisc.shared.MarkedAgain
import com.andydyer.medisc.shared.PUTT_RANGES
import com.andydyer.medisc.shared.PenaltyReason
import com.andydyer.medisc.shared.PhoneView
import com.andydyer.medisc.shared.PuttChoice
import com.andydyer.medisc.shared.SiteKind
import com.andydyer.medisc.shared.Source
import com.andydyer.medisc.shared.ThrowFacts
import com.andydyer.medisc.shared.VersionSummary
import com.andydyer.medisc.shared.Zone
import com.andydyer.medisc.shared.label
import com.andydyer.medisc.shared.metersToFeet

@Composable
fun HoleSheets(ui: Ui, view: PhoneView, hole: HoleView, sheet: HoleSheet?, onSheet: (HoleSheet?) -> Unit) {
    val close = { onSheet(null) }
    when (sheet) {
        null -> Unit
        HoleSheet.Menu -> HoleMenu(ui, view, hole, onSheet)
        HoleSheet.Penalty -> PenaltySheet(ui, hole.holeId, onSheet)
        is HoleSheet.PenaltyLie -> Sheet(close) {
            SheetTitle("${sheet.reason.label}: next throw from?")
            Tap("Here", { ui.run { onHole(hole.holeId) { penalty(sheet.reason, here = true) } }; close() }, Modifier.wide(), Look.PRIMARY, height = 72.dp)
            Tap("Previous lie", { ui.run { onHole(hole.holeId) { penalty(sheet.reason, here = false) } }; close() }, Modifier.wide(), height = 64.dp)
            Tap("Cancel", close, Modifier.wide(), Look.TEXT)
        }
        HoleSheet.AskEnd -> Sheet(close) {
            SheetTitle("Hole ${hole.name}. Last throw in the basket?")
            Text("Score ${hole.score + 1}")
            Tap("Yes", { ui.run { onHole(hole.holeId) { nextHole(lastThrowInBasket = true) } }; close() }, Modifier.wide(), Look.BASKET, height = 64.dp)
            Tap("No, not ended", { ui.run { onHole(hole.holeId) { nextHole() } }; close() }, Modifier.wide(), height = 56.dp)
            Tap("Cancel", close, Modifier.wide(), Look.TEXT)
        }
        is HoleSheet.Throws -> view.holeOf(hole.roundId, sheet.holeId)?.let { ThrowList(ui, it, onSheet) }
        is HoleSheet.Details -> {
            val shown = view.holeOf(hole.roundId, sheet.holeId)
            val thrown = shown?.throws?.firstOrNull { it.id == sheet.throwId }
            // Undo can remove the throw of this sheet. The list then shows.
            if (shown != null && thrown != null) ThrowDetails(ui, shown, thrown, onSheet)
            else if (shown != null) ThrowList(ui, shown, onSheet)
        }
        is HoleSheet.MarkAgain -> MarkAgainSheet(ui, hole.holeId, sheet.site, close)
        HoleSheet.NewTee -> NewTeeSheet(hole.facts.hole, close, button = "Add and use this tee") { name ->
            val courseId = view.live!!.course.id
            ui.run { setTee(hole.roundId, hole.holeId, addTee(courseId, hole.holeId, name)) }
        }
        HoleSheet.Finish -> FinishSheet(ui, view, close)
        HoleSheet.Conflict -> hole.conflict?.let { ConflictSheet(ui, hole, it, close) }
        HoleSheet.PastTee -> Sheet(close) {
            SheetTitle("Hole ${hole.name}") { Tap("Close", close, look = Look.TEXT) }
            Label("Tee that you used")
            Chips {
                hole.facts.hole.tees.forEach { tee ->
                    Chip(tee.name, tee.id == hole.facts.tee.id) { ui.run { setTee(hole.roundId, hole.holeId, tee.id) } }
                }
            }
            Small("The hole uses the par and the position of this tee.")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) = FlowRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
) { content() }

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) =
    Tap(text, onClick, look = if (selected) Look.SELECTED else Look.PLAIN, size = 14.sp)

@Composable
private fun PenaltySheet(ui: Ui, holeId: String, onSheet: (HoleSheet?) -> Unit) = Sheet({ onSheet(null) }) {
    SheetTitle("Penalty: which reason?")
    PenaltyReason.entries.forEach { reason ->
        val text = when (reason) {
            PenaltyReason.OB -> "OB (out of bounds)"
            PenaltyReason.MANDATORY -> "Mandatory (missed)"
            PenaltyReason.LOST -> "Lost disc"
            else -> reason.label
        }
        Tap(text, {
            if (reason.asksForLie) {
                onSheet(HoleSheet.PenaltyLie(reason))
            } else {
                ui.run { onHole(holeId) { penalty(reason, here = false) } }
                onSheet(null)
            }
        }, Modifier.wide(), Look.PENALTY, height = 56.dp)
    }
    Tap("Cancel", { onSheet(null) }, Modifier.wide(), Look.TEXT)
}

@Composable
private fun HoleMenu(ui: Ui, view: PhoneView, hole: HoleView, onSheet: (HoleSheet?) -> Unit) = Sheet({ onSheet(null) }) {
    val live = view.live ?: return@Sheet
    SheetTitle("Hole ${hole.name}") { Tap("Close", { onSheet(null) }, look = Look.TEXT) }
    Label("Tee")
    Chips {
        hole.facts.hole.tees.forEach { tee ->
            Chip(tee.name, tee.id == hole.facts.tee.id) { ui.run { setTee(hole.roundId, hole.holeId, tee.id) } }
        }
        Tap("+ Tee", { onSheet(HoleSheet.NewTee) }, look = Look.TEXT)
    }
    Line {
        Text("Par of tee ${hole.teeName}", Modifier.weight(1f))
        Stepper("${hole.par}", { ui.run { onHole(hole.holeId) { setPar(hole.par - 1) } } }, { ui.run { onHole(hole.holeId) { setPar(hole.par + 1) } } }, "par", minusEnabled = hole.par > 1)
    }
    Line {
        SiteKind.entries.forEach { site ->
            val name = site.label
            val position = hole.facts.position(site)
            Tap(if (position == null) "Mark the $name" else "Mark the $name again", {
                if (position == null) {
                    ui.mark { onHole(hole.holeId) { markFirst(site) } }
                    onSheet(null)
                } else {
                    onSheet(HoleSheet.MarkAgain(site))
                }
            }, Modifier.weight(1f), size = 14.sp)
        }
    }
    view.holeStats(hole.holeId, hole.facts.tee.id)?.let {
        Text("Your average from tee ${hole.teeName}: ${average(it.average)} · Best: ${it.best} (${count(it.rounds, "round")})")
    }
    Label("Go to a hole")
    live.round.holes.chunked(6).forEach { row ->
        Line {
            row.forEach { record ->
                ScoreCell(live, record, Modifier.weight(1f), selected = record.holeId == hole.holeId) {
                    ui.run { goTo(record.holeId) }
                    onSheet(null)
                }
            }
            repeat(6 - row.size) { Column(Modifier.weight(1f)) {} }
        }
    }
    Line {
        Tap("Home screen", { onSheet(null); ui.only(Screen.Home) }, Modifier.weight(1f))
        Tap("Finish the round", { onSheet(HoleSheet.Finish) }, Modifier.weight(1f), Look.PENALTY)
    }
}

@Composable
private fun MarkAgainSheet(ui: Ui, holeId: String, site: SiteKind, onClose: () -> Unit) = Sheet(onClose) {
    val name = site.label
    var distance by remember { mutableStateOf<Double?>(null) }
    androidx.compose.runtime.LaunchedEffect(site) { ui.ask({ distanceFromMark(site) }) { distance = it } }
    SheetTitle("The $name has a position. Why do you mark it again?")
    distance?.let { Text("The new mark is ${feet(it)} from the old one.") }
    Tap("It moved", { ui.mark { onHole(holeId) { markAgain(site, MarkedAgain.IT_MOVED) } }; onClose() }, Modifier.wide(), Look.PRIMARY, height = 60.dp)
    Small("Old rounds keep the old position.")
    Tap("Correct the position", { ui.mark { onHole(holeId) { markAgain(site, MarkedAgain.CORRECT_THE_POSITION) } }; onClose() }, Modifier.wide(), height = 60.dp)
    Small("The old mark was wrong. The app calculates the distances again in all rounds that used it.")
    Tap("Cancel", onClose, Modifier.wide(), Look.TEXT)
}

@Composable
fun FinishSheet(ui: Ui, view: PhoneView, onClose: () -> Unit) {
    val check = view.finishCheck() ?: return
    val roundId = view.live!!.round.id
    Sheet(onClose) {
        SheetTitle("Finish the round?")
        Text("Total ${check.total.score} (${check.total.overPar()}) for ${count(check.total.endedHoles, "ended hole")}")
        val goTo = { hole: HoleRef -> ui.run { continueRound(); goTo(hole.id) }; ui.only(Screen.Live); onClose() }
        HoleGroup("Not ended", check.notEnded, goTo)
        HoleGroup("Not played", check.notPlayed, goTo)
        if (check.notEnded.isNotEmpty() || check.notPlayed.isNotEmpty()) {
            Small("These holes do not count in the total. Tap a hole to go to it. You can also correct it after the round.")
        }
        check.conflicts.forEach { ref ->
            view.holeOf(roundId, ref.id)?.let { hole ->
                hole.conflict?.let { ConflictChoice(ui, hole, it) }
            }
        }
        if (check.conflicts.isNotEmpty()) Small("You can also select the correct score after the round.")
        if (check.watchNotConnected) {
            Text("The watch possibly has marks that it did not send. It sends them when it connects again.", fontWeight = FontWeight.Bold)
        }
        Tap("Finish the round", {
            ui.ask({ finishRound() }) { ui.only(Screen.Summary(roundId)) }
        }, Modifier.wide(), Look.PRIMARY, height = 60.dp)
        Tap("Continue to play", onClose, Modifier.wide(), height = 56.dp)
    }
}

@Composable
private fun HoleGroup(title: String, holes: List<HoleRef>, goTo: (HoleRef) -> Unit) {
    if (holes.isEmpty()) return
    if (holes.size > 6) {
        Text("$title: ${count(holes.size, "hole")}")
        return
    }
    Label(title)
    Chips { holes.forEach { hole -> Chip(hole.name, false) { goTo(hole) } } }
}

@Composable
private fun ConflictSheet(ui: Ui, hole: HoleView, conflict: ConflictView, onClose: () -> Unit) {
    val later = { ui.run { later(conflict.forkId) }; onClose() }
    Sheet(later) {
        ConflictChoice(ui, hole, conflict)
        Small("The two devices changed this hole without a connection. If neither is correct, select one and then correct it.")
        Tap("Later", later, Modifier.wide(), Look.TEXT, height = 52.dp)
    }
}

@Composable
private fun ConflictChoice(ui: Ui, hole: HoleView, conflict: ConflictView) {
    SheetTitle("Hole ${hole.name}. Which is correct?")
    Line {
        fun choose(device: Device) = ui.run { chooseVersion(hole.roundId, hole.holeId, device) }
        Version("Watch", conflict.watch, Modifier.weight(1f)) { choose(Device.WATCH) }
        Version("Phone", conflict.phone, Modifier.weight(1f)) { choose(Device.PHONE) }
    }
}

@Composable
private fun Version(name: String, version: VersionSummary, modifier: Modifier, onClick: () -> Unit) =
    Surface(onClick, modifier, shape = RoundedCornerShape(14.dp), color = Colors.plain) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name)
            Text("${version.score}", fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold)
            Small(count(version.throws, "throw"))
        }
    }

@Composable
private fun ColumnScope.UndoTitle(ui: Ui, hole: HoleView, title: String, onSheet: (HoleSheet?) -> Unit) = SheetTitle(title) {
    Tap("Undo", { ui.run { undo(hole.roundId, hole.holeId) } }, enabled = hole.canUndo)
    Tap("Close", { onSheet(null) }, look = Look.TEXT)
}

@Composable
private fun ThrowList(ui: Ui, hole: HoleView, onSheet: (HoleSheet?) -> Unit) = Sheet({ onSheet(null) }) {
    UndoTitle(ui, hole, "Hole ${hole.name}: ${count(hole.throws.size, "throw")}, score ${hole.score}", onSheet)
    @Composable
    fun add(after: ThrowFacts?) = Tap(
        "+ Add a throw here", { ui.run { addThrow(hole.roundId, hole.holeId, after?.id) } },
        Modifier.wide(), Look.TEXT, size = 13.sp,
    )
    add(null)
    hole.throws.forEach { thrown ->
        CardTap({ onSheet(HoleSheet.Details(hole.holeId, thrown.id)) }) {
            Number(thrown)
            Column(Modifier.weight(1f)) {
                Text(if (thrown.distanceM == null) thrown.place() else "${feet(thrown.distanceM)} · ${thrown.place()}", fontWeight = FontWeight.Bold)
                val facts = listOfNotNull(
                    thrown.penalty?.let { "${it.label} +1" },
                    thrown.zone?.takeIf { it != Zone.BASKET && it != Zone.OUT_OF_BOUNDS }?.label,
                    thrown.putt?.let { if (it.choice == PuttChoice.NOT_A_PUTT) it.choice.label else "putt ${it.choice.label}" },
                )
                if (facts.isNotEmpty()) Small(facts.joinToString(" · "))
            }
            Text("›", fontSize = 22.sp)
        }
        if (!thrown.inBasket) add(thrown)
    }
}

@Composable
private fun Number(thrown: ThrowFacts) {
    val color = when {
        thrown.inBasket -> Colors.yellow
        thrown.penalty != null -> Color(0xFFA62A1D)
        thrown.unplaced -> Colors.dim
        else -> Color(0xFF24508A)
    }
    Box(Modifier.size(28.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text("${thrown.number}", color = if (thrown.inBasket) Colors.yellowInk else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Where the next throw starts. */
private fun ThrowFacts.place(): String = when {
    inBasket -> "In the basket"
    finding -> "Finding position…"
    source.lie == Lie.Previous -> "Next throw from the previous lie"
    unplaced -> "No position (unplaced throw)"
    lieToBasketM != null -> "${feet(lieToBasketM)} to the basket"
    else -> "Position marked"
}

private fun ThrowFacts.sourceText(): String? = lie?.let {
    if (it.source == Source.MOVED_BY_HAND) return "Moved by hand"
    val device = if (it.device == Device.WATCH) "watch" else "phone"
    val error = it.accuracyM?.let { meters -> ", GPS ±${metersToFeet(meters)} ft" }.orEmpty()
    "Marked on the $device$error"
}

@Composable
private fun ThrowDetails(ui: Ui, hole: HoleView, thrown: ThrowFacts, onSheet: (HoleSheet?) -> Unit) = Sheet({ onSheet(null) }) {
    val round = hole.roundId
    val id = hole.holeId
    UndoTitle(ui, hole, "Throw ${thrown.number}", onSheet)
    Column {
        Text(if (thrown.distanceM == null) thrown.place() else "${feet(thrown.distanceM)} · ${thrown.place()}", fontWeight = FontWeight.Bold)
        thrown.sourceText()?.let { Small(it) }
    }
    if (!thrown.inBasket) {
        Label("Lie after this throw")
        Chips {
            val text = if (thrown.lie == null) "Set the position" else "Move the lie"
            Tap(text, { onSheet(null); ui.open(Screen.MoveLie(round, id, thrown.id)) }, look = Look.PRIMARY, size = 14.sp)
            if (thrown.penalty != null) {
                val previous = thrown.source.lie == Lie.Previous
                Chip("Previous lie", previous) {
                    if (!previous) ui.run { setPenalty(round, id, thrown.id, thrown.penalty, previousLie = true) }
                }
            }
        }
        Label("Landing zone")
        if (thrown.zoneIsCalculated) {
            Text("${thrown.zone.label} (from the ${if (thrown.zone == Zone.OUT_OF_BOUNDS) "penalty" else "position"})")
        } else Chips {
            val zones = listOf(Zone.FAIRWAY, Zone.OFF_FAIRWAY) +
                (if (thrown.lieToBasketM == null) listOf(Zone.CIRCLE_1, Zone.CIRCLE_2) else emptyList()) + null
            zones.forEach { zone -> Chip(zone.label, thrown.zone == zone) { ui.run { setZone(round, id, thrown.id, zone) } } }
        }
        Label("Penalty")
        Chips {
            (listOf(null) + PenaltyReason.entries).forEach { reason ->
                Chip(reason?.label ?: "None", thrown.penalty == reason) {
                    if (thrown.penalty != reason) ui.run { setPenalty(round, id, thrown.id, reason, previousLie = false) }
                }
            }
        }
    }
    if (!thrown.fromTee) {
        val note = if (thrown.putt?.confirmed == false) " (suggested, not confirmed)" else ""
        Label("Putt range$note")
        Chips {
            (PUTT_RANGES + PuttChoice.NOT_A_PUTT).forEach { choice ->
                Chip(choice.label, thrown.putt?.choice == choice) { ui.run { setPutt(round, id, thrown.id, choice) } }
            }
        }
    }
    Line {
        val before = hole.throws.getOrNull(thrown.number - 2)?.id
        Tap("Add a throw before", { ui.run { addThrow(round, id, before) } }, Modifier.weight(1f), size = 14.sp)
        if (!thrown.inBasket) Tap("Add a throw after", { ui.run { addThrow(round, id, thrown.id) } }, Modifier.weight(1f), size = 14.sp)
    }
    val remove = if (thrown.inBasket) "Remove. The hole is then not ended" else "Remove this throw"
    Tap(remove, { ui.run { removeThrow(round, id, thrown.id) }; onSheet(HoleSheet.Throws(id)) }, Modifier.wide(), Look.PENALTY)
}
