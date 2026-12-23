package com.example.androidapp.dashboard

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.androidapp.R
import java.io.Serializable
import java.util.Locale

// Authors: bbcares1 and Ryan
internal data class DailyTotals(
    val sleepHours: Double,
    val exerciseMinutes: Int,
    val calories: Int
) : Serializable

// Authors: bbcares1 and Ryan
internal data class Profile(
    val name: String = "",
    val heightCm: Double = 0.0,
    val weightKg: Double = 0.0,
    val goals: DailyTotals = DailyTotals(8.0, 30, 2000)
) : Serializable {
    val bmi get() = if (heightCm > 0) weightKg / (heightCm / 100) / (heightCm / 100) else 0.0
}

// Authors: bbcares1 and Ryan
internal enum class Metric(
    @get:StringRes val title: Int,
    val unit: String,
    @get:DrawableRes val icon: Int,
    @get:ColorRes val color: Int
) {
    Sleep(R.string.sleep, "h", R.drawable.ic_sleep, R.color.sleep),
    Exercise(R.string.exercise, "min", R.drawable.ic_exercise, R.color.exercise),
    Nutrition(R.string.nutrition, "kcal", R.drawable.ic_nutrition, R.color.nutrition);

    fun value(day: DailyTotals): Double = when (this) {
        Sleep -> day.sleepHours
        Exercise -> day.exerciseMinutes.toDouble()
        Nutrition -> day.calories.toDouble()
    }
}

internal fun Double.display(): String =
    String.format(Locale.ENGLISH, "%,.1f", this).removeSuffix(".0")
