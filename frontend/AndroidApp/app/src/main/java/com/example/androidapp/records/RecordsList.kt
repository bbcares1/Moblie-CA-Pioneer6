package com.example.androidapp.records

import android.content.Context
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
        val text: String
    ) : RecordItem
}

// Authors: Junie and f11620196-cell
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
    context.getString(
        R.string.hours_unit,
        (sleepHours ?: 0.0).display()
    ),
    false,
    this
)

/// Exercise uses the independent ExerciseRecord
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
    context.getString(
        R.string.kcal_unit,
        calories
    ),
    hasPhoto,
    this
)