
package com.example.androidapp.repository

import com.google.gson.JsonObject

// Author: f11620196-cell
internal class DailyExerciseLimit : IllegalArgumentException()

// Author: f11620196-cell
internal fun JsonObject.checkExerciseLimit() {
    if (this["code"]?.asString == "daily_exercise_limit") {
        throw DailyExerciseLimit()
    }
}
