package com.andydyer.medisc.data

import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.Transaction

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
        putCourses(change.courses)
        putRounds(change.rounds)
        putHoles(change.holes)
        putValues(change.values)
    }
}

@Database(
    entities = [CourseRow::class, RoundRow::class, RoundHoleRow::class, ValueRow::class],
    version = 1,
)
abstract class MeDiscDatabase : RoomDatabase() {
    abstract fun dao(): MeDiscDao

    companion object {
        const val FILE = "me-disc.db"
    }
}
