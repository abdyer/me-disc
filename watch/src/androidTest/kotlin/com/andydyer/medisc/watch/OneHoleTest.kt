package com.andydyer.medisc.watch

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.andydyer.medisc.shared.AppData
import com.andydyer.medisc.shared.Change
import com.andydyer.medisc.shared.Clock
import com.andydyer.medisc.shared.DeviceData
import com.andydyer.medisc.shared.GpsFix
import com.andydyer.medisc.shared.PhoneApp
import com.andydyer.medisc.shared.PhoneLink
import com.andydyer.medisc.shared.PhoneStore
import com.andydyer.medisc.shared.PhoneSync
import org.junit.After
import org.junit.Rule
import org.junit.Test

/** Plays one hole on the watch. The test gives the round of the phone and the positions. */
@OptIn(ExperimentalTestApi::class)
class OneHoleTest {
    @get:Rule val screen = createAndroidComposeRule<MainActivity>()
    private val controller get() = (screen.activity.application as WatchApplication).controller
    @Volatile private var lat = 42.9
    private var gps: Thread? = null

    @After
    fun stopTestGps() {
        gps?.interrupt()
    }

    /** The rules of the phone make a round. No phone and no connection are necessary. */
    private fun roundFromPhone(): PhoneSync {
        lateinit var last: PhoneSync
        var ids = 0
        val store = object : PhoneStore {
            override fun load() = AppData() to DeviceData()
            override fun save(change: Change) = Unit
            override fun replaceAll(data: AppData, device: DeviceData, safetyCopy: String?) = Unit
            override fun safetyCopy(): String? = null
        }
        val link = object : PhoneLink {
            override fun publish(sync: PhoneSync) {
                last = sync
            }
        }
        val clock = object : Clock {
            override fun nowMs() = System.currentTimeMillis()
            override fun dayOf(timeMs: Long) = timeMs / 86_400_000
        }
        val phone = PhoneApp(BuildConfig.VERSION_CODE, store, link, clock, { "phone${++ids}" }, { })
        val courseId = phone.addCourse("Test course", holes = 9, basketsPerHole = 2, teesPerHole = 1)
        val course = phone.view().data.courses.single { it.id == courseId }
        val first = course.holes.first()
        phone.startRound(courseId, first.tees.first().name, first.baskets.first().name, first.id)
        return last
    }

    private fun startTestGps() {
        gps = Thread {
            try {
                while (true) {
                    val now = System.currentTimeMillis()
                    controller.update { onFix(GpsFix(lat, -85.5, 5.0, now, satellitesInUse = 9, satellitesTimeMs = now)) }
                    Thread.sleep(500)
                }
            } catch (_: InterruptedException) {
                // The test ended.
            }
        }.apply { start() }
    }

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
        see("No round")
        val sync = roundFromPhone()
        controller.update { onSync(BuildConfig.VERSION_CODE, sync) }
        // This starts the real GPS service. The system GPS is off, thus the test gives the positions.
        tap("Start GPS")
        see("Finding GPS…")
        startTestGps()

        see("Hole 1 · A · Par 3")
        tap("Mark the tee")
        walkTo(42.9007)
        tap("Mark")
        tap("Fairway")
        // The app ignores a second mark during the first 5 seconds.
        Thread.sleep(4000)
        walkTo(42.9010)
        tap("Mark")
        see("Score 2")
        tap("Score 2\nmore")
        tap("In the basket")
        // The basket has no position, thus the watch asks for it after the last throw.
        tap("Mark basket A")
        see("Par")
        tap("Hole 2 ›")
        see("Hole 2")
    }
}
