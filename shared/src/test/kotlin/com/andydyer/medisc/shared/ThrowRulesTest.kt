package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The example holes and the rules of ticket 04. Each test runs on both devices. */
class ThrowRulesTest {
    private fun eachDevice(test: World.(tap: (Player.() -> Unit) -> Unit) -> Unit) {
        World().apply {
            start(2)
            test { onPhone(it) }
        }
        World().apply {
            start(2)
            test { onWatch(it) }
        }
    }

    private fun World.expect(score: Int, ended: Boolean = true) {
        for (hole in listOf(phoneHole, watchHole)) {
            assertEquals(score, hole.score)
            assertEquals(ended, hole.ended)
        }
    }

    @Test
    fun `normal hole`() = eachDevice { tap ->
        tap { mark() }; tap { mark() }; tap { inBasket() }
        expect(3)
    }

    @Test
    fun ace() = eachDevice { tap ->
        tap { inBasket() }
        expect(1)
    }

    @Test
    fun `tee throw out of bounds`() = eachDevice { tap ->
        tap { penalty(PenaltyReason.OB, here = true) }; tap { mark() }; tap { inBasket() }
        expect(4)
        assertEquals(3, phoneHole.throws.size)
        assertEquals(Zone.OUT_OF_BOUNDS, phoneHole.throws[0].zone)
    }

    @Test
    fun `lost disc from the tee`() = eachDevice { tap ->
        tap { penalty(PenaltyReason.LOST, here = false) }; tap { mark() }; tap { inBasket() }
        expect(4)
        assertTrue(phoneHole.throws[1].fromTee)
        assertFalse(phoneHole.throws[0].unplaced)
    }

    @Test
    fun `second lie forgotten and seen at the third lie`() = eachDevice { tap ->
        tap { mark() }; tap { plus() }; tap { mark() }; tap { inBasket() }
        expect(4)
    }

    @Test
    fun `mark forgotten and seen after the end`() = eachDevice { tap ->
        tap { mark() }; tap { inBasket() }; tap { plus() }
        expect(3)
        assertTrue(phoneHole.throws.last().inBasket)
    }

    @Test
    fun `double mark after 5 seconds`() = eachDevice { tap ->
        tap { mark() }; tap { mark() }; tap { undo() }; tap { inBasket() }
        expect(2)
    }

    @Test
    fun `end tap forgotten`() {
        for (onWatch in listOf(false, true)) World().apply {
            start(2)
            val tap: (Player.() -> Unit) -> Unit = { if (onWatch) this.onWatch(it) else onPhone(it) }
            tap { mark() }; tap { mark() }
            if (onWatch) onWatch { nextHole(lastThrowInBasket = true) } else onPhone { nextHole(lastThrowInBasket = true) }
            assertEquals(3, score("1"))
            assertTrue(record("1").play.ended)
            assertEquals("2", phoneHole.name)
            assertEquals("2", watchHole.name)
        }
    }

    @Test
    fun `minus removes the penalty stroke first and keeps the lie`() = eachDevice { tap ->
        phoneAt(100.0); watchAt(100.0)
        phoneAt(100.0); watchAt(100.0)
        tap { penalty(PenaltyReason.OB, here = true) }
        phoneAt(100.0); watchAt(100.0)
        val lie = phoneHole.throws[0].lie
        tap { minus() }
        expect(1, ended = false)
        assertNull(phoneHole.throws[0].penalty)
        assertEquals(lie, phoneHole.throws[0].lie)
        tap { minus() }
        expect(0, ended = false)
        tap { minus() }
        expect(0, ended = false)
    }

    @Test
    fun `the lowest score of an ended hole is 1`() = eachDevice { tap ->
        tap { mark() }; tap { inBasket() }; tap { minus() }; tap { minus() }; tap { minus() }
        expect(1)
    }

    @Test
    fun `undo goes back to the start of the hole`() = eachDevice { tap ->
        tap { mark() }; tap { penalty(PenaltyReason.OTHER, here = false) }; tap { plus() }; tap { minus() }; tap { inBasket() }
        expect(4)
        val scores = List(5) { tap { undo() }; phoneHole.score }
        assertEquals(listOf(3, 4, 3, 1, 0), scores)
        assertFalse(phoneHole.canUndo)
        tap { undo() }
        expect(0, ended = false)
    }

    @Test
    fun `the app ignores a second mark for 5 seconds`() = World().run {
        start()
        onWatch { mark() }
        wait(4)
        watch.mark()
        phone.mark()
        phone.penalty(PenaltyReason.OB, here = true)
        deliver()
        assertEquals(1, phoneHole.score)
        wait(1)
        phone.mark()
        assertEquals(2, phoneHole.score)
        // The basket and + do not wait.
        phone.plus()
        phone.inBasket()
        assertEquals(4, phoneHole.score)
    }

    @Test
    fun `a mark after undo does not wait`() = World().run {
        start()
        onPhone { mark(); undo(); mark() }
        assertEquals(1, phoneHole.score)
    }

    @Test
    fun `an ended hole accepts no mark`() = eachDevice { tap ->
        tap { inBasket() }; tap { mark() }; tap { inBasket() }; tap { penalty(PenaltyReason.LOST, here = false) }
        expect(1)
    }

    @Test
    fun `fairway question after the first mark`() = eachDevice { tap ->
        mapHole(300.0)
        phoneAt(100.0); watchAt(100.0)
        phone.onFix(fixAt(30.0)); watch.onFix(fixAt(30.0))
        tap { mark() }
        phone.onFix(fixAt(30.0)); watch.onFix(fixAt(30.0)); deliver()
        val question = phoneHole.question as Question.Fairway
        assertEquals(question, watchHole.question)
        tap { answerFairway(question.throwId, onFairway = false) }
        assertNull(phoneHole.question)
        assertEquals(Zone.OFF_FAIRWAY, phoneHole.throws[0].zone)
        // Undo ignores the answer and reverses the mark.
        tap { undo() }
        expect(0, ended = false)
    }

    @Test
    fun `putt question when a lie is in a circle`() = eachDevice { tap ->
        mapHole(300.0)
        tap { mark() }
        phone.onFix(fixAt(9.0)); watch.onFix(fixAt(9.0)); deliver()
        val question = phoneHole.question as Question.PuttRange
        assertEquals(PuttChoice.FT_11_33, question.suggested)
        assertEquals(question, watchHole.question)
        assertEquals(Zone.CIRCLE_1, phoneHole.throws[0].zone)
        tap { answerPutt(question.afterThrowId, PuttChoice.FT_33_66) }
        assertNull(phoneHole.question)
        tap { inBasket() }
        assertEquals(Putt(PuttChoice.FT_33_66, confirmed = true), phoneHole.throws[1].putt)
        assertNull(phoneHole.throws[0].putt)
    }

    @Test
    fun `an ignored putt question stays as not confirmed`() = eachDevice { tap ->
        mapHole(300.0)
        tap { mark() }
        phone.onFix(fixAt(9.0)); watch.onFix(fixAt(9.0)); deliver()
        tap { inBasket() }
        assertEquals(Putt(PuttChoice.FT_11_33, confirmed = false), phoneHole.throws[1].putt)
        // The basket throw keeps its putt range after a change before it.
        tap { plus() }
        assertEquals(Putt(PuttChoice.FT_11_33, confirmed = false), phoneHole.throws[2].putt)
        tap { minus() }
        tap { minus() }
        expect(1)
    }

    @Test
    fun `undo of a lie also removes the answer for the next putt`() = World().run {
        start()
        mapHole(300.0)
        phoneAt(20.0)
        onPhone { }
        phoneAt(20.0)
        phone.mark()
        phone.answerPutt((phoneHole.question as Question.PuttRange).afterThrowId, PuttChoice.NOT_A_PUTT)
        phone.undo()
        phone.mark()
        assertTrue(phoneHole.question is Question.PuttRange)
    }

    @Test
    fun `the corrections change all facts of a throw`() = World().run {
        start()
        mapHole(300.0)
        onPhone { plus() }
        onPhone { inBasket() }
        val round = phoneHole.roundId
        val hole = phoneHole.holeId
        fun first() = phoneHole.throws[0]
        assertTrue(first().unplaced)

        val place = fixAt(50 * METERS_PER_FOOT)
        phone.moveLie(round, hole, first().id, place.lat, place.lng)
        assertEquals(Source.MOVED_BY_HAND, first().lie!!.source)
        assertEquals(250, metersToFeet(first().distanceM!!))
        assertEquals(PuttChoice.FT_33_66, phoneHole.throws[1].putt!!.choice)

        phone.setPenalty(round, hole, first().id, PenaltyReason.MANDATORY, previousLie = false)
        assertEquals(3, phoneHole.score)
        assertNull(first().distanceM)
        phone.setPutt(round, hole, phoneHole.throws[1].id, PuttChoice.NOT_A_PUTT)
        assertEquals(PuttChoice.NOT_A_PUTT, phoneHole.throws[1].putt!!.choice)

        phone.addThrow(round, hole, afterThrowId = null)
        assertTrue(first().unplaced)
        assertEquals(4, phoneHole.score)
        phone.setZone(round, hole, first().id, Zone.FAIRWAY)
        assertEquals(Zone.FAIRWAY, first().zone)
        phone.removeThrow(round, hole, first().id)
        assertEquals(3, phoneHole.score)
        phone.removeThrow(round, hole, phoneHole.throws.last().id)
        assertFalse(phoneHole.ended)

        repeat(7) { phone.undo(round, hole) }
        assertTrue(phoneHole.ended)
        assertEquals(2, phoneHole.score)
        assertTrue(first().unplaced)
        checkScores()
    }

    @Test
    fun `the throw after the basket throw goes before it`() = World().run {
        start()
        onPhone { inBasket() }
        phone.addThrow(phoneHole.roundId, phoneHole.holeId, phoneHole.throws.last().id)
        assertTrue(phoneHole.throws.last().inBasket)
        assertEquals(2, phoneHole.score)
    }
}
