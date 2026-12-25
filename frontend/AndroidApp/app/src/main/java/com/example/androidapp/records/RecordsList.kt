package com.example.androidapp.records

import android.content.Context
import com.example.androidapp.R
import com.example.androidapp.dashboard.DailyTotals
import com.example.androidapp.dashboard.Metric
import com.example.androidapp.dashboard.display
import com.example.androidapp.meals.typeLabel
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
import kotlin.math.roundToInt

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

    data class Total(val metric: Metric, val date: String, val text: String) : RecordItem
}

// Authors: Junie
// Groups the chosen list by day.
internal fun buildRecordItems(
    context: Context,
    records: RecordsState.Loaded,
    filters: RecordFilters,
    goals: DailyTotals
): List<RecordItem> {
    fun shows(category: Category) = filters.category == category
    fun matches(vararg text: String?) =
        text.filterNotNull().joinToString(" ").contains(filters.keyword.trim(), ignoreCase = true)

    val sleep = records.sleep.filter {
        shows(Category.Sleep) && filters.includes(it.date) &&
            matches(context.getString(R.string.sleep_label), it.notes)
    }.groupBy { it.date.take(10) }
    val exercise = records.exercise.filter {
        shows(Category.Exercise) && filters.includes(it.date) &&
            matches(context.getString(R.string.exercise_label), it.activity, it.notes)
    }.groupBy { it.date.take(10) }
    val meals = records.meals.filter {
        shows(Category.Nutrition) && filters.includes(it.date) &&
            matches(context.getString(R.string.nutrition), it.name, it.typeLabel?.let(context::getString), it.notes)
    }.groupBy { it.date.take(10) }

    val days = (sleep.keys + exercise.keys + meals.keys).sorted()

    val showTotals = filters.keyword.isBlank()

    return buildList {
        for (day in if (filters.newestFirst) days.reversed() else days) {
            add(RecordItem.Day(day))
            sleep[day]?.let { rows ->
                rows.mapTo(this) { it.sleepEntry(context) }
                
            }
            exercise[day]?.let { rows ->
                rows.mapTo(this) { it.exerciseEntry(context) }
                
            }
            meals[day]?.let { rows ->
                rows.mapTo(this) { it.entry(context) }
              
            }
        }
    }
}

private fun WellnessRecord.sleepEntry(context: Context) = RecordItem.Entry(
    Metric.Sleep, id, context.getString(R.string.sleep_label), notes.orEmpty(),
    context.getString(R.string.hours_unit, (sleepHours ?: 0.0).display()), false, this
)

private fun WellnessRecord.exerciseEntry(context: Context) = RecordItem.Entry(
    Metric.Exercise, id, activity ?: context.getString(R.string.exercise_label), notes.orEmpty(),
    context.getString(R.string.minutes_unit, exerciseMinutes ?: 0), false, this
)

private fun Meal.entry(context: Context) = RecordItem.Entry(
    Metric.Nutrition, id, name,
    listOfNotNull(typeLabel?.let(context::getString), notes?.takeIf { it.isNotBlank() }).joinToString(" · "),
    context.getString(R.string.kcal_unit, calories), hasPhoto, this
)

private fun percent(value: Double, goal: Double) = if (goal > 0) (value / goal * 100).roundToInt() else 0

private fun sleepTotal(context: Context, day: String, rows: List<WellnessRecord>, goal: Double): RecordItem {
    val hours = rows.sumOf { it.sleepHours ?: 0.0 }
    return RecordItem.Total(
        Metric.Sleep, day,
        context.getString(R.string.daily_sleep_summary, hours.display(), goal.display(), percent(hours, goal))
    )
}

private fun exerciseTotal(context: Context, day: String, rows: List<WellnessRecord>, goal: Int): RecordItem {
    val minutes = rows.sumOf { it.exerciseMinutes ?: 0 }
    return RecordItem.Total(
        Metric.Exercise, day,
        context.getString(
            R.string.daily_exercise_summary, minutes, goal, percent(minutes.toDouble(), goal.toDouble())
        )
    )
}
