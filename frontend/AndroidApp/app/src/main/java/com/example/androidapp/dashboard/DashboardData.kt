package com.example.androidapp.dashboard

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.androidapp.R
import java.io.Serializable
import java.util.Locale

internal data class DailyTotals(
    val sleepHours: Double,
    val exerciseMinutes: Int,
    val calories: Int
) : Serializable

internal data class Profile(
    val name: String = "Alex",
    val heightCm: Double = 175.0,
    val weightKg: Double = 68.0,
    val goals: DailyTotals = DailyTotals(8.0, 30, 2000)
) : Serializable {
    val bmi get() = weightKg / (heightCm / 100) / (heightCm / 100)
}

// Sample daily totals, oldest first. The final entry is editable during this session.
internal val sampleWeek = listOf(
    DailyTotals(6.5, 25, 1850),
    DailyTotals(8.0, 45, 2150),
    DailyTotals(7.0, 20, 1720),
    DailyTotals(8.5, 60, 1940),
    DailyTotals(6.0, 15, 2080),
    DailyTotals(8.0, 35, 1870),
    DailyTotals(7.5, 42, 1450)
)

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
