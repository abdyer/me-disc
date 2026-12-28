package com.andydyer.medisc.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class ExportFile(
    val format: String,
    val formatVersion: Int,
    val exportedAtMs: Long,
    val data: AppData,
)

sealed interface ReadResult {
    data class Ok(val file: ExportFile) : ReadResult

    /** The file comes from a newer app. The message is "Update the app first". */
    data object Newer : ReadResult
    data object NotAnExport : ReadResult
}

/** The format of the export file. An app reads its own version and all older versions. */
object Export {
    private const val FORMAT = "me-disc"

    /** Increase this number when the saved data gets a different form, and add an upgrade. */
    const val VERSION = 2

    /** The upgrade from version n to n + 1 has the key n. The database uses the same upgrades. */
    private val upgrades: Map<Int, (JsonObject) -> JsonObject> = mapOf(
        1 to { file -> JsonObject(file + ("data" to UpgradeTo2.appData(file.getValue("data").jsonObject))) },
    )

    fun write(data: AppData, nowMs: Long): String =
        MeDiscJson.encodeToString(ExportFile(FORMAT, VERSION, nowMs, data))

    fun read(text: String): ReadResult = runCatching {
        var json = MeDiscJson.parseToJsonElement(text).jsonObject
        if (json["format"]?.jsonPrimitive?.content != FORMAT) return ReadResult.NotAnExport
        val version = json.getValue("formatVersion").jsonPrimitive.int
        if (version > VERSION) return ReadResult.Newer
        for (step in version until VERSION) json = upgrades.getValue(step)(json)
        val file = MeDiscJson.decodeFromJsonElement<ExportFile>(json)
        if (file.data.isConsistent()) ReadResult.Ok(file) else ReadResult.NotAnExport
    }.getOrDefault(ReadResult.NotAnExport)

    /** A file that a person changed can refer to absent data. The app must not import it. */
    private fun AppData.isConsistent(): Boolean {
        if (rounds.count { !it.finished } > 1) return false
        val courseById = courses.associateBy { it.id }
        return courses.all { course -> course.holes.all { it.tees.isNotEmpty() && it.baskets.isNotEmpty() } } && rounds.all { round ->
            val holes = courseById[round.courseId]?.holes?.associateBy { it.id } ?: return false
            round.holes.isNotEmpty() && round.holes.all { record ->
                val hole = holes[record.holeId] ?: return false
                listOf(record.setup, record.play.setup).all { setup ->
                    hole.tees.any { it.id == setup.teeId } && hole.baskets.any { it.id == setup.basketId }
                }
            }
        }
    }
}
