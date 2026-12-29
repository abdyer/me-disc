package com.andydyer.medisc.platform

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.andydyer.medisc.MeDiscApplication
import com.andydyer.medisc.shared.AddCoursesResult
import java.util.Base64

/**
 * Adds the courses of a course file that adb sends. The README gives the command.
 *
 * The manifest permits only a sender with the DUMP permission. The adb shell has it, and a normal app cannot get it.
 */
class AddCoursesReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        // Base64, because the shell of the phone changes the quotes and the spaces of JSON.
        val text = runCatching { String(Base64.getDecoder().decode(intent.getStringExtra(COURSES)!!)) }.getOrElse {
            resultCode = Activity.RESULT_CANCELED
            resultData = "Nothing changed. The extra \"$COURSES\" is absent, or it is not Base64."
            return
        }
        val answer = goAsync()
        (context.applicationContext as MeDiscApplication).controller.run {
            try {
                val result = addCourses(text)
                answer.resultCode = if (result is AddCoursesResult.Added) Activity.RESULT_OK else Activity.RESULT_CANCELED
                answer.resultData = result.message()
            } finally {
                answer.finish()
            }
        }
    }

    private fun AddCoursesResult.message() = when (this) {
        is AddCoursesResult.Added -> "Added: ${names.joinToString()}"
        is AddCoursesResult.AlreadyInTheApp -> "Nothing changed. The app already has these IDs: ${ids.joinToString()}"
        is AddCoursesResult.NotACourseFile -> "Nothing changed. The course file is not correct: $reason"
        AddCoursesResult.UpdateTheAppFirst -> "Nothing changed. Update the app first."
        AddCoursesResult.NotDuringARound -> "Nothing changed. Finish the round first."
    }

    private companion object {
        const val ACTION = "com.andydyer.medisc.ADD_COURSES"
        const val COURSES = "courses"
    }
}
