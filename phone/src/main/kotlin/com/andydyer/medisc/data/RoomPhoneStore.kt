package com.andydyer.medisc.data

import com.andydyer.medisc.shared.AppData
import com.andydyer.medisc.shared.Change
import com.andydyer.medisc.shared.Course
import com.andydyer.medisc.shared.DeviceData
import com.andydyer.medisc.shared.HoleRecord
import com.andydyer.medisc.shared.MeDiscJson
import com.andydyer.medisc.shared.PhoneStore
import com.andydyer.medisc.shared.Round
import com.andydyer.medisc.shared.WatchCursor
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.FileOutputStream

/**
 * The data of the phone app in the database. Each function returns when the data is saved,
 * thus call them on a background thread.
 *
 * The safety copy is a file in [safetyDirectory], and the automatic backup does not contain it.
 * The database has the name of the valid file. A stop of the app thus never mixes the two copies.
 */
class RoomPhoneStore(private val dao: MeDiscDao, private val safetyDirectory: File) : PhoneStore {
    private val savedRounds = HashMap<String, Round>()
    private val coursePlaces = HashMap<String, Int>()
    private var safetyFileName: String? = null

    override fun load(): Pair<AppData, DeviceData> = runBlocking {
        val values = dao.values().associate { it.name to it.json }
        val holes = dao.holes().groupBy { it.roundId }
        val courses = dao.courses().map { row ->
            coursePlaces[row.id] = row.place
            MeDiscJson.decodeFromString<Course>(row.json)
        }
        val rounds = dao.rounds().map { row ->
            val records = holes[row.id].orEmpty().map { MeDiscJson.decodeFromString<HoleRecord>(it.json) }
            Round(row.id, row.courseId, row.startedAtMs, row.finishedAtMs, records)
        }
        rounds.associateByTo(savedRounds) { it.id }
        safetyFileName = values[SAFETY_FILE]
        val cursor = values[WATCH]?.let { MeDiscJson.decodeFromString<WatchCursor>(it) } ?: WatchCursor()
        val device = values[DEVICE]?.let { MeDiscJson.decodeFromString<DeviceData>(it) } ?: DeviceData()
        AppData(courses, rounds, cursor) to device
    }

    override fun save(change: Change) {
        val rows = RowChange(
            courses = change.courses.map(::row),
            rounds = change.rounds.map(::row),
            holes = change.rounds.flatMap { round -> holeRows(round, savedRounds[round.id]) },
            values = listOfNotNull(change.watch?.let(::row), change.device?.let(::row)),
            deletedRoundIds = change.deletedRoundIds,
            deletedCourseIds = change.deletedCourseIds,
        )
        if (rows == RowChange()) return
        runBlocking { dao.apply(rows) }
        change.rounds.associateByTo(savedRounds) { it.id }
        savedRounds.keys.removeAll(change.deletedRoundIds.toSet())
        // A course that comes back goes to the end of the list.
        coursePlaces.keys.removeAll(change.deletedCourseIds.toSet())
    }

    override fun replaceAll(data: AppData, device: DeviceData, safetyCopy: String?) {
        val file = safetyCopy?.let(::writeSafetyFile)
        coursePlaces.clear()
        val rows = RowChange(
            courses = data.courses.map(::row),
            rounds = data.rounds.map(::row),
            holes = data.rounds.flatMap { holeRows(it, null) },
            values = listOfNotNull(row(data.watch), row(device), file?.let { ValueRow(SAFETY_FILE, it.name) }),
            deleteAllFirst = true,
        )
        runBlocking { dao.apply(rows) }
        savedRounds.clear()
        data.rounds.associateByTo(savedRounds) { it.id }
        if (file != null) {
            safetyFileName = file.name
            safetyDirectory.listFiles().orEmpty().filter { it != file }.forEach { it.delete() }
        }
    }

    override fun safetyCopy(): String? =
        safetyFileName?.let { File(safetyDirectory, it) }?.takeIf { it.exists() }?.readText()

    private fun writeSafetyFile(text: String): File {
        safetyDirectory.mkdirs()
        val file = File(safetyDirectory, "safety-copy-${System.nanoTime()}.json")
        FileOutputStream(file).use {
            it.write(text.toByteArray())
            it.fd.sync()
        }
        return file
    }

    private fun row(course: Course) = CourseRow(
        id = course.id,
        place = coursePlaces.getOrPut(course.id) { (coursePlaces.values.maxOrNull() ?: 0) + 1 },
        json = MeDiscJson.encodeToString(course),
    )

    private fun row(round: Round) = RoundRow(round.id, round.courseId, round.startedAtMs, round.finishedAtMs)

    private fun holeRows(round: Round, saved: Round?) = round.holes.mapIndexedNotNull { place, hole ->
        if (saved?.holes?.getOrNull(place) === hole) null else RoundHoleRow(round.id, place, MeDiscJson.encodeToString(hole))
    }

    private fun row(cursor: WatchCursor) = ValueRow(WATCH, MeDiscJson.encodeToString(cursor))

    private fun row(device: DeviceData) = ValueRow(DEVICE, MeDiscJson.encodeToString(device))

    companion object {
        private const val WATCH = "watch"
        const val DEVICE = "device"
        private const val SAFETY_FILE = "safetyCopy"
    }
}
