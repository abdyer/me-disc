package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The course file: courses that come from outside the app, and that go beside the saved data. */
class AddCoursesTest {
    private val file = """
        {"format": "me-disc-courses", "formatVersion": 1, "courses": [
          {"id": "north", "name": "North Park", "holes": [
            {"id": "north-1", "name": "1",
             "tees": [{"id": "north-1-tee", "name": "Main", "pars": {"north-1-a": 3, "north-1-b": 4},
               "site": {"positions": [{"id": "north-1-tee-p", "lat": 38.001, "lng": -97.0, "source": "imported", "device": "phone", "timeMs": 0}],
                        "currentId": "north-1-tee-p"}}],
             "baskets": [{"id": "north-1-a", "name": "A"}, {"id": "north-1-b", "name": "B"}]}]}]}
    """

    @Test
    fun `new courses go beside the courses and rounds of the app`() = World().run {
        start()
        onPhone { inBasket(); finishRound() }
        val before = phone.view().data

        assertEquals(AddCoursesResult.Added(listOf("North Park")), phone.addCourses(file))

        val after = phone.view().data
        assertEquals(before.rounds, after.rounds)
        assertEquals(listOf("West Fork", "North Park"), after.courses.map { it.name })
        startAgain("north", basket = "B")
        assertEquals(4, phoneHole.par)
        restartPhone()
        assertEquals("North Park", phone.view().live!!.course.name)
    }

    @Test
    fun `the app refuses a course file during a round`() = World().run {
        start()
        assertEquals(AddCoursesResult.NotDuringARound, phone.addCourses(file))
        assertEquals(listOf("West Fork"), phone.view().data.courses.map { it.name })
    }

    @Test
    fun `the app refuses a newer course file, also if it cannot read the content`() = World().run {
        val newer = """{"format": "me-disc-courses", "formatVersion": 2, "layouts": []}"""
        assertEquals(AddCoursesResult.UpdateTheAppFirst, phone.addCourses(newer))
    }

    @Test
    fun `the same file two times adds the courses one time`() = World().run {
        phone.addCourses(file)
        assertEquals(AddCoursesResult.AlreadyInTheApp(listOf("north", "north-1", "north-1-tee", "north-1-a", "north-1-b", "north-1-tee-p")), phone.addCourses(file))
        assertEquals(1, phone.view().data.courses.size)
    }

    @Test
    fun `an ID of one hole of the app stops the full file`() = World().run {
        phone.addCourses(file)
        val other = file.replace("north", "south").replace("\"south-1\"", "\"north-1\"")
        assertEquals(AddCoursesResult.AlreadyInTheApp(listOf("north-1")), phone.addCourses(other))
        assertEquals(1, phone.view().data.courses.size)
    }

    @Test
    fun `the app refuses a damaged file, and changes nothing`() = World().run {
        fun refuses(text: String, reason: String) {
            val result = phone.addCourses(text) as AddCoursesResult.NotACourseFile
            assertTrue("${result.reason} | $reason", reason in result.reason)
            assertEquals(emptyList<Course>(), phone.view().data.courses)
        }
        fun refuses(old: String, new: String, reason: String) {
            assertTrue(old, old in file)
            refuses(file.replace(old, new), reason)
        }
        refuses("not a file", "JSON")
        refuses("{}", "format")
        refuses(phone.exportText(), "format")
        refuses("""{"format": "me-disc-courses", "formatVersion": 1, "courses": []}""", "no course")
        refuses("\"North Park\"", "\" \"", "no name")
        refuses("\"North Park\"", "\"North Park \"", "space")
        refuses("\"formatVersion\": 1", "\"formatVersion\": 0", "does not exist")
        refuses("\"site\"", "\"sight\"", "sight")
        refuses("\"north-1-b\": 4", "\"north-1-c\": 4", "one par")
        refuses(", \"north-1-b\": 4", "", "one par")
        refuses("\"north-1-b\": 4", "\"north-1-b\": 0", "less than 1")
        refuses("{\"id\": \"north-1-b\", \"name\": \"B\"}", "{\"id\": \"north-1-a\", \"name\": \"B\"}", "more than one time")
        refuses("\"name\": \"B\"", "\"name\": \"A\"", "same name")
        refuses("\"lat\": 38.001", "\"lat\": 138.001", "not on the earth")
        refuses("\"currentId\": \"north-1-tee-p\"", "\"currentId\": \"other\"", "wrong currentId")
        refuses("\"currentId\": \"north-1-tee-p\"", "\"currentId\": null", "wrong currentId")
        refuses("\"imported\"", "\"marked\"", "imported")
        refuses("\"name\": \"1\"", "\"name\": \"1\", \"hidden\": true", "no visible hole")
    }
}
