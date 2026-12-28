package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Large errors, delays, gaps, and the start of the GPS on the watch. */
class GpsTest {
    @Test
    fun `a good position on the watch`() = World().run {
        val now = clock.time
        val good = fixAt(10.0)
        assertTrue(good.isGood(Device.WATCH, now))
        assertFalse(good.copy(provider = "fused").isGood(Device.WATCH, now))
        assertFalse(good.copy(isMock = true).isGood(Device.WATCH, now))
        assertFalse(good.copy(timeMs = now - 2001).isGood(Device.WATCH, now))
        assertFalse(good.copy(satellitesInUse = 3).isGood(Device.WATCH, now))
        assertFalse(good.copy(satellitesInUse = null).isGood(Device.WATCH, now))
        assertFalse(good.copy(satellitesTimeMs = now - 5001).isGood(Device.WATCH, now))
        assertFalse(good.copy(accuracyM = GpsLimits.MAX_GOOD_ERROR_M + 0.1).isGood(Device.WATCH, now))
        assertTrue(good.copy(satellitesInUse = null).isGood(Device.PHONE, now))
    }

    @Test
    fun `a late position goes to its mark`() = World().run {
        start()
        onWatch { mark() }
        assertTrue(phoneHole.throws[0].finding)
        watchAt(100.0, errorM = 40.0)
        assertTrue(watchHole.throws[0].finding)
        wait(9)
        watchAt(100.0)
        assertEquals(Device.WATCH, phoneHole.throws[0].lie!!.device)
        watchFeedback.clear()
        wait(5)
        assertTrue(watchFeedback.isEmpty())
    }

    @Test
    fun `a position after 10 seconds is too late`() = World().run {
        start()
        onWatch { mark() }
        wait(10)
        watchAt(100.0)
        assertTrue(phoneHole.throws[0].unplaced)
        assertEquals(1, phoneHole.score)
    }

    @Test
    fun `the position of a reversed mark is ignored`() = World().run {
        start()
        disconnect()
        onWatch { mark() }
        watch.undo()
        watchAt(100.0)
        connect()
        assertEquals(0, phoneHole.score)
    }

    @Test
    fun `a large error shows an approximate distance`() = World().run {
        start()
        mapHole(300.0)
        assertNull(watchHole.distance)
        assertEquals(Band.MARK, watchHole.band)
        onWatch { mark() }
        watchAt(271.0, errorM = 18.0)
        assertTrue(watchHole.distance!!.approximate)
        assertEquals(271, metersToFeet(watchHole.distance!!.meters))
        assertEquals(Band.MARK_AND_BASKET, watchHole.band)
        watchAt(271.0)
        assertFalse(watchHole.distance!!.approximate)
        assertEquals(Band.MARK, watchHole.band)
        watchAt(60.0)
        assertEquals(Band.MISSED_AND_BASKET, watchHole.band)
        wait(6)
        assertNull(watchHole.distance)
    }

    @Test
    fun `before the first throw the band shows only mark`() = World().run {
        start()
        mapHole(60.0)
        watchAt(50.0)
        assertEquals(Band.MARK, watchHole.band)
    }

    @Test
    fun `the start of the GPS on the watch`() = World().run {
        assertEquals(WatchPage.NO_ROUND, watch.view().page)
        start()
        assertEquals(WatchPage.START_GPS, watch.view().page)
        watch.onGpsStarted()
        assertEquals(WatchPage.FINDING_GPS, watch.view().page)
        watch.openHole()
        assertEquals(WatchPage.HOLE, watch.view().page)
        assertEquals(listOf(Sign.FindingGps), watch.view().signs)
        watchFeedback.clear()
        watchAt(300.0)
        assertEquals(listOf(Feedback.READY), watchFeedback)
        assertTrue(watch.view().signs.isEmpty())
        wait(11)
        assertEquals(listOf(Sign.FindingGps), watch.view().signs)
        assertEquals(WatchPage.HOLE, watch.view().page)
    }

    @Test
    fun `battery saver warns, and the player can play without positions`() = World().run {
        start()
        watch.onGpsStarted()
        watchAt(300.0)
        watchFeedback.clear()
        watch.onBatterySaver(true)
        assertEquals(listOf(Feedback.PROBLEM), watchFeedback)
        assertEquals(WatchPage.BATTERY_SAVER, watch.view().page)
        watch.openHole(withoutGps = true)
        assertEquals(WatchPage.HOLE, watch.view().page)
        assertEquals(listOf(Sign.BatterySaver), watch.view().signs)
    }

    @Test
    fun `use my position is only for a live round`() = World().run {
        start()
        mapHole(300.0)
        onPhone { plus() }
        val hole = phoneHole
        assertFalse(phone.useMyPosition(hole.roundId, hole.holeId, hole.throws[0].id))
        phoneAt(80.0)
        assertTrue(phone.useMyPosition(hole.roundId, hole.holeId, hole.throws[0].id))
        assertEquals(Source.MARKED, phoneHole.throws[0].lie!!.source)
        onPhone { finishRound() }
        phoneAt(80.0)
        assertFalse(phone.useMyPosition(hole.roundId, hole.holeId, hole.throws[0].id))
    }
}
