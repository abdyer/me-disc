package com.andydyer.medisc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.andydyer.medisc.R
import com.andydyer.medisc.shared.Course
import com.andydyer.medisc.shared.PhoneView
import com.andydyer.medisc.shared.Round
import com.andydyer.medisc.shared.SavedMessage
import com.andydyer.medisc.shared.label
import com.andydyer.medisc.shared.total

fun Modifier.wide() = fillMaxWidth()

@Composable
fun HomeScreen(ui: Ui, view: PhoneView) {
    val files = rememberFiles(ui, view)
    if (view.data.isEmpty) {
        EmptyHome(ui, view, files)
        return
    }
    Page("me-disc", onBack = null) {
        WatchMessages(ui, view)
        val live = view.live
        if (live != null) {
            val text = "${live.course.name} · Hole ${view.hole?.name} · Total ${live.total().overPar()}"
            PlayButton("Continue the round", text) { ui.open(Screen.Live) }
        } else {
            val course = view.lastCourse!!
            val note = if (view.data.rounds.isEmpty()) "No rounds yet" else "The course of the last round"
            PlayButton("Play ${course.name}", note) { ui.open(Screen.StartRound(course.id)) }
        }
        if (view.showExportReminder) {
            Message("${view.roundsSinceExport} finished rounds without an export.") {
                Tap("Export", files.export, Modifier.weight(1f), Look.PRIMARY)
                Tap("Not now", { ui.run { closeExportReminder() } }, Modifier.weight(1f))
            }
        }
        val others = view.data.courses.filter { it.id != (live?.course ?: view.lastCourse)?.id }
        Label("Other courses")
        others.forEach { CourseCard(ui, view, it) }
        Tap("New course", { ui.open(Screen.NewCourse) }, Modifier.wide(), icon = R.drawable.ic_add)
        if (view.data.finished.isNotEmpty()) {
            Label("Last rounds")
            view.data.finished.take(3).forEach { RoundCard(ui, view, it) }
            Tap("All rounds", { ui.open(Screen.AllRounds) }, Modifier.wide(), Look.TEXT)
        }
        Line {
            Tap("Statistics", { ui.open(Screen.Statistics) }, Modifier.weight(1f))
            val warning = if (files.backupWarning != null) "  !" else ""
            Tap("Settings$warning", { ui.open(Screen.Settings) }, Modifier.weight(1f))
        }
    }
    files.Sheets()
}

@Composable
private fun EmptyHome(ui: Ui, view: PhoneView, files: Files) {
    Page("me-disc", onBack = null) {
        WatchMessages(ui, view)
        Text("There are no courses and no rounds.")
        Tap("Add a course", { ui.open(Screen.NewCourse) }, Modifier.wide(), Look.PRIMARY, height = 64.dp)
        Tap("Import a file", files.import, Modifier.wide(), height = 56.dp)
        if (view.hasSafetyCopy) Tap("Go back to the old data", files.goBack, Modifier.wide(), Look.TEXT)
        Small("Import a file to get back the rounds from an export file.")
    }
    files.Sheets()
}

@Composable
private fun PlayButton(title: String, note: String, onClick: () -> Unit) {
    val colors = CardDefaults.cardColors(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
    Card(onClick, Modifier.wide(), shape = MaterialTheme.shapes.extraLarge, colors = colors) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(note, style = MaterialTheme.typography.bodyMedium)
            }
            Icon(painterResource(R.drawable.ic_next), null)
        }
    }
}

@Composable
private fun WatchMessages(ui: Ui, view: PhoneView) {
    if (view.updateBothApps) {
        Message("Update both apps. The phone app and the watch app have different versions. The watch keeps its marks until the update.") {}
    }
    view.device.messages.forEach { message ->
        when (message) {
            is SavedMessage.LateThrows -> {
                val round = view.data.state(message.roundId) ?: return@forEach
                val names = message.holeIds.map { round.course.hole(it).name }
                val holes = if (names.size == 1) "hole ${names[0]}" else "holes ${names.dropLast(1).joinToString()} and ${names.last()}"
                val text = if (message.throws > 0) "The watch added ${count(message.throws, "throw")} to $holes." else "The watch changed $holes."
                Message(text) {
                    val close = { ui.run { closeMessage(message) } }
                    Tap("See the round", { close(); ui.open(Screen.Summary(message.roundId)) }, Modifier.weight(1f), Look.PRIMARY)
                    Tap("OK", close, Modifier.weight(1f))
                }
            }
            is SavedMessage.BothMarked -> BothMarkedMessage(ui, message)
        }
    }
    if (view.showHeldQuestion) {
        val throws = count(view.heldThrows, "throw")
        Message("The watch has $throws for a round that is not in the app.") {
            Tap("Delete", { ui.run { deleteHeld() } }, Modifier.weight(1f), Look.PENALTY)
            Tap("Later", { ui.run { heldLater() } }, Modifier.weight(1f))
        }
    }
}

@Composable
fun BothMarkedMessage(ui: Ui, message: SavedMessage.BothMarked) {
    val site = message.site.label
    Message("Both devices marked the $site of hole ${message.holeName}. The app uses the position of the phone.") {
        Tap("OK", { ui.run { closeMessage(message) } }, Modifier.weight(1f))
    }
}

@Composable
private fun CourseCard(ui: Ui, view: PhoneView, course: Course) {
    val round = view.data.finished.firstOrNull { it.courseId == course.id }?.let { round ->
        val total = view.data.state(round).total()
        "Last round ${date(round.startedAtMs)}: ${total.score} (${total.overPar()})"
    } ?: "No rounds yet"
    ItemCard(course.name, "${count(course.visibleHoles.size, "hole")} · $round", {
        if (view.live == null) ui.open(Screen.StartRound(course.id)) else ui.toast = "Finish the round before you start a new one."
    })
}

/** A choice between tee names. Many names do not have space in one row. */
@Composable
fun TeeChoice(names: List<String>, selected: String, onSelect: (String) -> Unit) {
    if (names.size <= 3) Choice(names, selected, { "Tee $it" }, Modifier.wide(), onSelect)
    else Chips { names.forEach { name -> Chip("Tee $name", name == selected) { onSelect(name) } } }
}

/** The tee name of a round, or all of them if the player changed the tee on a hole. */
fun PhoneView.teeNames(round: Round): String {
    val course = data.course(round.courseId)
    return round.holes.map { course.hole(it.holeId).tee(it.play.setup.teeId).name }
        .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.joinToString(" and ") { it.key }
}

@Composable
fun RoundCard(ui: Ui, view: PhoneView, round: Round) {
    val state = view.data.state(round)
    val total = state.total()
    val part = if (total.endedHoles < total.holes) " · ${total.endedHoles} of ${total.holes} holes" else ""
    ItemCard(
        state.course.name, "${date(round.startedAtMs)} · Tee ${view.teeNames(round)}$part",
        { ui.open(Screen.Summary(round.id)) },
        trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (round.holes.any { it.hasConflict }) SignText("check")
                Text("${total.score}", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
                Text("(${total.overPar()})", style = MaterialTheme.typography.bodyMedium)
            }
        },
    )
}

@Composable
fun AllRoundsScreen(ui: Ui, view: PhoneView) = Page("Rounds", ui::back) {
    if (view.data.finished.isEmpty()) Text("There are no finished rounds.")
    view.data.finished.forEach { RoundCard(ui, view, it) }
}

@Composable
fun NewCourseScreen(ui: Ui) {
    var name by rememberSaveable { mutableStateOf("") }
    var holes by rememberSaveable { mutableIntStateOf(18) }
    var tees by rememberSaveable { mutableIntStateOf(1) }
    Page("New course", ui::back) {
        OutlinedTextField(
            name, { name = it }, Modifier.wide(), singleLine = true,
            label = { Text("Name") },
            placeholder = { Text("For example, West Fork") },
        )
        Label("Number of holes")
        Line {
            IconTap(R.drawable.ic_remove, "Fewer holes", { holes-- }, enabled = holes > 1)
            Text("$holes", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            IconTap(R.drawable.ic_add, "More holes", { holes++ }, enabled = holes < 99)
        }
        Line {
            Tap("9 holes", { holes = 9 }, Modifier.weight(1f))
            Tap("18 holes", { holes = 18 }, Modifier.weight(1f))
        }
        Label("Tees on each hole")
        val teeTexts = listOf("One", "Two: A, B", "Three: A, B, C")
        Choice(listOf(1, 2, 3), tees, { teeTexts[it - 1] }, Modifier.wide()) { tees = it }
        Tap(
            "Add the course",
            { ui.ask({ addCourse(name, holes, tees) }) { ui.only(Screen.StartRound(it)) } },
            Modifier.wide(), Look.PRIMARY, enabled = name.isNotBlank(), height = 60.dp,
        )
        Small(
            "The holes get the names 1 to $holes, and each tee has par 3. You can change this later. " +
                "You mark the tees and the baskets when you play.",
        )
    }
}

@Composable
fun StartRoundScreen(ui: Ui, view: PhoneView, courseId: String) {
    val course = view.data.course(courseId)
    val holes = course.visibleHoles
    val teeNames = holes.flatMap { hole -> hole.tees.map { it.name } }.distinct()
    val lastTee = view.data.rounds.lastOrNull { it.courseId == courseId }?.let { view.teeNames(it).substringBefore(" and ") }
    var tee by rememberSaveable { mutableStateOf(lastTee?.takeIf { it in teeNames } ?: teeNames.first()) }
    var first by rememberSaveable { mutableIntStateOf(0) }
    if (first >= holes.size) first = 0
    val editable = view.live == null
    Page(course.name, ui::back, action = {
        if (editable) Tap("Edit", { ui.open(Screen.EditCourse(courseId)) }, look = Look.TEXT)
    }) {
        val mapped = holes.count { hole -> hole.basket.current != null && hole.tees.any { it.site.current != null } }
        val positions = when (mapped) {
            holes.size -> "all have positions"
            0 -> "no positions yet. You mark the tees and the baskets when you play."
            else -> "$mapped have positions"
        }
        Small("${count(holes.size, "hole")} · $positions")
        if (teeNames.size > 1) {
            Label("Tee for the round")
            TeeChoice(teeNames, tee) { tee = it }
            Small("You can change the tee on each hole.")
        }
        Label("First hole")
        Line {
            IconTap(R.drawable.ic_previous, "Earlier first hole", { first = (first + holes.size - 1) % holes.size })
            Text("Hole ${holes[first].name}", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            IconTap(R.drawable.ic_next, "Later first hole", { first = (first + 1) % holes.size })
        }
        if (first > 0) Small("The round ends after hole ${holes[first - 1].name}.")
        Tap(
            "Start the round",
            { ui.ask({ startRound(courseId, tee, holes[first].id) }) { ui.only(Screen.Live) } },
            Modifier.wide().padding(top = 14.dp), Look.PRIMARY, enabled = editable, height = 84.dp,
        )
        if (!view.watchConnected) SignText("no watch")
        Text("Then tap “Start GPS” on the watch.")
    }
}

@Composable
fun EditCourseScreen(ui: Ui, view: PhoneView, courseId: String) {
    val course = view.data.course(courseId)
    var rename by remember { mutableStateOf(false) }
    Page(course.name, ui::back, action = { Tap("Rename", { rename = true }, look = Look.TEXT) }) {
        course.holes.forEach { hole ->
            if (hole.hidden) {
                Line {
                    Text(
                        "Hole ${hole.name} (hidden)", Modifier.weight(1f).padding(start = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Tap("Show again", { ui.run { showHole(courseId, hole.id) } }, look = Look.TEXT)
                }
            } else {
                val absent = listOfNotNull("no basket position".takeIf { hole.basket.current == null }) +
                    hole.tees.filter { it.site.current == null }.map { "no position for tee ${it.name}" }
                val pars = hole.tees.joinToString(" · ") { "${it.name}: par ${it.par}" }
                val positions = if (absent.isEmpty()) "all positions marked" else absent.joinToString()
                ItemCard("Hole ${hole.name}", "$pars\n$positions", { ui.open(Screen.EditHole(courseId, hole.id)) })
            }
        }
    }
    if (rename) NameSheet("Name of the course", course.name, { rename = false }) { ui.run { renameCourse(courseId, it) } }
}

private sealed interface HoleEdit {
    data object RenameHole : HoleEdit
    data class RenameTee(val teeId: String, val name: String) : HoleEdit
    data object AddTee : HoleEdit
    data class AddHole(val after: Boolean) : HoleEdit
}

@Composable
fun EditHoleScreen(ui: Ui, view: PhoneView, courseId: String, holeId: String) {
    val course = view.data.course(courseId)
    val hole = course.holes.firstOrNull { it.id == holeId } ?: return
    var edit by remember { mutableStateOf<HoleEdit?>(null) }
    Page("Hole ${hole.name}", ui::back, action = { Tap("Rename", { edit = HoleEdit.RenameHole }, look = Look.TEXT) }) {
        Small("Changes apply to new rounds. Old rounds keep their par.")
        hole.tees.forEach { tee ->
            Panel(null) {
                Line {
                    Text("Tee ${tee.name}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Tap("Rename", { edit = HoleEdit.RenameTee(tee.id, tee.name) }, look = Look.TEXT)
                }
                Line {
                    Small(if (tee.site.current == null) "No position" else "Position marked", Modifier.weight(1f))
                    Text("Par")
                    fun par(change: Int) = ui.run { changePar(courseId, holeId, tee.id, tee.par + change) }
                    Stepper("${tee.par}", { par(-1) }, { par(1) }, "par of tee ${tee.name}", minusEnabled = tee.par > 1)
                }
            }
        }
        Tap("Add a tee", { edit = HoleEdit.AddTee }, Modifier.wide(), Look.TEXT, icon = R.drawable.ic_add)
        val basket = if (hole.basket.current == null) "no position" else "position marked"
        Small("Basket: $basket. You mark a tee or a basket only during a round, at its place.")
        Line {
            Tap("Add a hole before", { edit = HoleEdit.AddHole(after = false) }, Modifier.weight(1f))
            Tap("Add a hole after", { edit = HoleEdit.AddHole(after = true) }, Modifier.weight(1f))
        }
        Tap(
            "Remove this hole", { ui.run { removeHole(courseId, holeId) }; ui.back() },
            Modifier.wide(), Look.PENALTY, enabled = course.visibleHoles.size > 1,
        )
        Small("If old rounds have this hole, they keep it, and you can show it again.")
    }
    val close = { edit = null }
    when (val open = edit) {
        null -> Unit
        HoleEdit.RenameHole -> NameSheet("Name of the hole", hole.name, close) { ui.run { renameHole(courseId, holeId, it) } }
        is HoleEdit.RenameTee -> NameSheet("Name of the tee", open.name, close) { ui.run { renameTee(courseId, holeId, open.teeId, it) } }
        HoleEdit.AddTee -> NewTeeSheet(hole, close) { ui.run { addTee(courseId, holeId, it) } }
        is HoleEdit.AddHole -> {
            val place = if (open.after) "after" else "before"
            NameSheet("New hole $place hole ${hole.name}", "", close, button = "Add the hole") {
                ui.run { addHole(courseId, holeId, open.after, it) }
                ui.back()
            }
        }
    }
}

@Composable
fun NewTeeSheet(hole: com.andydyer.medisc.shared.Hole, onClose: () -> Unit, button: String = "Add the tee", onAdd: (String) -> Unit) {
    val first = hole.tees.first()
    NameSheet(
        "New tee on hole ${hole.name}", "", onClose,
        note = "The par starts as ${first.par}, the par of tee ${first.name}.", button = button, onSave = onAdd,
    )
}
