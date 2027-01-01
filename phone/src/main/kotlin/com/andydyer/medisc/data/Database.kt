package com.andydyer.medisc.data

import android.content.Context
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.Transaction
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.andydyer.medisc.shared.MeDiscJson
import com.andydyer.medisc.shared.UpgradeTo2
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Each row keeps its content as JSON, in the same format as the export file.
 * If the format changes, increase the version here and in Export, and add an upgrade for both.
 */
@Entity(tableName = "course")
data class CourseRow(@PrimaryKey val id: String, val place: Int, val json: String)

@Entity(tableName = "round")
data class RoundRow(
    @PrimaryKey val id: String,
    val courseId: String,
    val startedAtMs: Long,
    val finishedAtMs: Long?,
)

/** A tap changes only one hole, thus each hole has its own row. */
@Entity(tableName = "round_hole", primaryKeys = ["roundId", "place"])
data class RoundHoleRow(val roundId: String, val place: Int, val json: String)

@Entity(tableName = "app_value")
data class ValueRow(@PrimaryKey val name: String, val json: String)

data class RowChange(
    val courses: List<CourseRow> = emptyList(),
    val rounds: List<RoundRow> = emptyList(),
    val holes: List<RoundHoleRow> = emptyList(),
    val values: List<ValueRow> = emptyList(),
    val deletedRoundIds: List<String> = emptyList(),
    val deletedCourseIds: List<String> = emptyList(),
    val deleteAllFirst: Boolean = false,
)

@Dao
interface MeDiscDao {
    @Query("SELECT * FROM course ORDER BY place")
    suspend fun courses(): List<CourseRow>

    @Query("SELECT * FROM round ORDER BY startedAtMs")
    suspend fun rounds(): List<RoundRow>

    @Query("SELECT * FROM round_hole ORDER BY roundId, place")
    suspend fun holes(): List<RoundHoleRow>

    @Query("SELECT * FROM app_value")
    suspend fun values(): List<ValueRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putCourses(rows: List<CourseRow>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putRounds(rows: List<RoundRow>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHoles(rows: List<RoundHoleRow>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putValues(rows: List<ValueRow>)

    @Query("DELETE FROM round WHERE id IN (:ids)")
    suspend fun deleteRounds(ids: List<String>)

    @Query("DELETE FROM round_hole WHERE roundId IN (:ids)")
    suspend fun deleteHoles(ids: List<String>)

    @Query("DELETE FROM course WHERE id IN (:ids)")
    suspend fun deleteCourses(ids: List<String>)

    @Query("DELETE FROM course")
    suspend fun deleteAllCourses()

    @Query("DELETE FROM round")
    suspend fun deleteAllRounds()

    @Query("DELETE FROM round_hole")
    suspend fun deleteAllHoles()

    /** Saves all of the change, or nothing. */
    @Transaction
    suspend fun apply(change: RowChange) {
        if (change.deleteAllFirst) {
            deleteAllCourses()
            deleteAllRounds()
            deleteAllHoles()
        }
        if (change.deletedRoundIds.isNotEmpty()) {
            deleteRounds(change.deletedRoundIds)
            deleteHoles(change.deletedRoundIds)
        }
        if (change.deletedCourseIds.isNotEmpty()) deleteCourses(change.deletedCourseIds)
        putCourses(change.courses)
        putRounds(change.rounds)
        putHoles(change.holes)
        putValues(change.values)
    }
}

@Database(
    entities = [CourseRow::class, RoundRow::class, RoundHoleRow::class, ValueRow::class],
    version = 2,
)
abstract class MeDiscDatabase : RoomDatabase() {
    abstract fun dao(): MeDiscDao

    companion object {
        const val FILE = "me-disc.db"

        fun open(context: Context, name: String = FILE): MeDiscDatabase =
            Room.databaseBuilder<MeDiscDatabase>(context, name)
                .setDriver(BundledSQLiteDriver())
                .addMigrations(TO_FORMAT_2)
                .build()

        /** The tables stay the same. Only the content of the JSON changes. */
        private val TO_FORMAT_2 = Migration(1, 2) { connection ->
            connection.changeJson("course", UpgradeTo2::course)
            connection.changeJson("round_hole", UpgradeTo2::record)
            connection.changeJson("app_value", UpgradeTo2::device, where = "WHERE name = '${RoomPhoneStore.DEVICE}'")
        }

        private fun SQLiteConnection.changeJson(table: String, change: (JsonObject) -> JsonObject, where: String = "") {
            val rows = prepare("SELECT rowid, json FROM $table $where").use { row ->
                buildList { while (row.step()) add(row.getLong(0) to row.getText(1)) }
            }
            prepare("UPDATE $table SET json = ? WHERE rowid = ?").use { update ->
                for ((id, json) in rows) {
                    update.bindText(1, change(MeDiscJson.parseToJsonElement(json).jsonObject).toString())
                    update.bindLong(2, id)
                    update.step()
                    update.reset()
                }
            }
        }
    }
}
