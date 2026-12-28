package com.andydyer.medisc

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.andydyer.medisc.shared.GpsFix
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Plays one hole on the screen, from an empty app to the scorecard. The test gives the positions. */
@OptIn(ExperimentalTestApi::class)
class OneHoleTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()
    private val controller get() = (screen.activity.application as MeDiscApplication).controller
    @Volatile private var lat = 42.9
    private lateinit var gps: Thread

    @Before
    fun startTestGps() {
        // The system GPS is off (refer to test-emulator.sh), thus it does not change these positions.
        gps = Thread {
            try {
                while (true) {
                    controller.run { onFix(GpsFix(lat, -85.5, 5.0, System.currentTimeMillis())) }
                    Thread.sleep(500)
                }
            } catch (_: InterruptedException) {
                // The test ended.
            }
        }.apply { start() }
    }

    @After
    fun stopTestGps() = gps.interrupt()

    private fun see(text: String) = screen.waitUntilAtLeastOneExists(hasText(text, substring = true), 15_000)

    private fun tap(text: String) {
        screen.waitUntilAtLeastOneExists(hasText(text), 15_000)
        screen.onAllNodesWithText(text).onFirst().performClick()
    }

    private fun walkTo(newLat: Double) {
        lat = newLat
        Thread.sleep(1500)
    }

    @Test
    fun playOneHole() {
        tap("Add a course")
        screen.onNode(hasSetTextAction()).performTextInput("Test course")
        tap("9 holes")
        tap("Add the course")
        tap("Start the round")

        tap("Mark the tee")
        see("no basket position")
        walkTo(42.9007)
        tap("Mark")
        tap("Fairway")
        // The app ignores a second mark during the first 5 seconds.
        Thread.sleep(4000)
        walkTo(42.9010)
        tap("Mark")
        see("Throws (2)")
        tap("In the\nbasket")
        see("Hole 1: 3 (0)")

        // The player maps the two baskets, and the round still uses basket A.
        tap("Mark basket A")
        walkTo(42.9013)
        tap("Hole 1")
        tap("Mark basket B")
        see("Par 3 · Basket A")
        tap("Hole 1")
        see("Mark basket A again")
        see("Mark basket B again")
        tap("Close")

        tap("Hole 2")
        screen.waitUntilDoesNotExist(hasText("Hole 1: 3 (0)"), 15_000)
        tap("Hole 2")
        tap("Finish the round")
        see("Finish the round?")
        tap("Finish the round")
        see("1 of 9 holes")
        see("Basket A")
        see("100% (1 of 1)")
    }
}
