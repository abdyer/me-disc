package com.andydyer.medisc.shared

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * The upgrade of saved data from format 1 to format 2. In format 1, a hole had one basket with no name.
 *
 * The export file, the database and the file of the watch use the same functions. The ID of the
 * basket comes from the ID of the hole, thus the app can upgrade each part without the other parts.
 * Do not change this file after the release of format 2.
 */
object UpgradeTo2 {
    private const val BASKET_NAME = "Main"

    fun appData(data: JsonObject) = data.change("courses") { it.each(::course) }.change("rounds") { it.each(::round) }

    fun course(course: JsonObject) = course.change("holes") { it.each(::hole) }

    /** One hole of a round. */
    fun record(record: JsonObject): JsonObject {
        val basketId = basketId(record.text("holeId"))
        fun actions(owner: JsonElement, name: String) =
            owner.jsonObject.change(name) { list -> list.each { action(it, basketId) } }
        return actions(record, "actions")
            .change("setup") { it.jsonObject.with("basketId", basketId) }
            .change("fork") { actions(it, "phoneActions") }
            .change("rejected") { actions(it, "watchActions") }
    }

    /** The data of the phone that is not in the export file. */
    fun device(data: JsonObject) = data.change("held") { it.each(::item) }

    fun watch(data: JsonObject) = data
        .change("waiting") { it.each(::item) }
        .change("state") { state -> state.jsonObject.change("course") { course(it.jsonObject) }.change("round") { round(it.jsonObject) } }

    private fun basketId(holeId: String) = JsonPrimitive("$holeId-basket")

    private fun round(round: JsonObject) = round.change("holes") { it.each(::record) }

    private fun hole(hole: JsonObject): JsonObject {
        val basketId = basketId(hole.text("id"))
        val basket = buildJsonObject {
            put("id", basketId)
            put("name", JsonPrimitive(BASKET_NAME))
            hole["basket"]?.let { put("site", it) }
        }
        val upgraded = hole.change("tees") { tees ->
            tees.each { tee -> JsonObject(tee - "par" + ("pars" to JsonObject(mapOf(basketId.content to tee.getValue("par"))))) }
        }
        return JsonObject(upgraded - "basket" + ("baskets" to JsonArray(listOf(basket))))
    }

    private fun item(item: JsonObject): JsonObject {
        val basketId = basketId(item.text("holeId"))
        return item.change("content") { content ->
            content.jsonObject
                .change("action") { action(it.jsonObject, basketId) }
                .change("actions") { list -> list.each { action(it, basketId) } }
        }
    }

    /** Only the mark of a tee or a basket and the change of the par have the ID of a basket. */
    private fun action(action: JsonObject, basketId: JsonPrimitive) = action.change("act") { act ->
        if (act.jsonObject.text("type") in setOf("site", "par")) act.jsonObject.with("basketId", basketId) else act
    }

    private fun JsonObject.text(name: String) = getValue(name).jsonPrimitive.content

    private fun JsonObject.with(name: String, value: JsonElement) = JsonObject(this + (name to value))

    /** An absent value stays absent. */
    private fun JsonObject.change(name: String, change: (JsonElement) -> JsonElement): JsonObject =
        this[name]?.let { with(name, change(it)) } ?: this

    private fun JsonElement.each(change: (JsonObject) -> JsonObject) = JsonArray(jsonArray.map { change(it.jsonObject) })
}
