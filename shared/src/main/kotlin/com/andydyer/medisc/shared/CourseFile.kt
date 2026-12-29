package com.andydyer.medisc.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

sealed interface AddCoursesResult {
    data class Added(val names: List<String>) : AddCoursesResult

    /** The app has these IDs. It possibly has the file already. */
    data class AlreadyInTheApp(val ids: List<String>) : AddCoursesResult
    data class NotACourseFile(val reason: String) : AddCoursesResult
    data object UpdateTheAppFirst : AddCoursesResult
    data object NotDuringARound : AddCoursesResult
}

/** Courses that a person or a program made outside the app. The file has no rounds. */
@Serializable
data class CourseFile(val format: String, val formatVersion: Int, val courses: List<Course>) {
    companion object {
        private const val FORMAT = "me-disc-courses"

        /** Increase this number when [Course] gets a different form, and add an upgrade for the older files. */
        private const val VERSION = 1

        /** An unknown JSON key is an error. Without this rule, the app would silently ignore a par or a position. */
        private val strictJson = Json(MeDiscJson) { ignoreUnknownKeys = false }

        /** Returns null if the file comes from a newer app. If the file is not correct, it throws an exception with the reason. */
        fun read(text: String): CourseFile? {
            val json = strictJson.parseToJsonElement(text).jsonObject
            require(json["format"]?.jsonPrimitive?.content == FORMAT) { "The format is not \"$FORMAT\"" }
            val version = json.getValue("formatVersion").jsonPrimitive.int
            require(version >= 1) { "The formatVersion $version does not exist" }
            if (version > VERSION) return null
            return strictJson.decodeFromJsonElement<CourseFile>(json).also { it.examine() }
        }

        private fun CourseFile.examine() {
            require(courses.isNotEmpty()) { "The file has no course" }
            val ids = courses.flatMap { it.allIds() }
            require(ids.none { it.isBlank() }) { "An ID is empty" }
            val repeated = ids.groupBy { it }.filterValues { it.size > 1 }.keys
            require(repeated.isEmpty()) { "The file uses an ID more than one time: $repeated" }
            courses.forEach { course ->
                course.name.examineName("Course ${course.id}")
                require(course.visibleHoles.isNotEmpty()) { "Course ${course.id} has no visible hole" }
                course.holes.forEach { it.examine() }
            }
        }

        private fun String.examineName(owner: String) {
            require(isNotBlank()) { "$owner has no name" }
            require(this == trim()) { "$owner has a name with a space at the start or the end" }
        }

        private fun Hole.examine() {
            name.examineName("Hole $id")
            listOf("tee" to tees.map { it.name }, "basket" to baskets.map { it.name }).forEach { (kind, names) ->
                require(names.isNotEmpty()) { "Hole $id has no $kind" }
                names.forEach { it.examineName("A $kind of hole $id") }
                require(names.toSet().size == names.size) { "Hole $id has two ${kind}s with the same name" }
            }
            val basketIds = baskets.mapTo(HashSet()) { it.id }
            tees.forEach { tee ->
                require(tee.pars.keys == basketIds) { "Tee ${tee.id} must have one par for each basket of the hole" }
                require(tee.pars.values.all { it >= 1 }) { "Tee ${tee.id} has a par less than 1" }
            }
            sites().forEach { site ->
                val positions = site.positions
                require(positions.all { it.source == Source.IMPORTED }) { "Hole $id has a position with a source that is not \"imported\"" }
                require(positions.all { it.lat in -90.0..90.0 && it.lng in -180.0..180.0 }) { "Hole $id has a position that is not on the earth" }
                require(if (positions.isEmpty()) site.currentId == null else positions.any { it.id == site.currentId }) {
                    "Hole $id has a site with a wrong currentId"
                }
            }
        }
    }
}

private fun Hole.sites() = tees.map { it.site } + baskets.map { it.site }

/** The IDs of the course, its holes, tees and baskets, and their positions. */
fun Course.allIds(): List<String> = listOf(id) + holes.flatMap { hole ->
    listOf(hole.id) + hole.tees.map { it.id } + hole.baskets.map { it.id } + hole.sites().flatMap { site -> site.positions.map { it.id } }
}
