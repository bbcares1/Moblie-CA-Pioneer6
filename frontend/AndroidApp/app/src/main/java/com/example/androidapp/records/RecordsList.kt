package com.example.androidapp.records

import android.content.Context
import kotlin.math.roundToInt
import java.time.LocalDate
import com.example.androidapp.R
import com.example.androidapp.dashboard.DailyTotals
import com.example.androidapp.dashboard.Metric
import com.example.androidapp.dashboard.display
import com.example.androidapp.meals.displayName
import com.example.androidapp.meals.typeLabel
import com.example.androidapp.model.ExerciseRecord
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord

// Author: Junie
internal sealed interface RecordItem {
    data class Day(val date: String) : RecordItem

    data class Entry(
        val metric: Metric,
        val id: Int,
        val title: String,
        val details: String,
        val amount: String,
        val hasPhoto: Boolean,
        val open: Any
    ) : RecordItem

    data class Total(
        val metric: Metric,
        val date: String,
        val text: String,
        val goal: String,
        val progress: Int
    ) : RecordItem
}

// Authors: Junie, f11620196-cell and Imran
// Groups the chosen list by day.
internal fun buildRecordItems(
    context: Context,
    records: RecordsState.Loaded,
    filters: RecordFilters,
    goals: DailyTotals
): List<RecordItem> {

    fun shows(category: Category) = filters.category == category

    fun matches(vararg text: String?) =
        text.filterNotNull()
            .joinToString(" ")
            .contains(
                filters.keyword.trim(),
                ignoreCase = true
            )

    val sleep = records.sleep.filter {
        shows(Category.Sleep) &&
                filters.includes(it.date) &&
                matches(
                    context.getString(R.string.sleep_label),
                    it.notes
                )
    }.groupBy { it.date.take(10) }

    val exercise = records.exercise.filter {
        shows(Category.Exercise) &&
                filters.includes(it.date) &&
                matches(
                    context.getString(R.string.exercise_label),
                    it.activity,
                    it.notes
                )
    }.groupBy { it.date.take(10) }

    val meals = records.meals.filter {
        shows(Category.Nutrition) &&
                filters.includes(it.date) &&
                matches(
                    context.getString(R.string.nutrition),
                    it.name,
                    it.typeLabel?.let(context::getString),
                    it.notes
                )
    }.groupBy { it.date.take(10) }

    val days = (
            sleep.keys + exercise.keys + meals.keys
            ).sorted()

    return buildList {

        for (day in if (filters.newestFirst) days.reversed() else days) {

            add(RecordItem.Day(day))
            if (day == LocalDate.now().toString()) {
                val metric = when (filters.category) {
                    Category.Sleep -> Metric.Sleep
                    Category.Exercise -> Metric.Exercise
                    Category.Nutrition -> Metric.Nutrition
                }
                val total = when (metric) {
                    Metric.Sleep -> sleep[day].orEmpty().sumOf { it.sleepHours ?: 0.0 }
                    Metric.Exercise -> exercise[day].orEmpty().sumOf { it.exerciseMinutes.toDouble() }
                    Metric.Nutrition -> meals[day].orEmpty().sumOf { it.calories.toDouble() }
                }
                val target = metric.value(goals)
                val label = if (metric == Metric.Nutrition) R.string.metric_target else R.string.metric_goal
                add(RecordItem.Total(metric, day, metric.formatAmount(context, total),
                    context.getString(label, target.display(), metric.unit),
                    (100 * total / target).roundToInt().coerceIn(0, 100)))
            }

            sleep[day]?.let { rows ->
                rows.mapTo(this) {
                    it.sleepEntry(context)
                }
            }

            exercise[day]?.let { rows ->
                rows.mapTo(this) {
                    it.exerciseEntry(context)
                }
            }

            meals[day]?.let { rows ->
                rows.mapTo(this) {
                    it.entry(context)
                }
            }
        }
    }
}

// Sleep uses WellnessRecord
private fun WellnessRecord.sleepEntry(
    context: Context
) = RecordItem.Entry(
    Metric.Sleep,
    id,
    context.getString(R.string.sleep_label),
    notes.orEmpty(),
    Metric.Sleep.formatAmount(context, sleepHours ?: 0.0),
    false,
    this
)

// Exercise uses the independent ExerciseRecord
// Author: f11620196-cell
private fun ExerciseRecord.exerciseEntry(
    context: Context
) = RecordItem.Entry(
    Metric.Exercise,
    id,
    activity ?: context.getString(R.string.exercise_label),
    notes.orEmpty(),
    context.getString(
        R.string.minutes_unit,
        exerciseMinutes
    ),
    false,
    this
)

// Nutrition uses Meal
private fun Meal.entry(
    context: Context
) = RecordItem.Entry(
    Metric.Nutrition,
    id,
    displayName(context),
    listOfNotNull(
        typeLabel?.takeIf { !name.isNullOrBlank() }?.let(context::getString),
        notes?.takeIf { it.isNotBlank() }
    ).joinToString(" · "),
    Metric.Nutrition.formatAmount(context, calories.toDouble()),
    hasPhoto,
    this
)

// Author: Imran
internal fun Metric.formatAmount(context: Context, value: Double): String {
    if (this != Metric.Sleep) return context.getString(R.string.metric_value, value.display(), unit)
    val minutes = (value * 60).roundToInt()
    return when {
        minutes % 60 == 0 -> context.getString(R.string.hours_unit, (minutes / 60).toString())
        minutes < 60 -> context.getString(R.string.elapsed_minutes, minutes)
        else -> context.getString(R.string.elapsed, minutes / 60, minutes % 60)
    }
}

// Authors: Junie, Jia, f11620196-cell and Imran
internal fun RecordsState.Loaded.entriesOn(context: Context, date: LocalDate): List<RecordItem.Entry> {
    val day = date.toString()
    return meals.filter { it.date.take(10) == day }.map { it.entry(context) } +
        exercise.filter { it.date.take(10) == day }.map { it.exerciseEntry(context) } +
        sleep.filter { it.date.take(10) == day }.map { it.sleepEntry(context) }
}
