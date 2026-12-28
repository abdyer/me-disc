package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The 12 examples and the 17 rules of ticket 09, and the hole that each device shows. */
class LostConnectionTest {
    private fun world(start: Int = 0, holes: Int = 18, test: World.() -> Unit) = World().run {
        start(holes)
        repeat(start) { onPhone { mark() } }
        test()
    }

    private fun World.offline(watch: List<WatchApp.() -> Unit> = emptyList(), phone: List<PhoneApp.() -> Unit> = emptyList()) {
        disconnect()
        watch.forEach { onWatch(it) }
        phone.forEach { onPhone(it) }
    }

    private fun World.expectSame(score: Int) {
        assertEquals(score, phoneHole.score)
        assertEquals(score, watchHole.score)
        assertNull(phoneHole.conflict)
        assertNull(watchHole.conflict)
        assertTrue(items.isEmpty())
    }

    @Test
    fun `example 1 - only the watch changed the hole`() = world {
        offline(watch = listOf({ mark() }, { mark() }, { inBasket() }))
        assertEquals(3, watchHole.score)
        assertEquals(listOf(Sign.NoPhone(3)), watch.view().signs.filterIsInstance<Sign.NoPhone>())
        connect()
        expectSame(3)
    }

    @Test
    fun `example 2 - different scores ask the player`() {
        for ((version, score) in listOf(Device.WATCH to 3, Device.PHONE to 2)) for (onWatch in listOf(true, false)) {
            world(start = 1) {
                offline(watch = listOf({ mark() }, { inBasket() }), phone = listOf { plus() })
                connect()
                for (conflict in listOf(phoneHole.conflict!!, watchHole.conflict!!)) {
                    assertEquals(VersionSummary(3, 3), conflict.watch)
                    assertEquals(VersionSummary(2, 2), conflict.phone)
                }
                assertTrue(phone.view().showConflict)
                assertTrue(watch.view().showConflict)
                assertTrue(Sign.Check in watch.view().signs)
                // Until the answer, the hole uses the watch version.
                assertEquals(3, phoneHole.score)
                if (onWatch) watch.chooseVersion(version) else phone.chooseVersion(phoneHole.roundId, phoneHole.holeId, version)
                deliver()
                expectSame(score)
            }
        }
    }

    @Test
    fun `example 3 - the same score uses the watch version`() = world(start = 1) {
        offline(watch = listOf { mark() }, phone = listOf { plus() })
        connect()
        expectSame(2)
        assertTrue(phoneHole.throws[1].source.byMark)
        // The next taps continue from the watch version, with no late question.
        onPhone { penalty(PenaltyReason.LOST, here = false) }
        expectSame(4)
        onWatch { inBasket() }
        expectSame(5)
    }

    @Test
    fun `a new watch tap after an equal score needs no question`() = world(start = 1) {
        offline(watch = listOf { mark() }, phone = listOf { plus() })
        connect()
        onWatch { inBasket() }
        expectSame(3)
    }

    @Test
    fun `example 4 - changes on different holes both count`() = world {
        val third = phone.view().live!!.round.holes[2].holeId
        val fifth = phone.view().live!!.round.holes[4].holeId
        phone.goTo(third)
        repeat(4) { onPhone { mark() } }
        phone.goTo(fifth)
        repeat(4) { onWatch { nextHole() } }
        assertEquals("5", watchHole.name)
        disconnect()
        repeat(2) { onWatch { mark() } }
        onWatch { inBasket() }
        phone.goTo(third)
        onPhone { minus() }
        connect()
        assertEquals(3, score("3"))
        assertEquals(3, score("5"))
        assertNull(phoneHole.conflict)
    }

    @Test
    fun `example 5 - late marks go into a finished round`() = world {
        onPhone { goTo(live!!.round.holes[16].holeId) }
        repeat(16) { onWatch { nextHole() } }
        disconnect()
        onWatch { inBasket() }
        onWatch { nextHole() }
        onWatch { mark() }
        onWatch { inBasket() }
        assertTrue(phone.view().finishCheck()!!.watchNotConnected)
        onPhone { finishRound() }
        assertEquals("18", watchHole.name)
        connect()
        assertEquals(1, score("17"))
        assertEquals(2, score("18"))
        val round = phone.view().data.finished.single()
        val message = phone.view().device.messages.single() as SavedMessage.LateThrows
        assertEquals(3, message.throws)
        assertEquals(round.holes.takeLast(2).map { it.holeId }, message.holeIds)
        assertEquals(WatchPage.NO_ROUND, watch.view().page)
        assertTrue(items.isEmpty())
        phone.closeMessage(message)
        assertTrue(phone.view().device.messages.isEmpty())
    }

    @Test
    fun `a conflict in a finished round keeps its question`() = world(start = 1) {
        disconnect()
        repeat(2) { onWatch { mark() } }
        onPhone { inBasket() }
        val hole = phoneHole.holeId
        val round = phoneHole.roundId
        onPhone { finishRound() }
        connect()
        assertEquals(VersionSummary(2, 2), phone.view().holeOf(round, hole)!!.conflict!!.phone)
        phone.chooseVersion(round, hole, Device.PHONE)
        assertEquals(2, phone.view().holeOf(round, hole)!!.score)
        assertTrue(phone.view().data.finished.single().finished)
    }

    @Test
    fun `example 6 - an action that arrives two times counts one time`() = world {
        disconnect()
        onWatch { mark() }
        val item = Wire.decode<WatchItem>(items.values.single())!!
        phone.onWatchItem(item)
        phone.onWatchItem(item)
        assertEquals(1, phoneHole.score)
        connect()
        phone.onWatchItem(item)
        deliver()
        expectSame(1)
    }

    @Test
    fun `example 7 - two undo taps for the same action reverse it one time`() = world(start = 2) {
        offline(watch = listOf { undo() }, phone = listOf { undo() })
        connect()
        expectSame(1)
    }

    @Test
    fun `example 8 - actions in the wrong order`() = world(start = 1) {
        disconnect()
        onWatch { mark() }
        onWatch { undo() }
        val (mark, undo) = items.values.map { Wire.decode<WatchItem>(it)!! }
        val before = record("1").actions.size
        phone.onWatchItem(undo)
        assertEquals(before, record("1").actions.size)
        phone.onWatchItem(mark)
        assertEquals(before + 2, record("1").actions.size)
        connect()
        expectSame(1)
    }

    @Test
    fun `example 9 - no position after 10 seconds`() = world {
        disconnect()
        onWatch { mark() }
        assertEquals(MarkState.FINDING, watchHole.markState)
        watchFeedback.clear()
        wait(10)
        assertEquals(listOf(Feedback.PROBLEM), watchFeedback)
        assertTrue(watchHole.throws[0].unplaced)
        connect()
        expectSame(1)
        assertTrue(phoneHole.throws[0].unplaced)
    }

    @Test
    fun `example 10 - a penalty on the watch`() = world {
        offline(watch = listOf({ penalty(PenaltyReason.OB, here = true) }, { mark() }, { inBasket() }))
        connect()
        expectSame(4)
    }

    @Test
    fun `example 11 - a double mark on two connected devices`() = world {
        onWatch { mark() }
        wait(3)
        phone.mark()
        deliver()
        expectSame(1)
    }

    @Test
    fun `a double mark at the same moment on both devices counts one time`() = world {
        offline(watch = listOf { mark() }, phone = listOf { mark() })
        connect()
        expectSame(1)
    }

    @Test
    fun `example 12 - an import removed the round`() = World().run {
        start(2)
        phone.finishRound()
        phone.deleteRound(phone.view().data.finished.single().id)
        val withoutRound = phone.exportText()
        start(2)
        repeat(2) { onPhone { mark() } }
        disconnect()
        onWatch { mark() }
        assertEquals(3, watchHole.score)
        onPhone { finishRound() }
        val file = (phone.checkImport(withoutRound) as ImportCheck.Ready)
        assertEquals(1, file.missingRounds.size)
        phone.import(file.file)
        connect()
        assertTrue(phone.view().showHeldQuestion)
        assertEquals(1, phone.view().heldThrows)
        assertTrue(phone.view().data.rounds.isEmpty())

        // "Later": the watch keeps the action, and a new round operates.
        phone.heldLater()
        assertEquals(1, items.size)
        startAgain(phone.view().data.courses.first().id)
        onWatch { mark() }
        assertEquals(1, phoneHole.score)
        assertEquals(1, items.size)
        restartPhone()
        assertTrue(phone.view().showHeldQuestion)
        assertEquals(1, phoneHole.score)

        phone.deleteHeld()
        deliver()
        assertTrue(items.isEmpty())
        assertFalse(phone.view().showHeldQuestion)
        assertEquals(1, phoneHole.score)
    }

    @Test
    fun `held actions go into their round when it returns`() = world(start = 1) {
        disconnect()
        onWatch { mark() }
        onPhone { finishRound() }
        val old = phone.exportText()
        phone.deleteRound(phone.view().data.finished.single().id)
        connect()
        assertEquals(1, phone.view().heldThrows)
        phone.import((phone.checkImport(old) as ImportCheck.Ready).file)
        deliver()
        assertEquals(2, score("1"))
        assertFalse(phone.view().showHeldQuestion)
        assertTrue(items.isEmpty())
    }

    @Test
    fun `an import without earlier actions gets the full version of the watch`() = world {
        onWatch { mark() }
        val old = phone.exportText()
        repeat(2) { onWatch { mark() } }
        // The phone lost its data, and an older automatic backup returned.
        phoneStore.data = (Export.read(old) as ReadResult.Ok).file.data
        disconnect()
        onWatch { inBasket() }
        restartPhone()
        assertEquals(1, phoneHole.score)
        connect()
        expectSame(4)
        onWatch { undo() }
        expectSame(3)
    }

    @Test
    fun `an import with a different change asks the player`() = world {
        onWatch { mark() }
        val old = phone.exportText()
        repeat(2) { onWatch { mark() } }
        phoneStore.data = (Export.read(old) as ReadResult.Ok).file.data
        disconnect()
        restartPhone()
        onPhone { inBasket() }
        connect()
        assertEquals(3, phoneHole.conflict!!.watch.score)
        assertEquals(2, phoneHole.conflict!!.phone.score)
        assertEquals(phoneHole.conflict!!.forkId, watchHole.conflict!!.forkId)
    }

    @Test
    fun `new taps go into the watch version and the question shows the new score`() = world(start = 1) {
        offline(watch = listOf({ mark() }, { mark() }), phone = listOf { plus() })
        connect()
        onPhone { mark() }
        assertEquals(4, watchHole.conflict!!.watch.score)
        assertEquals(2, phoneHole.conflict!!.phone.score)
        onWatch { inBasket() }
        assertEquals(5, phoneHole.conflict!!.watch.score)
    }

    @Test
    fun `later keeps the check sign and the finish shows it again`() = world(start = 1) {
        offline(watch = listOf({ mark() }, { mark() }), phone = listOf { plus() })
        connect()
        phone.later(phoneHole.conflict!!.forkId)
        watch.later()
        assertFalse(phone.view().showConflict)
        assertFalse(watch.view().showConflict)
        assertTrue(Sign.Check in watch.view().signs)
        assertEquals(listOf("1"), phone.view().finishCheck()!!.conflicts.map { it.name })
    }

    @Test
    fun `the first answer counts`() = world(start = 1) {
        offline(watch = listOf({ mark() }, { mark() }), phone = listOf { plus() })
        connect()
        disconnect()
        phone.chooseVersion(phoneHole.roundId, phoneHole.holeId, Device.PHONE)
        watch.chooseVersion(Device.WATCH)
        connect()
        expectSame(2)
    }

    @Test
    fun `a late watch tap after the phone version was selected asks again`() = world(start = 1) {
        offline(watch = listOf({ mark() }, { mark() }), phone = listOf { plus() })
        connect()
        disconnect()
        onWatch { inBasket() }
        phone.chooseVersion(phoneHole.roundId, phoneHole.holeId, Device.PHONE)
        connect()
        assertEquals(VersionSummary(4, 4), phoneHole.conflict!!.watch)
        assertEquals(VersionSummary(2, 2), phoneHole.conflict!!.phone)
    }

    @Test
    fun `undo reverses a correction of the phone from the watch`() = world(start = 2) {
        val hole = phoneHole
        onPhone { removeThrow(hole.roundId, hole.holeId, hole.throws[0].id) }
        assertEquals(1, watchHole.score)
        onWatch { undo() }
        expectSame(2)
    }

    @Test
    fun `answers and positions make no conflict`() = world(start = 1) {
        disconnect()
        val first = phoneHole.throws[0].id
        onPhone { answerFairway(first, onFairway = true) }
        onWatch { mark() }
        connect()
        expectSame(2)
        assertEquals(Zone.FAIRWAY, phoneHole.throws[0].zone)
    }

    @Test
    fun `both devices mark the same tee`() = world {
        disconnect()
        phoneAt(300.0)
        assertTrue(phone.markFirst(SiteKind.TEE))
        watchAt(290.0)
        assertTrue(watch.markFirst(SiteKind.TEE))
        connect()
        assertEquals(Device.PHONE, watchHole.facts.teePosition!!.device)
        assertEquals(phoneHole.facts.teePosition, watchHole.facts.teePosition)
        assertEquals(SavedMessage.BothMarked(SiteKind.TEE, "1"), phone.view().device.messages.single())
        assertTrue(items.isEmpty())
    }

    @Test
    fun `the watch marks a tee and a basket without the phone`() = world {
        disconnect()
        watchAt(300.0)
        assertEquals(SiteKind.TEE, watchHole.prompt)
        watch.markFirst(SiteKind.TEE)
        assertNull(watchHole.prompt)
        onWatch { inBasket() }
        assertEquals(SiteKind.BASKET, watchHole.prompt)
        watchAt(0.0)
        watch.markFirst(SiteKind.BASKET)
        connect()
        assertEquals(300, metersToFeet(phoneHole.throws[0].distanceM!!))
    }

    // The app versions

    @Test
    fun `different versions stop the watch until the update`() = world {
        onWatch { mark() }
        disconnect()
        onWatch { mark() }
        phoneVersion = 2
        restartPhone()
        connect()
        assertTrue(phone.view().updateBothApps)
        assertTrue(watch.view().updateBothApps)
        assertEquals(1, phoneHole.score)
        assertEquals(1, items.size)
        val course = phone.view().data.courses.single().id
        phone.finishRound()
        startAgain(course)
        assertEquals("1", watchHole.name)
        assertEquals(2, watchHole.score)

        watchVersion = 2
        restartWatch()
        deliver()
        assertFalse(phone.view().updateBothApps)
        assertEquals(2, phone.view().data.finished.single().holes.first().play.score)
        assertTrue(items.isEmpty())
        assertEquals(phone.view().live!!.round.id, watch.live!!.round.id)
        assertEquals(0, watchHole.score)
    }

    // The hole on each device

    @Test
    fun `a tap for the next hole moves both devices`() = world {
        onPhone { nextHole() }
        assertEquals("2" to "2", phoneHole.name to watchHole.name)
        onWatch { nextHole() }
        assertEquals("3" to "3", phoneHole.name to watchHole.name)
        assertNull(phone.view().watchHole)
    }

    @Test
    fun `all other changes move one device`() = world {
        onPhone { nextHole() }
        onWatch { previousHole() }
        assertEquals("2" to "1", phoneHole.name to watchHole.name)
        assertEquals("1", phone.view().watchHole!!.name)
        // The devices show different holes, thus a tap moves only one of them.
        onPhone { nextHole() }
        assertEquals("3" to "1", phoneHole.name to watchHole.name)
        onPhone { goTo(live!!.round.holes[0].holeId) }
        assertEquals("1" to "1", phoneHole.name to watchHole.name)
    }

    @Test
    fun `no device moves by itself after a lost connection`() = world {
        disconnect()
        repeat(2) { onWatch { nextHole() } }
        assertNull(phone.view().watchHole)
        connect()
        assertEquals("1" to "3", phoneHole.name to watchHole.name)
        assertEquals("3", phone.view().watchHole!!.name)
    }

    @Test
    fun `a move that arrives late moves nothing`() = world {
        phone.nextHole()
        disconnect()
        wait(60)
        connect()
        assertEquals("2" to "1", phoneHole.name to watchHole.name)
    }

    @Test
    fun `both apps keep their data after a stop`() = world(start = 1) {
        disconnect()
        onWatch { mark() }
        onWatch { nextHole() }
        restartWatch()
        assertEquals("2", watchHole.name)
        restartPhone()
        connect()
        assertEquals(2, phoneHole.score)
        assertEquals("2", watchHole.name)
    }

    @Test
    fun `the phone changes the basket while the watch has no connection`() = World().run {
        start(baskets = 2, basket = "A")
        val hole = phoneHole
        val b = hole.facts.hole.baskets[1]
        disconnect()
        watchAt(200.0)
        watch.mark()
        watch.inBasket()
        watchAt(0.0)
        assertTrue(watch.markFirst(SiteKind.BASKET))
        phoneAt(100.0)
        phone.setBasket(hole.roundId, hole.holeId, b.id)
        assertTrue(phone.markFirst(SiteKind.BASKET))
        connect()
        // The mark of the watch goes to basket A, and the hole uses basket B.
        assertEquals(phone.view().live, watch.live)
        assertEquals("B", watchHole.basketName)
        assertEquals(2, watchHole.score)
        assertTrue(watchHole.facts.hole.baskets.all { it.site.positions.size == 1 })
        assertEquals(100, metersToFeet(watchHole.throws[0].lieToBasketM!!))
        assertTrue(phone.view().device.messages.isEmpty())
    }
}
