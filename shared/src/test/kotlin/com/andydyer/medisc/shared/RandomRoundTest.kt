package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Many random rounds with lost connections and new starts. Both devices must always agree at the end. */
class RandomRoundTest {
    @Test
    fun `the devices agree after each random round`() {
        for (seed in 1..300) {
            val random = Random(seed)
            val world = World()
            try {
                world.play(random)
            } catch (error: Throwable) {
                throw AssertionError("Random round $seed", error)
            }
        }
    }

    private fun World.play(random: Random) {
        start(holes = 3, baskets = 2, basket = "A")
        repeat(40) {
            when (random.nextInt(12)) {
                0 -> disconnect()
                1 -> connect()
                2 -> restartPhone()
                3 -> restartWatch()
                4 -> phoneAt(random.nextDouble(300.0))
                5 -> watchAt(random.nextDouble(300.0))
                in 6..8 -> onWatch { tap(this, random) }
                else -> onPhone {
                    tap(this, random)
                    if (random.nextInt(4) == 0) correct(this, random)
                }
            }
        }
        connect()
        wait(12)
        assertTrue(items.isEmpty())
        val official = phone.view().live!!
        assertEquals(official, watch.live)
        assertEquals(official, phoneStore.data.state(phoneStore.data.live!!))
        checkScores()
        for (hole in official.round.holes) {
            hole.fork?.let { phone.chooseVersion(official.round.id, hole.holeId, Device.entries.random(random)) }
        }
        deliver()
        assertTrue(phone.view().finishCheck()!!.conflicts.isEmpty())
        assertEquals(phone.view().live, watch.live)
        val file = phone.exportText()
        assertTrue(Export.read(file) is ReadResult.Ok)
        // Undo always goes back to a hole with no throws.
        val hole = phoneHole
        var taps = 0
        while (phoneHole.canUndo) {
            phone.undo(hole.roundId, hole.holeId)
            assertTrue(++taps < 200)
        }
        assertEquals(0, phoneHole.score)
    }

    private fun tap(player: Player, random: Random) {
        when (random.nextInt(9)) {
            0, 1, 2 -> player.mark()
            3 -> player.inBasket()
            4 -> player.penalty(PenaltyReason.entries.random(random), random.nextBoolean())
            5 -> player.plus()
            6 -> player.minus()
            7 -> player.undo()
            8 -> player.markFirst(SiteKind.entries.random(random))
        }
    }

    private fun correct(phone: PhoneApp, random: Random) {
        val hole = phone.view().hole!!
        val thrown = hole.throws.randomOrNull(random)?.id
        when (random.nextInt(8)) {
            0 -> phone.addThrow(hole.roundId, hole.holeId, thrown)
            1 -> thrown?.let { phone.removeThrow(hole.roundId, hole.holeId, it) }
            2 -> thrown?.let { phone.moveLie(hole.roundId, hole.holeId, it, 38.0, -97.0) }
            3 -> thrown?.let { phone.setPenalty(hole.roundId, hole.holeId, it, PenaltyReason.OB, false) }
            4 -> phone.markAgain(SiteKind.BASKET, MarkedAgain.entries.drop(1).random(random))
            5 -> phone.nextHole()
            6 -> phone.setBasket(hole.roundId, hole.holeId, hole.facts.hole.baskets.random(random).id)
            7 -> phone.markFirst(SiteKind.BASKET, hole.facts.hole.baskets.random(random).id)
        }
    }
}
