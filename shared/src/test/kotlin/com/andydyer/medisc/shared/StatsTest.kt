package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The example round and the table of special conditions of ticket 10. */
class StatsTest {
    /** Marks a lie at a distance from the basket, in feet. */
    private fun World.lie(feet: Double) {
        wait(6)
        phoneAt(feet)
        phone.mark()
        checkScores()
    }

    private fun World.fairway(answer: Boolean) =
        phone.answerFairway((phoneHole.question as Question.Fairway).throwId, answer)

    private fun World.exampleRound(): String {
        val course = start(holes = 5)
        // Hole 1: normal.
        mapHole(300.0)
        lie(30.0); lie(5.0)
        onPhone { inBasket(); nextHole() }
        // Hole 2: the tee throw is out of bounds.
        mapHole(300.0)
        wait(6); phoneAt(100.0)
        phone.penalty(PenaltyReason.OB, here = true)
        lie(25.0)
        onPhone { inBasket(); nextHole() }
        // Hole 3: an unplaced throw.
        mapHole(400.0)
        lie(90.0)
        fairway(true)
        phone.plus()
        lie(8.0)
        onPhone { inBasket(); nextHole() }
        // Hole 4: no basket position.
        phoneAt(300.0)
        phone.markFirst(SiteKind.TEE)
        lie(60.0)
        fairway(false)
        lie(20.0)
        onPhone { inBasket(); nextHole() }
        // Hole 5: not ended.
        mapHole(400.0)
        lie(100.0); lie(50.0)
        lie(12.0)
        return course
    }

    @Test
    fun `example round`() = World().run {
        exampleRound()
        val round = phone.view().live!!.round
        assertEquals(listOf(3, 4, 4, 3), round.holes.take(4).map { it.play.score })
        assertEquals(RoundTotal(14, 12, 4, 5), phone.view().live!!.total())
        // A round that the player still plays does not count for all rounds.
        assertNull(phone.view().allStats.averageTeeThrowM)
        val check = phone.view().finishCheck()!!
        assertEquals(listOf("5"), check.notEnded.map { it.name })
        phone.finishRound()

        for (stats in listOf(phone.view().roundStats(round.id)!!, phone.view().allStats)) {
            assertEquals(Share(2, 4), stats.fairwayHits)
            assertEquals(50, stats.fairwayHits.percent)
            assertEquals(Share(2, 2), stats.putts[PuttChoice.FT_0_11])
            assertEquals(Share(1, 2), stats.putts[PuttChoice.FT_11_33])
            assertEquals(Share(0, 1), stats.putts[PuttChoice.FT_33_66])
            assertEquals(280, metersToFeet(stats.averageTeeThrowM!!))
            assertEquals(310, metersToFeet(stats.longestTeeThrowM!!))
        }
    }

    @Test
    fun `average and best score of hole 1`() = World().run {
        val course = start()
        repeat(3) { onPhone { mark() } }
        onPhone { inBasket() }
        onPhone { finishRound() }
        startAgain(course)
        mapHole(300.0)
        repeat(2) { onPhone { mark() } }
        onPhone { inBasket() }
        val hole = phoneHole
        assertEquals(1, phone.view().holeStats(hole.holeId, hole.facts.tee.id, hole.facts.basket.id)!!.rounds)
        onPhone { finishRound() }
        assertEquals(HoleStats(3.5, 3, 2), phone.view().holeStats(hole.holeId, hole.facts.tee.id, hole.facts.basket.id))
    }

    @Test
    fun `each combination of a tee and a basket has its own average`() = World().run {
        val course = start(tees = 2, tee = "A", baskets = 2, basket = "A")
        val hole = phoneHole.facts.hole
        var throws = 0
        for (tee in hole.tees) for (basket in hole.baskets) {
            if (throws > 0) startAgain(course, tee.name, basket = basket.name)
            repeat(throws++) { onPhone { plus() } }
            onPhone { inBasket() }
            onPhone { finishRound() }
        }
        val scores = hole.tees.flatMap { tee -> hole.baskets.map { phone.view().holeStats(hole.id, tee.id, it.id) } }
        assertEquals((1..4).map { HoleStats(it.toDouble(), it, 1) }, scores)
    }

    @Test
    fun `no data gives no number`() = World().run {
        val stats = phone.view().allStats
        assertNull(stats.fairwayHits.percent)
        assertNull(stats.averageTeeThrowM)
        assertTrue(stats.putts.values.all { it.percent == null })
    }

    @Test
    fun `an ace counts to the basket, and a circle has priority over the answer`() = World().run {
        start(holes = 2)
        mapHole(200.0)
        onPhone { inBasket(); nextHole() }
        phoneAt(250.0)
        phone.markFirst(SiteKind.TEE)
        lie(30.0)
        fairway(false)
        onPhone { inBasket() }
        assertEquals(Share(1, 2), phone.view().roundStats(phoneHole.roundId)!!.fairwayHits)
        // The basket gets its position after the hole. The lie is then in circle 1.
        phoneAt(0.0)
        phone.markFirst(SiteKind.BASKET)
        val stats = phone.view().roundStats(phoneHole.roundId)!!
        assertEquals(Share(2, 2), stats.fairwayHits)
        assertEquals(Share(1, 1), stats.putts[PuttChoice.FT_11_33])
        assertEquals(210, metersToFeet(stats.averageTeeThrowM!!))
    }

    @Test
    fun `a throw with a penalty has no distance and is a miss`() {
        for (reason in PenaltyReason.entries) World().run {
            start()
            mapHole(300.0)
            wait(6); phoneAt(20.0)
            phone.penalty(reason, here = true)
            val stats = phone.view().roundStats(phoneHole.roundId)!!
            assertEquals(Share(0, 1), stats.fairwayHits)
            assertNull(stats.averageTeeThrowM)
        }
    }

    @Test
    fun `a missed putt with a penalty or no position is a miss`() = World().run {
        start()
        mapHole(300.0)
        lie(20.0)
        phone.plus()
        val stats = phone.view().roundStats(phoneHole.roundId)!!
        assertEquals(Share(0, 1), stats.putts[PuttChoice.FT_11_33])
        // A putt from a lie that is not known counts only with an answer.
        phone.inBasket()
        val after = phone.view().roundStats(phoneHole.roundId)!!
        assertEquals(1, after.putts.values.sumOf { it.of })
        phone.setPutt(phoneHole.roundId, phoneHole.holeId, phoneHole.throws.last().id, PuttChoice.FT_0_11)
        assertEquals(Share(1, 1), phone.view().roundStats(phoneHole.roundId)!!.putts[PuttChoice.FT_0_11])
    }

    @Test
    fun `a putt that the player rejects does not count`() = World().run {
        start()
        mapHole(300.0)
        lie(20.0)
        phone.answerPutt((phoneHole.question as Question.PuttRange).afterThrowId, PuttChoice.NOT_A_PUTT)
        phone.inBasket()
        assertEquals(0, phone.view().roundStats(phoneHole.roundId)!!.putts.values.sumOf { it.of })
    }

    @Test
    fun `a confirmed range stays, and a range that is not confirmed gets the new suggestion`() = World().run {
        start(holes = 2)
        mapHole(300.0)
        lie(20.0)
        phone.answerPutt((phoneHole.question as Question.PuttRange).afterThrowId, PuttChoice.FT_11_33)
        onPhone { inBasket() }
        val confirmed = phoneHole
        onPhone { nextHole() }
        mapHole(300.0)
        lie(20.0)
        onPhone { inBasket() }
        val open = phoneHole
        val near = fixAt(1.0)
        for (hole in listOf(confirmed, open)) {
            phone.moveLie(hole.roundId, hole.holeId, hole.throws[0].id, near.lat, near.lng)
        }
        fun putt(hole: HoleView) = phone.view().holeOf(hole.roundId, hole.holeId)!!.throws[1].putt!!.choice
        assertEquals(PuttChoice.FT_11_33, putt(confirmed))
        assertEquals(PuttChoice.FT_0_11, putt(open))
        // A lie that the player moved still counts.
        assertEquals(2, phone.view().roundStats(open.roundId)!!.fairwayHits.count)
    }

    @Test
    fun `a throw from the tee is never a putt`() = World().run {
        start()
        mapHole(60.0)
        onPhone { penalty(PenaltyReason.RETHROW, here = false) }
        assertNull(phoneHole.question)
        assertNull(phoneHole.puttAfterThrowId)
        onPhone { inBasket() }
        assertTrue(phoneHole.throws.all { it.putt == null })
    }

    @Test
    fun `limits of the circles and the ranges`() {
        assertEquals(Zone.CIRCLE_1, circleOf(10.0))
        assertEquals(Zone.CIRCLE_2, circleOf(10.001))
        assertEquals(Zone.CIRCLE_2, circleOf(20.0))
        assertNull(circleOf(20.001))
        assertEquals(PuttChoice.FT_0_11, puttRangeOf(11 * METERS_PER_FOOT))
        assertEquals(PuttChoice.FT_11_33, puttRangeOf(3.36))
        assertEquals(PuttChoice.FT_11_33, puttRangeOf(10.0))
        assertEquals(PuttChoice.FT_33_66, puttRangeOf(20.0))
        assertNull(puttRangeOf(20.001))
    }
}
