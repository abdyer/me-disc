package com.andydyer.medisc.shared

import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The files in the test resources come from format 1 of the app. Never change them. */
class UpgradeTest {
    private fun file(name: String) = javaClass.getResource("/$name")!!.readText()

    @Test
    fun `an export of format 1 keeps the scores, the pars and the positions`() = World().run {
        phone.import((phone.checkImport(file("export-v1.json")) as ImportCheck.Ready).file)
        val state = phone.view().live!!
        assertEquals(listOf(2, 1, 4), state.round.holes.map { it.play.score })
        assertEquals(listOf(3, 3, 3), state.round.holes.map { it.play.setup.par })
        assertEquals(listOf(false, false, true), state.round.holes.map { it.hasConflict })
        assertTrue(state.course.holes.all { hole -> hole.baskets.map { it.name } == listOf("Main") })

        val hole = state.course.holes[0]
        val basket = hole.baskets[0]
        assertEquals(listOf(4, 3), hole.tees.map { it.par(basket.id) })
        assertNotNull(basket.site.current)
        phone.setTee(state.round.id, hole.id, hole.tees[0].id)
        val facts = phone.view().live!!.facts(hole.id)
        assertEquals(4, facts.par)
        val tee = facts.teePosition!!
        val end = facts.basketPosition!!
        assertEquals(300, metersToFeet(distanceM(tee.lat, tee.lng, end.lat, end.lng)))
        // Undo also reverses the old change of the par and the old marks.
        while (phone.view().holeOf(state.round.id, hole.id)!!.canUndo) phone.undo(state.round.id, hole.id)
        val empty = phone.view().data.courses[0].holes[0]
        assertEquals(3, empty.tees[0].par(basket.id))
        assertNull(empty.baskets[0].site.current)
        assertNull(empty.tees[0].site.current)
    }

    @Test
    fun `the watch keeps its waiting marks, and the phone receives them`() = World().run {
        phone.import((phone.checkImport(file("export-v1.json")) as ImportCheck.Ready).file)
        disconnect()
        watchStore.text = file("watch-v1.json")
        restartWatch()
        assertEquals(2, watch.view().waiting)
        assertEquals("3", watchHole.name)
        assertEquals(5, watchHole.score)
        assertNotNull(watchHole.facts.basketPosition)
        assertEquals(Export.VERSION, WatchData.fromText(WatchData.fromText(watchStore.text!!).toText()).format)
        connect()
        assertEquals(0, watch.view().waiting)
        assertEquals(phone.view().live, watch.live)
        assertEquals(5, score("3"))
        assertNotNull(phone.view().live!!.course.holes[2].baskets[0].site.current)
    }

    @Test
    fun `the phone keeps the held items`() {
        val json = MeDiscJson.parseToJsonElement(file("device-v1.json")).jsonObject
        val device = MeDiscJson.decodeFromJsonElement<DeviceData>(UpgradeTo2.device(json))
        val mark = device.held.last().action!!.act as Act.MarkSite
        assertEquals(3, device.held.size)
        assertEquals("${device.held.last().holeId}-basket", mark.basketId)
    }

    @Test
    fun `a rejected version gets the basket`() {
        val mark = """{"id":"a","device":"watch","timeMs":1,"change":false,"act":{"type":"site","site":"basket","teeId":"t",""" +
            """"position":{"id":"p","lat":1.0,"lng":1.0,"source":"marked","device":"watch","timeMs":1},"how":"first"}}"""
        val record = """{"holeId":"h","setup":{"teeId":"t","par":3},"rejected":{"watchActions":[$mark],"phoneChange":1}}"""
        val new = MeDiscJson.decodeFromJsonElement<HoleRecord>(UpgradeTo2.record(MeDiscJson.parseToJsonElement(record).jsonObject))
        assertEquals("h-basket", new.setup.basketId)
        assertEquals("p", new.rejected!!.watchActions.play(new.setup).setup.basketPositionId)
    }
}
