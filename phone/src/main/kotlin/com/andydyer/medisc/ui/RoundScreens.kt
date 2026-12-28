package com.andydyer.medisc.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.andydyer.medisc.shared.HoleRecord
import com.andydyer.medisc.shared.PUTT_RANGES
import com.andydyer.medisc.shared.PhoneView
import com.andydyer.medisc.shared.RoundState
import com.andydyer.medisc.shared.SiteKind
import com.andydyer.medisc.shared.ThrowStats
import com.andydyer.medisc.shared.label
import com.andydyer.medisc.shared.total
import java.util.Locale

@Composable
fun SummaryScreen(ui: Ui, view: PhoneView, roundId: String) {
    val state = view.data.state(roundId) ?: return
    val total = state.total()
    var delete by remember { mutableStateOf(false) }
    Page(state.course.name, onBack = { ui.only(Screen.Home) }) {
        Line {
            Column(Modifier.weight(1f)) {
                Small(view.roundNote(state.round))
                if (total.endedHoles < total.holes) SignText("${total.endedHoles} of ${total.holes} holes")
            }
            Text("${total.score}", style = MaterialTheme.typography.displaySmall)
            Text("(${total.overPar()})", style = MaterialTheme.typography.titleLarge)
        }
        state.round.holes.chunked(6).forEach { row ->
            Line {
                row.forEach { ScoreCell(state, it, Modifier.weight(1f)) { ui.open(Screen.PastHole(roundId, it.holeId)) } }
                repeat(6 - row.size) { Column(Modifier.weight(1f)) {} }
            }
        }
        if (state.round.holes.any { it.hasConflict }) Small("The holes with the word “check” have two scores.")
        view.roundStats(roundId)?.let { StatsBoxes(it) }
        Tap("Delete this round", { delete = true }, Modifier.wide(), Look.PENALTY)
    }
    if (delete) AskDialog(
        title = "Delete the round of ${date(state.round.startedAtMs)}?",
        text = "${state.course.name}, ${total.score} (${total.overPar()}). The round and its throws also go away from the " +
            "statistics. You cannot reverse this.",
        close = "Cancel",
        onClose = { delete = false },
        confirm = "Delete the round",
        deletes = true,
        onConfirm = { ui.only(Screen.Home); ui.run { deleteRound(roundId) } },
    )
}

/** The score of a hole. "…" means that the hole is not ended, and "–" means that it was not played. */
fun HoleRecord.scoreText(): String = play.let { if (it.throws.isEmpty()) "–" else if (it.ended) "${it.score}" else "${it.score}…" }

@Composable
fun ScoreCell(state: RoundState, record: HoleRecord, modifier: Modifier, selected: Boolean = false, onClick: () -> Unit) {
    val play = record.play
    val difference = play.score - play.setup.par
    val color = when {
        selected -> MaterialTheme.colorScheme.tertiary
        !play.ended -> MaterialTheme.colorScheme.surfaceContainerHighest
        difference < 0 -> golfColors.belowPar
        difference > 1 -> golfColors.farAbovePar
        difference > 0 -> golfColors.abovePar
        else -> MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val ink = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface
    ElevatedCard(onClick, modifier, colors = CardDefaults.elevatedCardColors(color, ink)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(state.course.hole(record.holeId).name, style = MaterialTheme.typography.labelMedium)
            Text(record.scoreText(), style = MaterialTheme.typography.titleLarge)
            val note = if (record.hasConflict) "check" else "par ${play.setup.par}"
            Text(note, style = MaterialTheme.typography.labelMedium, fontWeight = if (record.hasConflict) FontWeight.Bold else null)
        }
    }
}

@Composable
fun StatsBoxes(stats: ThrowStats) {
    Panel("Tee throws") {
        Fact("Fairway hits", stats.fairwayHits.text())
        Fact("Average distance", feet(stats.averageTeeThrowM))
        Fact("Longest", feet(stats.longestTeeThrowM))
    }
    Panel("Putts made") {
        PUTT_RANGES.forEach { Fact(it.label, stats.putts.getValue(it).text()) }
    }
}

fun average(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

@Composable
fun StatisticsScreen(ui: Ui, view: PhoneView) = Page("Statistics", ui::back) {
    val rounds = view.data.finished
    Small("${count(rounds.size, "finished round")} on all courses")
    StatsBoxes(view.allStats)
    if (view.data.courses.isEmpty()) return@Page
    var courseId by rememberSaveable { mutableStateOf(view.lastCourse!!.id) }
    val course = view.data.course(courseId)
    val teeNames = course.holes.teeNames()
    val basketNames = course.holes.basketNames()
    var chosenBasket by rememberSaveable { mutableStateOf<String?>(null) }
    val basketName = chosenBasket?.takeIf { it in basketNames } ?: basketNames.first()
    var chosenTee by rememberSaveable { mutableStateOf<String?>(null) }
    val teeName = chosenTee?.takeIf { it in teeNames } ?: teeNames.first()
    Label("Holes")
    if (view.data.courses.size > 1) Chips {
        view.data.courses.forEach { Chip(it.name, it.id == courseId) { courseId = it.id } }
    }
    if (basketNames.size > 1) NameChoice(SiteKind.BASKET, basketNames, basketName) { chosenBasket = it }
    if (teeNames.size > 1) NameChoice(SiteKind.TEE, teeNames, teeName) { chosenTee = it }
    Panel(course.name) {
        TableRow("Hole", "Par", "Average", "Best", "Rounds", bold = false)
        course.holes.forEach { hole ->
            val tee = hole.tees.firstOrNull { it.name == teeName } ?: return@forEach
            val basket = hole.baskets.firstOrNull { it.name == basketName } ?: return@forEach
            val stats = view.holeStats(hole.id, tee.id, basket.id)
            if (hole.hidden && stats == null) return@forEach
            TableRow(
                hole.name, "${tee.par(basket.id)}", stats?.average?.let(::average) ?: "–",
                stats?.best?.toString() ?: "–", "${stats?.rounds ?: 0}", bold = true,
            )
        }
    }
}

@Composable
private fun TableRow(vararg cells: String, bold: Boolean) = Line {
    cells.forEachIndexed { index, cell ->
        Text(
            cell, Modifier.weight(1f),
            textAlign = if (index == 0) TextAlign.Start else TextAlign.End,
            fontWeight = if (bold && index in 2..3) FontWeight.Bold else null,
            style = if (bold) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
