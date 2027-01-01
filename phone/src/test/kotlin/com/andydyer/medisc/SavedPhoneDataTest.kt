package com.andydyer.medisc

import android.content.Context
import android.content.ContextWrapper
import com.andydyer.medisc.data.MeDiscDatabase
import com.andydyer.medisc.data.RoomPhoneStore
import com.andydyer.medisc.shared.AddCoursesResult
import com.andydyer.medisc.shared.Clock
import com.andydyer.medisc.shared.Device
import com.andydyer.medisc.shared.Export
import com.andydyer.medisc.shared.GpsFix
import com.andydyer.medisc.shared.ImportCheck
import com.andydyer.medisc.shared.PenaltyReason
import com.andydyer.medisc.shared.PhoneApp
import com.andydyer.medisc.shared.PhoneLink
import com.andydyer.medisc.shared.PhoneSync
import com.andydyer.medisc.shared.ReadResult
import com.andydyer.medisc.shared.RoundState
import com.andydyer.medisc.shared.SiteKind
import com.andydyer.medisc.shared.holeView
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Test place 2 of the spec: the saved data of the phone, on the Mac. */
class SavedPhoneDataTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val clock = object : Clock {
        var time = 1_800_000_000_000
        override fun nowMs() = time
        override fun dayOf(timeMs: Long) = timeMs / 86_400_000
    }
    private val noWatch = object : PhoneLink {
        override fun publish(sync: PhoneSync) = Unit
    }
    private val open = mutableListOf<MeDiscDatabase>()
    private var ids = 0

    @After
    fun close() = open.forEach { it.close() }

    private fun openApp(name: String = "test.db"): PhoneApp {
        val context = object : ContextWrapper(null) {
            override fun getApplicationContext(): Context = this
            override fun getDatabasePath(name: String) = File(folder.root, name)
        }
        val database = MeDiscDatabase.open(context, name)
        open += database
        val store = RoomPhoneStore(database.dao(), File(folder.root, "$name-safety"))
        return PhoneApp(1, store, noWatch, clock, { "${name.first()}${++ids}" }, {})
    }

    private fun restart(name: String = "test.db"): PhoneApp {
        open.removeAt(open.lastIndex).close()
        return openApp(name)
    }

    private fun PhoneApp.at(lat: Double) = onFix(GpsFix(lat, -97.0, 3.0, clock.time))

    private fun PhoneApp.playRound(courseId: String, finish: Boolean = true) {
        startRound(courseId, "A", "B", view().data.course(courseId).holes[0].id)
        at(38.0)
        markFirst(SiteKind.TEE)
        clock.time += 6000
        at(38.0008)
        mark()
        answerFairway(view().hole!!.throws[0].id, true)
        clock.time += 6000
        penalty(PenaltyReason.OB, here = true)
        inBasket()
        undo()
        inBasket()
        at(38.001)
        markFirst(SiteKind.BASKET)
        nextHole()
        plus()
        if (finish) finishRound()
        clock.time += 60_000
    }

    /** A course file with one course of one hole. */
    private fun courseFile(id: String, name: String) = """
        {"format": "me-disc-courses", "formatVersion": 1, "courses": [{"id": "$id", "name": "$name", "holes": [
          {"id": "$id-1", "name": "1", "tees": [{"id": "$id-1-tee", "name": "Main", "pars": {"$id-1-basket": 4}}],
           "baskets": [{"id": "$id-1-basket", "name": "Main"}]}]}]}
    """

    @Test
    fun `a new start of the app has the same data`() {
        var app = openApp()
        val course = app.addCourse("West Fork", 3, 2, 2)
        app.addCourse("Riverside", 9, 1, 1)
        app.playRound(course)
        app.playRound(course, finish = false)
        app.renameCourse(course, "Not during a round")
        val before = app.view()
        app = restart()
        assertEquals(before.data, app.view().data)
        assertEquals(before.device, app.view().device)
        assertEquals(listOf("West Fork", "Riverside"), app.view().data.courses.map { it.name })

        app.undo()
        app.finishRound()
        app.deleteRound(before.data.rounds.first().id)
        val after = app.view().data
        assertEquals(after, restart().view().data)
        assertEquals(1, after.rounds.size)
    }

    @Test
    fun `the courses of a course file stay after a new start, beside the rounds`() {
        var app = openApp()
        val course = app.addCourse("West Fork", 3, 2, 2)
        app.playRound(course)
        assertEquals(AddCoursesResult.Added(listOf("North Park")), app.addCourses(courseFile("north", "North Park")))
        val data = app.view().data
        app = restart()
        assertEquals(data, app.view().data)
        assertEquals(listOf("West Fork", "North Park"), app.view().data.courses.map { it.name })
        assertEquals(1, app.view().data.rounds.size)
        assertTrue(app.checkImport(app.exportText()) is ImportCheck.Ready)
    }

    @Test
    fun `a deleted course stays away after a new start, and can come back from its course file`() {
        var app = openApp()
        app.addCourses(courseFile("north", "North Park"))
        app.addCourses(courseFile("south", "South Park"))
        app.deleteCourse("north")
        app = restart()
        assertEquals(listOf("South Park"), app.view().data.courses.map { it.name })

        app.addCourses(courseFile("north", "North Park"))
        app.deleteCourse("south")
        assertEquals(AddCoursesResult.Added(listOf("South Park")), app.addCourses(courseFile("south", "South Park")))
        assertEquals(listOf("North Park", "South Park"), app.view().data.courses.map { it.name })
        assertEquals(listOf("North Park", "South Park"), restart().view().data.courses.map { it.name })
    }

    @Test
    fun `an export file has all data for an empty app`() {
        val app = openApp()
        val course = app.addCourse("West Fork", 3, 2, 2)
        repeat(2) { app.playRound(course) }
        val text = app.exportText()

        var other = openApp("other.db")
        val check = other.checkImport(text) as ImportCheck.Ready
        assertTrue(check.phoneIsEmpty)
        other.import(check.file)
        assertEquals(app.view().data, other.view().data)
        assertFalse(other.view().hasSafetyCopy)
        other = restart("other.db")
        assertEquals(app.view().data, other.view().data)
        assertEquals(text, other.exportText())
    }

    @Test
    fun `the safety copy is an exchange, also after a new start`() {
        var app = openApp()
        val course = app.addCourse("West Fork", 3, 2, 2)
        app.playRound(course)
        val first = app.view().data
        val file = app.checkImport(app.exportText()) as ImportCheck.Ready
        app.playRound(course)
        val second = app.view().data

        app.import(file.file)
        app = restart()
        assertEquals(first, app.view().data)
        assertTrue(app.view().hasSafetyCopy)
        assertTrue(app.goBackToOldData())
        app = restart()
        assertEquals(second, app.view().data)
        app.goBackToOldData()
        assertEquals(first, app.view().data)
        assertEquals(1, File(folder.root, "test.db-safety").listFiles()!!.size)
    }

    @Test
    fun `a newer file changes nothing`() {
        val app = openApp()
        app.playRound(app.addCourse("West Fork", 3, 2, 2))
        val before = app.view().data
        val newer = app.exportText().replace("\"formatVersion\":${Export.VERSION}", "\"formatVersion\":99")
        assertEquals(ImportCheck.UpdateTheAppFirst, app.checkImport(newer))
        assertEquals(before, restart().view().data)
    }

    /** Keep a file and a database of each released version in the test resources. */
    @Test
    fun `the app reads the files of all versions`() {
        for (version in 1..Export.VERSION) {
            val text = javaClass.getResource("/export-v$version.json")!!.readText()
            val data = (Export.read(text) as ReadResult.Ok).file.data
            assertRound(data.state(data.rounds[0].id)!!)

            javaClass.getResourceAsStream("/database-v$version.db")!!.use { input ->
                File(folder.root, "$version.db").outputStream().use(input::copyTo)
            }
            val app = openApp("$version.db")
            assertEquals(data, app.view().data)
            // The data stays correct after a change and a new start.
            app.renameCourse(data.courses[0].id, "New name")
            val changed = app.view().data
            assertEquals(changed, restart("$version.db").view().data)
        }
    }

    private fun assertRound(state: RoundState) {
        assertEquals("West Fork", state.course.name)
        val hole = state.holeView(state.round.holes[0].holeId, clock.time, Device.PHONE, live = false)
        assertEquals(4, hole.score)
        assertEquals(3, hole.par)
        assertEquals(89.0, hole.throws[0].distanceM!!, 0.5)
        assertEquals(22.2, hole.throws[0].lieToBasketM!!, 0.5)
        assertTrue(hole.ended)
        assertEquals(PenaltyReason.OB, hole.throws[1].penalty)
        assertEquals(true, hole.throws[0].fairwayHit)
    }

    /** To make the files of a new version: MEDISC_WRITE_FIXTURES=1 ./gradlew :phone:testDebugUnitTest */
    @Test
    fun `write the files of this version`() {
        if (System.getenv("MEDISC_WRITE_FIXTURES") == null) return
        val app = openApp("fixture.db")
        app.playRound(app.addCourse("West Fork", 3, 2, 2))
        File("src/test/resources/export-v${Export.VERSION}.json").writeText(app.exportText())
        open.removeAt(open.lastIndex).close()
        File(folder.root, "fixture.db").copyTo(File("src/test/resources/database-v${Export.VERSION}.db"), overwrite = true)
    }
}
