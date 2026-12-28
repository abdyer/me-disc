package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The course model of ticket 05, and the course changes of ticket 12. */
class CourseTest {
    /** Plays round 1 from the tee at 300 ft to the basket at 0 ft. Returns the course. */
    private fun World.firstRound(): String {
        val course = start()
        mapHole(300.0)
        onPhone { inBasket() }
        onPhone { finishRound() }
        return course
    }

    private fun World.aceDistances() = phone.view().data.let { data ->
        data.rounds.map { round -> data.state(round).facts(round.holes[0].holeId).throws.firstOrNull()?.distanceM?.let(::metersToFeet) }
    }

    @Test
    fun `it moved keeps the old round, and undo reverses it`() = World().run {
        val course = firstRound()
        startAgain(course)
        phoneAt(100.0)
        assertEquals(100, metersToFeet(phone.distanceFromMark(SiteKind.BASKET)!!))
        phone.markAgain(SiteKind.BASKET, MarkedAgain.IT_MOVED)
        onPhone { inBasket() }
        assertEquals(listOf(300, 200), aceDistances())
        onPhone { undo(); undo() }
        onPhone { inBasket() }
        assertEquals(listOf(300, 300), aceDistances())
        onPhone { finishRound() }
        startAgain(course)
        onPhone { inBasket() }
        assertEquals(listOf(300, 300, 300), aceDistances())
    }

    @Test
    fun `it moved applies to later rounds`() = World().run {
        val course = firstRound()
        startAgain(course)
        phoneAt(100.0)
        phone.markAgain(SiteKind.BASKET, MarkedAgain.IT_MOVED)
        onPhone { inBasket() }
        val second = phone.view().live!!.round
        onPhone { finishRound() }
        startAgain(course)
        onPhone { inBasket() }
        assertEquals(listOf(300, 200, 200), aceDistances())
        // Undo in round 2 also changes the round that used the removed position.
        val hole = second.holes[0].holeId
        phone.undo(second.id, hole)
        phone.undo(second.id, hole)
        phone.endHole(second.id, hole)
        assertEquals(listOf(300, 300, 300), aceDistances())
    }

    @Test
    fun `correct the position changes all rounds that used it`() = World().run {
        val course = firstRound()
        startAgain(course)
        phoneAt(50.0)
        phone.markAgain(SiteKind.BASKET, MarkedAgain.CORRECT_THE_POSITION)
        onPhone { inBasket() }
        assertEquals(listOf(250, 250), aceDistances())
        assertEquals(1, phone.view().data.courses[0].holes[0].basket.positions.size)
        onWatch { undo(); undo() }
        onWatch { inBasket() }
        assertEquals(listOf(300, 300), aceDistances())
    }

    @Test
    fun `a first mark gives distances to old rounds`() = World().run {
        val course = start()
        onPhone { inBasket() }
        assertNull(phoneHole.throws[0].distanceM)
        onPhone { finishRound() }
        startAgain(course)
        mapHole(280.0)
        onPhone { inBasket() }
        assertEquals(listOf(280, 280), aceDistances())
        onPhone { undo(); undo(); undo() }
        assertEquals(SiteKind.TEE, phoneHole.prompt)
        assertEquals(listOf<Int?>(null), aceDistances().take(1))
    }

    @Test
    fun `a skipped prompt returns in the next round`() = World().run {
        val course = start()
        assertEquals(SiteKind.TEE, phoneHole.prompt)
        onPhone { skipPrompt(SiteKind.TEE) }
        assertNull(phoneHole.prompt)
        assertNull(watchHole.prompt)
        onPhone { inBasket() }
        assertEquals(SiteKind.BASKET, phoneHole.prompt)
        onPhone { skipPrompt(SiteKind.BASKET) }
        assertNull(phoneHole.prompt)
        assertEquals(1, phoneHole.score)
        onPhone { finishRound() }
        startAgain(course)
        assertEquals(SiteKind.TEE, phoneHole.prompt)
    }

    @Test
    fun `a mark of the tee needs a good position`() = World().run {
        start()
        assertFalse(phone.markFirst(SiteKind.TEE))
        watchAt(300.0, errorM = 25.0)
        assertFalse(watch.markFirst(SiteKind.TEE))
        assertEquals(listOf(Feedback.PROBLEM), watchFeedback)
        assertEquals(SiteKind.TEE, phoneHole.prompt)
    }

    @Test
    fun `the tee of the round and of one hole`() = World().run {
        val course = start(holes = 6, tees = 2, tee = "A")
        assertEquals("A", phoneHole.teeName)
        val hole = phoneHole
        val b = hole.facts.hole.tees[1]
        onPhone { setTee(hole.roundId, hole.holeId, b.id) }
        assertEquals("B", watchHole.teeName)
        onPhone { setPar(4) }
        assertEquals(4, watchHole.par)
        onPhone { undo() }
        assertEquals(3, phoneHole.par)
        assertEquals(3, phone.view().data.course(course).holes[0].tees[1].par)
        onPhone { undo() }
        assertEquals("A", phoneHole.teeName)
        onPhone { nextHole() }
        assertEquals("A", phoneHole.teeName)
    }

    @Test
    fun `old rounds keep the par`() = World().run {
        val course = start()
        onPhone { setPar(4) }
        onPhone { inBasket() }
        onPhone { finishRound() }
        val hole = phone.view().data.course(course).holes[0]
        assertEquals(4, hole.tees[0].par)
        phone.changePar(course, hole.id, hole.tees[0].id, 3)
        startAgain(course)
        assertEquals(3, phoneHole.par)
        assertEquals(4, record("1").let { phone.view().data.finished[0].holes[0].play.setup.par })
    }

    @Test
    fun `the tee of a past hole`() = World().run {
        start(tees = 2, tee = "A")
        mapHole(300.0)
        onPhone { inBasket() }
        val hole = phoneHole
        onPhone { finishRound() }
        phone.setTee(hole.roundId, hole.holeId, hole.facts.hole.tees[1].id)
        val past = phone.view().holeOf(hole.roundId, hole.holeId)!!
        assertEquals("B", past.teeName)
        assertNull(past.throws[0].distanceM)
        assertNull(phone.view().holeStats(hole.holeId, hole.facts.hole.tees[0].id))
        assertNotNull(phone.view().holeStats(hole.holeId, hole.facts.hole.tees[1].id))
    }

    @Test
    fun `new courses get one, two or three tees`() = World().run {
        val names = (1..3).map { tees ->
            val id = phone.addCourse("Course", 2, tees)
            phone.view().data.course(id).holes.map { hole -> hole.tees.map { it.name to it.par } }.distinct().single()
        }
        assertEquals(listOf("Main" to 3), names[0])
        assertEquals(listOf("A" to 3, "B" to 3), names[1])
        assertEquals(listOf("A" to 3, "B" to 3, "C" to 3), names[2])
    }

    @Test
    fun `holes, names and tees can change between rounds`() = World().run {
        val course = start(holes = 16)
        onPhone { inBasket() }
        val holes = phone.view().data.course(course).holes
        phone.renameCourse(course, "Not during a round")
        assertEquals("West Fork", phone.view().data.course(course).name)
        onPhone { finishRound() }

        phone.renameCourse(course, "Riverside")
        phone.addHole(course, holes[14].id, after = true, name = "15b")
        phone.changePar(course, holes[0].id, holes[0].tees[0].id, 4)
        phone.addTee(course, holes[0].id, "Blue")
        fun names() = phone.view().data.course(course).visibleHoles.map { it.name }
        assertEquals(listOf("15", "15b", "16"), names().takeLast(3))
        assertEquals(4, phone.view().data.course(course).holes[0].tees[1].par)

        val added = phone.view().data.course(course).holes.first { it.name == "15b" }.id
        phone.removeHole(course, added)
        assertEquals(16, phone.view().data.course(course).holes.size)
        phone.removeHole(course, holes[0].id)
        assertEquals(16, phone.view().data.course(course).holes.size)
        assertEquals("2", names().first())
        assertEquals(1, phone.view().data.finished[0].holes[0].play.score)
        phone.showHole(course, holes[0].id)
        assertEquals("1", names().first())
    }

    @Test
    fun `a round from hole 10 ends after hole 9`() = World().run {
        start(holes = 18, first = 10)
        val names = mutableListOf(phoneHole.name)
        while (phoneHole.nextHole != null) {
            onPhone { nextHole() }
            names += phoneHole.name
        }
        assertEquals((10..18).map { "$it" } + (1..9).map { "$it" }, names)
        assertEquals("9", watchHole.name)
    }
}
