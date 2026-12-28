package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The end and the return of a round, the export reminder and the import. */
class SavedDataTest {
    private fun World.playRound(course: String? = null): String {
        val id = course ?: start()
        if (course != null) startAgain(course)
        onPhone { inBasket() }
        onPhone { finishRound() }
        return id
    }

    @Test
    fun `the round continues after the phone stopped the app`() = World().run {
        start(holes = 3)
        onPhone { nextHole() }
        restartPhone()
        assertEquals(Resume.CONTINUES, phone.view().resume)
        assertEquals("2", phoneHole.name)
        onPhone { mark() }
        restartPhone()
        assertEquals(Resume.CONTINUES_WITH_LOST_POSITION, phone.view().resume)
        assertTrue(phoneHole.throws[0].unplaced)
        phone.continueRound()
        assertEquals(Resume.NONE, phone.view().resume)
    }

    @Test
    fun `a round of an earlier day asks the player`() = World().run {
        start()
        clock.time += TestClock.DAY_MS
        restartPhone()
        assertEquals(Resume.ASK_ABOUT_OLD_ROUND, phone.view().resume)
        assertFalse(phone.view().live!!.round.finished)
        phone.finishRound()
        assertEquals(Resume.NONE, phone.view().resume)
    }

    @Test
    fun `the export reminder`() = World().run {
        val course = playRound()
        repeat(3) { playRound(course) }
        assertFalse(phone.view().showExportReminder)
        playRound(course)
        assertTrue(phone.view().showExportReminder)
        phone.closeExportReminder()
        assertFalse(phone.view().showExportReminder)
        startAgain(course)
        onPhone { inBasket() }
        assertFalse(phone.view().showExportReminder)
        onPhone { finishRound() }
        assertTrue(phone.view().showExportReminder)
        phone.onExported()
        assertFalse(phone.view().showExportReminder)
        assertEquals(0, phone.view().roundsSinceExport)
    }

    @Test
    fun `import replaces all data, and the safety copy is an exchange`() = World().run {
        val course = playRound()
        val file = phone.exportText()
        val inFile = phone.view().data
        playRound(course)
        val now = phone.view().data

        val check = phone.checkImport(file) as ImportCheck.Ready
        assertEquals(1, check.roundsInFile)
        assertEquals(2, check.roundsOnPhone)
        assertEquals(listOf(now.finished.first().id), check.missingRounds.map { it.id })
        phone.import(check.file)
        assertEquals(inFile, phone.view().data)
        assertTrue(phone.view().hasSafetyCopy)
        phone.goBackToOldData()
        assertEquals(now, phone.view().data)
        phone.goBackToOldData()
        assertEquals(inFile, phone.view().data)
    }

    @Test
    fun `an import refuses a newer file, a different file and a live round`() = World().run {
        playRound()
        val before = phone.view().data
        val newer = phone.exportText().replace("\"formatVersion\":${Export.VERSION}", "\"formatVersion\":${Export.VERSION + 1}")
        assertEquals(ImportCheck.UpdateTheAppFirst, phone.checkImport(newer))
        assertEquals(ImportCheck.NotAnExport, phone.checkImport("{}"))
        assertEquals(ImportCheck.NotAnExport, phone.checkImport("not a file"))
        assertEquals(before, phone.view().data)
        val file = phone.exportText()
        startAgain(before.courses[0].id)
        assertEquals(ImportCheck.NotDuringARound, phone.checkImport(file))
    }

    @Test
    fun `an export during a round continues after a restore`() = World().run {
        start(holes = 3)
        onPhone { inBasket(); nextHole() }
        onPhone { mark() }
        val file = phone.exportText()
        val other = World()
        other.phone.import((other.phone.checkImport(file) as ImportCheck.Ready).file)
        assertEquals("2", other.phoneHole.name)
        assertEquals(1, other.phoneHole.score)
    }
}
