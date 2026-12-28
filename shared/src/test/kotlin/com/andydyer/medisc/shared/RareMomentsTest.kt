package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Rare moments that the examples of the tickets do not show. */
class RareMomentsTest {
    private fun world(holes: Int = 4, test: World.() -> Unit) = World().run {
        start(holes)
        test()
    }

    @Test
    fun `an app that stays open asks about the round on the next day`() = world {
        phone.continueRound()
        phone.onOpened()
        assertEquals(Resume.NONE, phone.view().resume)
        clock.time += TestClock.DAY_MS
        phone.onOpened()
        assertEquals(Resume.ASK_ABOUT_OLD_ROUND, phone.view().resume)
        phone.continueRound()
        phone.onOpened()
        assertEquals(Resume.NONE, phone.view().resume)
    }

    @Test
    fun `the finish of a round stops the position search of the watch`() = world {
        wait(6)
        watch.mark()
        deliver()
        phone.finishRound()
        deliver()
        val thrown = record("1").play.throws.single()
        assertFalse(thrown.finding)
        assertEquals(Lie.Unknown, thrown.lie)
    }

    @Test
    fun `a late mark without a position does not look for it forever`() = world {
        wait(6)
        disconnect()
        phone.finishRound()
        watch.mark()
        connect()
        assertFalse(record("1").play.throws.single().finding)
    }

    @Test
    fun `a late minus in a finished round gives a message`() = world {
        onPhone { plus() }
        onPhone { plus() }
        disconnect()
        onWatch { minus() }
        phone.finishRound()
        connect()
        val message = phone.view().device.messages.single() as SavedMessage.LateThrows
        assertEquals(0, message.throws)
        assertEquals(1, message.holeIds.size)
    }

    @Test
    fun `two fast taps for the next hole move both devices`() = world {
        phone.nextHole()
        phone.nextHole()
        deliver()
        assertEquals("3", phoneHole.name)
        assertEquals("3", watchHole.name)
        watch.nextHole()
        deliver()
        assertEquals("4", phoneHole.name)
        assertEquals("4", watchHole.name)
    }

    @Test
    fun `two fast taps on the watch move both devices`() = world {
        watch.nextHole()
        watch.nextHole()
        deliver()
        assertEquals("3", phoneHole.name)
        assertEquals("3", watchHole.name)
    }

    @Test
    fun `a removed throw gives the putt a new suggestion`() = world {
        mapHole(300.0)
        for (feet in listOf(50.0, 10.0)) onPhone {
            phoneAt(feet)
            mark()
        }
        onPhone { inBasket() }
        val near = phoneHole.throws[1].id
        onPhone { removeThrow(phoneHole.roundId, phoneHole.holeId, near) }
        assertEquals(PuttChoice.FT_33_66, phoneHole.throws.last().putt?.choice)
    }

    @Test
    fun `a tap in an open sheet goes to the hole of the sheet`() = world {
        val first = phoneHole.holeId
        onPhone { plus() }
        onWatch { nextHole() }
        assertEquals("2", phoneHole.name)
        onPhone { onHole(first) { penalty(PenaltyReason.LOST, here = false) } }
        assertEquals("1", phoneHole.name)
        assertEquals(3, score("1"))
        assertEquals(0, score("2"))
        assertTrue(phone.view().watchHole != null)
    }
}
