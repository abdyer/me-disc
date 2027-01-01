package com.andydyer.medisc.shared

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The position of the phone in the numbered items of the watch. */
@Serializable
data class WatchCursor(val stream: Long = 0, val confirmed: Long = 0)

/** All rounds and courses. The export file and the automatic backup contain this data. */
@Serializable
data class AppData(
    val courses: List<Course> = emptyList(),
    val rounds: List<Round> = emptyList(),
    val watch: WatchCursor = WatchCursor(),
) {
    val isEmpty get() = courses.isEmpty() && rounds.isEmpty()
    val live: Round? get() = rounds.firstOrNull { !it.finished }

    /** The finished rounds, with the newest round first. */
    val finished: List<Round> get() = rounds.filter { it.finished }.sortedByDescending { it.startedAtMs }

    fun course(id: String): Course = courses.first { it.id == id }

    fun hasRounds(courseId: String) = rounds.any { it.courseId == courseId }

    fun state(round: Round) = RoundState(course(round.courseId), round)

    fun state(roundId: String): RoundState? = rounds.firstOrNull { it.id == roundId }?.let(::state)

    fun with(state: RoundState) = copy(
        courses = courses.map { if (it.id == state.course.id) state.course else it },
        rounds = rounds.map { if (it.id == state.round.id) state.round else it },
    )
}

/** The data of this phone. It is not in the export file. */
@Serializable
data class DeviceData(
    val holeId: String? = null,
    val lastExportMs: Long? = null,
    /** The number of rounds without an export when the player tapped "Not now". */
    val reminderClosedAt: Int = 0,
    val messages: List<SavedMessage> = emptyList(),
    /** The actions of the watch for a round that is not in the app. */
    val held: List<WatchItem> = emptyList(),
)

/** A message that stays until the player closes it. */
@Serializable
sealed interface SavedMessage {
    @Serializable @SerialName("late")
    data class LateThrows(val roundId: String, val throws: Int, val holeIds: List<String>) : SavedMessage

    @Serializable @SerialName("bothMarked")
    data class BothMarked(val site: SiteKind, val holeName: String) : SavedMessage
}

/** One set of changes. The store must save all of it, or nothing. */
data class Change(
    val courses: List<Course> = emptyList(),
    val rounds: List<Round> = emptyList(),
    val deletedRoundIds: List<String> = emptyList(),
    val deletedCourseIds: List<String> = emptyList(),
    val watch: WatchCursor? = null,
    val device: DeviceData? = null,
)

interface PhoneStore {
    fun load(): Pair<AppData, DeviceData>

    /** The data must be safe when this function returns. */
    fun save(change: Change)

    /**
     * Replaces all data. If [safetyCopy] is not null, it replaces the old safety copy.
     * The store must do both changes, or none.
     */
    fun replaceAll(data: AppData, device: DeviceData, safetyCopy: String?)

    /** The text of the one safety copy, in the format of the export file. */
    fun safetyCopy(): String?
}
