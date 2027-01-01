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
        assertEquals(1, phone.view().data.courses[0].holes[0].baskets[0].site.positions.size)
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
        assertEquals(3, phone.view().data.course(course).holes[0].let { it.tees[1].par(it.baskets[0].id) })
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
        assertEquals(4, hole.tees[0].par(hole.baskets[0].id))
        phone.changePar(course, hole.id, hole.tees[0].id, hole.baskets[0].id, 3)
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
        assertNull(phone.view().holeStats(hole.holeId, hole.facts.hole.tees[0].id, hole.facts.basket.id))
        assertNotNull(phone.view().holeStats(hole.holeId, hole.facts.hole.tees[1].id, hole.facts.basket.id))
    }

    @Test
    fun `new courses get one, two or three tees and baskets`() = World().run {
        val names = listOf(listOf("Main"), listOf("A", "B"), listOf("A", "B", "C"))
        for (tees in 1..3) for (baskets in 1..3) {
            val id = phone.addCourse("Course", 2, baskets, tees)
            for (hole in phone.view().data.course(id).holes) {
                assertEquals(names[tees - 1], hole.tees.map { it.name })
                assertEquals(names[baskets - 1], hole.baskets.map { it.name })
                for (tee in hole.tees) assertEquals(List(baskets) { 3 }, hole.baskets.map { tee.par(it.id) })
            }
        }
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
        phone.changePar(course, holes[0].id, holes[0].tees[0].id, holes[0].baskets[0].id, 4)
        phone.addTee(course, holes[0].id, "Blue")
        fun names() = phone.view().data.course(course).visibleHoles.map { it.name }
        assertEquals(listOf("15", "15b", "16"), names().takeLast(3))
        assertEquals(4, phone.view().data.course(course).holes[0].let { it.tees[1].par(it.baskets[0].id) })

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
    fun `the player can delete a course with no rounds, also the only course`() = World().run {
        val first = phone.addCourse("West Fork", 3, 2, 1)
        val second = phone.addCourse("Riverside", 9, 1, 1)
        phone.deleteCourse(first)
        assertEquals(listOf("Riverside"), phone.view().data.courses.map { it.name })
        phone.deleteCourse(second)
        assertTrue(phone.view().data.isEmpty)
        restartPhone()
        assertTrue(phone.view().data.isEmpty)
    }

    @Test
    fun `a course with a round stays, and the player can delete it after its last round`() = World().run {
        val course = firstRound()
        phone.deleteCourse(course)
        assertEquals(listOf("West Fork"), phone.view().data.courses.map { it.name })
        phone.deleteRound(phone.view().data.finished.single().id)
        phone.deleteCourse(course)
        assertTrue(phone.view().data.isEmpty)
    }

    @Test
    fun `the player cannot delete a course during a round`() = World().run {
        val other = phone.addCourse("Riverside", 9, 1, 1)
        start()
        phone.deleteCourse(other)
        assertEquals(listOf("Riverside", "West Fork"), phone.view().data.courses.map { it.name })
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

    // Two baskets on each hole, which is the usual course.

    /** Maps the tee at 300 ft, basket A at 0 ft and basket B at 100 ft, during a hole to basket A. */
    private fun World.mapTwoBaskets() {
        mapHole(300.0)
        phoneAt(100.0)
        assertTrue(phone.markFirst(SiteKind.BASKET, phoneHole.facts.hole.baskets[1].id))
        deliver()
    }

    private val HoleView.basketB get() = facts.hole.baskets[1]
    private fun HoleView.feet() = throws.map { thrown -> thrown.distanceM?.let(::metersToFeet) }

    @Test
    fun `a mark of the other basket changes only that basket`() = World().run {
        start(baskets = 2, basket = "A")
        mapHole(300.0)
        onPhone { inBasket() }
        val before = phoneHole
        phoneAt(100.0)
        assertTrue(phone.markFirst(SiteKind.BASKET, before.basketB.id))
        deliver()
        assertEquals("A", phoneHole.basketName)
        assertEquals(before.facts.basketPosition, phoneHole.facts.basketPosition)
        assertEquals(before.facts.play, phoneHole.facts.play)
        assertEquals(phoneHole.basketB, watchHole.basketB)
        assertNotNull(phoneHole.basketB.site.current)
        assertFalse(phone.markFirst(SiteKind.BASKET, before.basketB.id))

        phoneAt(150.0)
        assertEquals(50, metersToFeet(phone.distanceFromMark(SiteKind.BASKET, before.basketB.id)!!))
        assertTrue(phone.markAgain(SiteKind.BASKET, MarkedAgain.IT_MOVED, before.basketB.id))
        assertEquals(2, phoneHole.basketB.site.positions.size)
        assertEquals(listOf<Int?>(300), phoneHole.feet())
        onPhone { undo(); undo() }
        assertNull(phoneHole.basketB.site.current)
        assertEquals(before.facts.play, phoneHole.facts.play)
    }

    @Test
    fun `a change of the basket changes the par, the distances and the circles`() = World().run {
        val course = start(baskets = 2, basket = "A")
        mapTwoBaskets()
        val hole = phoneHole
        phone.setBasket(hole.roundId, hole.holeId, hole.basketB.id)
        onPhone { setPar(4) }
        phone.setBasket(hole.roundId, hole.holeId, hole.facts.hole.baskets[0].id)
        assertEquals(3, phoneHole.par)
        wait(6); phoneAt(110.0)
        phone.mark()
        deliver()
        assertNull(phoneHole.throws[0].zone)

        onPhone { setBasket(hole.roundId, hole.holeId, hole.basketB.id) }
        for (shown in listOf(phoneHole, watchHole)) {
            assertEquals("B", shown.basketName)
            assertEquals(4, shown.par)
            assertEquals(Zone.CIRCLE_1, shown.throws[0].zone)
        }
        onPhone { inBasket() }
        assertEquals(listOf<Int?>(190, 10), phoneHole.feet())
        onPhone { undo(); undo() }
        assertEquals("A", phoneHole.basketName)
        assertEquals(3, phoneHole.par)
        assertNull(phoneHole.throws[0].zone)
        onPhone { inBasket() }
        assertEquals(listOf<Int?>(190, 110), phoneHole.feet())
        assertEquals(listOf(3, 4), phone.view().data.course(course).holes[0].let { h -> h.baskets.map { h.par(h.tees[0].id, it.id) } })
    }

    @Test
    fun `the prompts are for the basket of the round`() = World().run {
        val course = start(baskets = 2, basket = "A")
        mapHole(300.0)
        onPhone { inBasket() }
        assertNull(phoneHole.prompt)
        onPhone { finishRound() }
        startAgain(course, basket = "B")
        assertEquals("B", watchHole.basketName)
        assertNull(phoneHole.prompt)
        onPhone { inBasket() }
        assertEquals(SiteKind.BASKET, watchHole.prompt)
        assertEquals("basket B", watchHole.facts.siteName(SiteKind.BASKET))
        assertEquals("the tee", watchHole.facts.siteName(SiteKind.TEE))
        assertEquals(listOf("Basket B"), watchHole.facts.choices)
        watchAt(100.0)
        assertTrue(watch.markFirst(SiteKind.BASKET))
        deliver()
        assertEquals(listOf(300, 200), aceDistances())
    }

    @Test
    fun `a new basket gets the pars of the first basket`() = World().run {
        val course = start(tees = 2, tee = "A")
        onPhone { setPar(5) }
        val hole = phoneHole
        phone.addBasket(course, hole.holeId, " Long ")
        deliver()
        val added = watchHole.basketB
        assertEquals("Long", added.name)
        assertEquals(listOf(5, 3), watchHole.facts.hole.tees.map { it.par(added.id) })
        assertEquals("Main", watchHole.basketName)
        phone.finishRound()
        phone.renameBasket(course, hole.holeId, added.id, "Far")
        phone.addHole(course, hole.holeId, after = true, name = "2")
        assertEquals(listOf("Main", "Far"), phone.view().data.course(course).holes[1].baskets.map { it.name })
    }
}
