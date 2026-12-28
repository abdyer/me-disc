package com.andydyer.medisc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.andydyer.medisc.PhoneController
import com.andydyer.medisc.shared.MeDiscJson
import com.andydyer.medisc.shared.PhoneApp
import com.andydyer.medisc.shared.PhoneView
import com.andydyer.medisc.shared.Resume
import com.andydyer.medisc.shared.total
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
sealed interface Screen {
    @Serializable data object Home : Screen
    @Serializable data object NewCourse : Screen
    @Serializable data class StartRound(val courseId: String) : Screen
    @Serializable data class EditCourse(val courseId: String) : Screen
    @Serializable data class EditHole(val courseId: String, val holeId: String) : Screen
    @Serializable data object Live : Screen
    @Serializable data class Summary(val roundId: String) : Screen
    @Serializable data class PastHole(val roundId: String, val holeId: String) : Screen
    @Serializable data class MoveLie(val roundId: String, val holeId: String, val throwId: String) : Screen
    @Serializable data object AllRounds : Screen
    @Serializable data object Statistics : Screen
    @Serializable data object Settings : Screen
}

/** The open screens, and the functions that each screen needs. */
class Ui(private val controller: PhoneController, private val scope: CoroutineScope, first: List<Screen>) {
    var screens by mutableStateOf(first)
        private set
    var toast by mutableStateOf<String?>(null)
    val gps get() = controller.gps

    fun open(screen: Screen) {
        if (screens.last() != screen) screens = screens + screen
    }

    fun back() {
        if (screens.size > 1) screens = screens.dropLast(1)
    }

    /** Shows a screen directly above the first screen. */
    fun only(screen: Screen) {
        screens = if (screen == Screen.Home) listOf(Screen.Home) else listOf(Screen.Home, screen)
    }

    fun run(tap: PhoneApp.() -> Unit) = controller.run(tap)

    fun <T> ask(tap: PhoneApp.() -> T, then: (T) -> Unit) {
        scope.launch { then(controller.ask(tap)) }
    }

    /** For a tap that needs a good position. */
    fun mark(tap: PhoneApp.() -> Boolean) = ask(tap) { if (!it) toast = "No good position. Try again." }
}

@Composable
fun Root(controller: PhoneController) {
    val scope = rememberCoroutineScope()
    val saver = remember {
        Saver<Ui, String>(
            save = { MeDiscJson.encodeToString(it.screens) },
            restore = { Ui(controller, scope, MeDiscJson.decodeFromString(it)) },
        )
    }
    val ui = rememberSaveable(saver = saver) { Ui(controller, scope, listOf(Screen.Home)) }
    val view = controller.view.collectAsStateWithLifecycle().value ?: return
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { ui.run { onOpened() } } }
    LaunchedEffect(view.live != null) {
        if (view.live == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                controller.run { tick() }
                delay(1000)
            }
        }
    }
    LaunchedEffect(view.resume) {
        when (view.resume) {
            Resume.CONTINUES, Resume.CONTINUES_WITH_LOST_POSITION -> {
                val lost = view.resume == Resume.CONTINUES_WITH_LOST_POSITION
                ui.only(Screen.Live)
                ui.toast = "The round continues. All your taps are saved." +
                    if (lost) " The last mark has no position. It is now an unplaced throw." else ""
                ui.run { continueRound() }
            }
            Resume.ASK_ABOUT_OLD_ROUND -> ui.only(Screen.Home)
            Resume.NONE -> Unit
        }
    }
    LaunchedEffect(ui.toast) {
        if (ui.toast != null) {
            delay(5000)
            ui.toast = null
        }
    }

    BackHandler(enabled = ui.screens.size > 1) { ui.back() }
    Box(Modifier.fillMaxSize()) {
        when (val screen = ui.screens.last()) {
            Screen.Home -> HomeScreen(ui, view)
            Screen.NewCourse -> NewCourseScreen(ui)
            is Screen.StartRound -> StartRoundScreen(ui, view, screen.courseId)
            is Screen.EditCourse -> EditCourseScreen(ui, view, screen.courseId)
            is Screen.EditHole -> EditHoleScreen(ui, view, screen.courseId, screen.holeId)
            Screen.Live -> LiveScreen(ui, view)
            is Screen.Summary -> SummaryScreen(ui, view, screen.roundId)
            is Screen.PastHole -> PastHoleScreen(ui, view, screen.roundId, screen.holeId)
            is Screen.MoveLie -> MoveLieScreen(ui, view, screen)
            Screen.AllRounds -> AllRoundsScreen(ui, view)
            Screen.Statistics -> StatisticsScreen(ui, view)
            Screen.Settings -> SettingsScreen(ui, view)
        }
        if (view.resume == Resume.ASK_ABOUT_OLD_ROUND) OldRoundSheet(ui, view)
        ui.toast?.let {
            Text(
                it,
                Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 76.dp, start = 16.dp, end = 16.dp)
                    .background(Color(0xFF22271F), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                color = Color.White,
            )
        }
    }
}

@Composable
private fun OldRoundSheet(ui: Ui, view: PhoneView) {
    val live = view.live ?: return
    var finish by remember { mutableStateOf(false) }
    val play = { ui.run { continueRound() }; ui.only(Screen.Live) }
    if (finish) {
        FinishSheet(ui, view, onClose = play)
        return
    }
    Sheet(onClose = play) {
        SheetTitle("The round of ${date(live.round.startedAtMs)} is not finished")
        val total = live.total()
        Text("${live.course.name} · Hole ${view.hole?.name} · Total ${total.overPar()} for ${count(total.endedHoles, "ended hole")}")
        Tap("Finish the round", { finish = true }, Modifier.wide(), Look.PRIMARY, height = 60.dp)
        Tap("Continue to play", play, Modifier.wide(), height = 56.dp)
    }
}

/** The GPS operates only while the live round is visible. */
@Composable
fun GpsWhileVisible(ui: Ui, permission: Boolean) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(permission) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            ui.gps.start()
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                ui.gps.stop()
                ui.run { onGpsStopped() }
            }
        }
    }
    DisposableEffect(Unit) { onDispose { ui.gps.stop() } }
}
