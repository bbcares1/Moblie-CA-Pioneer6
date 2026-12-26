package com.example.androidapp.dashboard

import android.view.LayoutInflater
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.androidapp.R
import com.example.androidapp.databinding.RowHistoryBinding
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.databinding.SheetHistoryBinding
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.model.Meal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt
import com.example.androidapp.model.ExerciseRecord

// History: f11620196-cell, profile and daily editor: bbcares1
// Retrieve Sleep and Exercise records

internal fun SheetHistoryBinding.bindRecordHistory(
    records: List<WellnessRecord>,
    exercises: List<ExerciseRecord>,
    sleepGoal: Double,
    exerciseGoal: Int,
    newestFirst: Boolean = true,
    onEditSleep: (WellnessRecord) -> Unit,
    onEditExercise: (ExerciseRecord) -> Unit
) {
    val context = root.context

    val formatter = DateTimeFormatter.ofPattern(
        "EEE, d MMM yyyy",
        Locale.ENGLISH
    )

    rows.removeAllViews()

    // Only Sleep records from the old Records table
    val sleepRecords = records.filter {
        it.sleepHours != null
    }

    // Group Sleep and Exercise by date
    val allDates = (
            sleepRecords.map { it.date.take(10) } +
                    exercises.map { it.date.take(10) }
            ).distinct()

    val sortedDates = if (newestFirst) {
        allDates.sortedDescending()
    } else {
        allDates.sorted()
    }

    if (sortedDates.isEmpty()) {
        val emptyText = TextView(context).apply {
            setText(R.string.no_records_found)
            textSize = 16f
            setPadding(12, 24, 12, 24)
        }
        rows.addView(emptyText)
        return
    }

    sortedDates.forEach { dateString ->

        val dailySleepRecords = sleepRecords.filter {
            it.date.take(10) == dateString
        }

        val dailyExercises = exercises.filter {
            it.date.take(10) == dateString
        }

        val date = runCatching {
            LocalDate.parse(dateString).format(formatter)
        }.getOrDefault(dateString)

        val dateText = TextView(context).apply {
            text = date
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 16, 0, 8)
        }

        rows.addView(dateText)

        // Display Sleep records
        dailySleepRecords.forEach { record ->

            val row = RowHistoryBinding.inflate(
                LayoutInflater.from(context),
                rows,
                true
            )

            row.root.setOnClickListener {
                onEditSleep(record)
            }

            row.details.setText(R.string.sleep_label)
            row.details.setTextColor(
                context.getColor(R.color.sleep)
            )

            row.value.text = context.getString(
                R.string.hours_unit,
                record.sleepHours.toString()
            )

            row.date.text = record.notes.orEmpty()
        }

        // Display Exercise records
        dailyExercises.forEach { record ->

            val row = RowHistoryBinding.inflate(
                LayoutInflater.from(context),
                rows,
                true
            )

            row.root.setOnClickListener {
                onEditExercise(record)
            }

            row.details.setText(R.string.exercise_label)
            row.details.setTextColor(
                context.getColor(R.color.exercise)
            )

            row.value.text = context.getString(
                R.string.minutes_unit,
                record.exerciseMinutes
            )

            row.date.text = listOfNotNull(
                record.activity,
                record.notes?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
        }

        // Daily Sleep Summary
        if (dailySleepRecords.isNotEmpty()) {

            val dailySleep = dailySleepRecords.sumOf {
                it.sleepHours ?: 0.0
            }

            val sleepProgress = if (sleepGoal > 0) {
                dailySleep / sleepGoal * 100
            } else {
                0.0
            }

            val sleepSummary = TextView(context).apply {
                text = context.getString(
                    R.string.daily_sleep_summary,
                    dailySleep.display(),
                    sleepGoal.display(),
                    sleepProgress.roundToInt()
                )

                textSize = 14f
                setPadding(0, 8, 0, 12)
                setTextColor(context.getColor(R.color.sleep))
            }

            rows.addView(sleepSummary)
        }

        // Daily Exercise Summary
        if (dailyExercises.isNotEmpty()) {

            val dailyExercise = dailyExercises.sumOf {
                it.exerciseMinutes
            }

            val exerciseProgress = if (exerciseGoal > 0) {
                dailyExercise.toDouble() / exerciseGoal * 100
            } else {
                0.0
            }

            val exerciseSummary = TextView(context).apply {
                text = context.getString(
                    R.string.daily_exercise_summary,
                    dailyExercise,
                    exerciseGoal,
                    exerciseProgress.roundToInt()
                )

                textSize = 14f
                setPadding(0, 8, 0, 12)
                setTextColor(context.getColor(R.color.exercise))
            }

            rows.addView(exerciseSummary)
        }
    }
}


internal fun SheetHistoryBinding.bindExerciseHistory(
    records: List<ExerciseRecord>,
    newestFirst: Boolean = true,
    onEdit: (ExerciseRecord) -> Unit
) {
    val context = root.context

    val formatter = DateTimeFormatter.ofPattern(
        "EEE, d MMM yyyy",
        Locale.ENGLISH
    )

    rows.removeAllViews()

    val sortedRecords = if (newestFirst) {
        records.sortedByDescending { it.date }
    } else {
        records.sortedBy { it.date }
    }

    if (sortedRecords.isEmpty()) {
        val emptyText = TextView(context).apply {
            setText(R.string.no_records_found)
            textSize = 16f
            setPadding(12, 24, 12, 24)
        }

        rows.addView(emptyText)
        return
    }

    val groupedRecords = sortedRecords.groupBy {
        it.date.take(10)
    }

    groupedRecords.forEach { (dateString, dailyRecords) ->

        val date = runCatching {
            LocalDate.parse(dateString).format(formatter)
        }.getOrDefault(dateString)

        val dateText = TextView(context).apply {
            text = date
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 16, 0, 8)
        }

        rows.addView(dateText)

        dailyRecords.forEach { record ->

            val row = RowHistoryBinding.inflate(
                LayoutInflater.from(context),
                rows,
                true
            )

            row.root.setOnClickListener {
                onEdit(record)
            }

            row.details.setText(R.string.exercise_label)

            row.details.setTextColor(
                context.getColor(R.color.exercise)
            )

            row.value.text = context.getString(
                R.string.minutes_unit,
                record.exerciseMinutes
            )

            row.date.text = listOfNotNull(
                record.activity,
                record.notes?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
        }

        val dailyExercise = dailyRecords.sumOf {
            it.exerciseMinutes
        }

        val summary = TextView(context).apply {
            text = "Daily Exercise: $dailyExercise minutes"
            textSize = 14f
            setPadding(0, 8, 0, 12)
            setTextColor(context.getColor(R.color.exercise))
        }

        rows.addView(summary)
    }
}



// Retrieve Nutrition records
internal fun SheetHistoryBinding.bindMealHistory(
    meals: List<Meal>,
    dailyGoal: Int,
    newestFirst: Boolean = true,
    showDailyTotal: Boolean = true,
    onEdit: (Meal) -> Unit
) {
    val context = root.context

    val formatter = DateTimeFormatter.ofPattern(
        "EEE, d MMM yyyy",
        Locale.ENGLISH
    )

    rows.removeAllViews()

    val sortedMeals = if (newestFirst) {
        meals.sortedByDescending { it.date }
    } else {
        meals.sortedBy { it.date }
    }

    if (sortedMeals.isEmpty()) {
        val emptyText = TextView(context).apply {
            setText(R.string.no_records_found)
            textSize = 16f
            setPadding(12, 24, 12, 24)
        }

        rows.addView(emptyText)
        return
    }

    // Group meals by date
    val groupedMeals = sortedMeals.groupBy {
        it.date.take(10)
    }

    val sortedDates = if (newestFirst) {
        groupedMeals.keys.sortedDescending()
    } else {
        groupedMeals.keys.sorted()
    }

    sortedDates.forEach { dateString ->

        val dailyMeals = groupedMeals[dateString] ?: emptyList()

        val date = runCatching {
            LocalDate.parse(dateString).format(formatter)
        }.getOrDefault(dateString)

        // Calculate daily calories
        val dailyTotal = dailyMeals.sumOf {
            it.calories
        }

        val dateText = TextView(context).apply {
            text = date
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 16, 0, 8)
        }

        rows.addView(dateText)

        // Display individual meals
        dailyMeals.forEach { meal ->

            val row = RowHistoryBinding.inflate(
                LayoutInflater.from(context),
                rows,
                true
            )

            row.root.setOnClickListener { onEdit(meal) }
            row.details.text = meal.name

            row.details.setTextColor(
                context.getColor(R.color.nutrition)
            )

            row.value.text = context.getString(
                R.string.kcal_unit,
                meal.calories
            )

            row.date.isVisible = false
        }

        // Display daily total and goal
        if (showDailyTotal) {

            val totalText = TextView(context).apply {
                text = context.getString(
                    R.string.daily_total,
                    dailyTotal
                )

                textSize = 16f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 12, 0, 4)
            }

            rows.addView(totalText)

            val goalText = TextView(context).apply {
                text = context.getString(
                    R.string.daily_goal,
                    dailyGoal
                )

                textSize = 14f
                setPadding(0, 4, 0, 4)
            }

            rows.addView(goalText)

            if (dailyGoal > 0) {

                val percentage = (
                        dailyTotal.toDouble() / dailyGoal * 100
                        ).roundToInt()

                val statusText = TextView(context).apply {

                    text = when {
                        dailyTotal < dailyGoal -> {
                            context.getString(
                                R.string.goal_progress,
                                percentage
                            )
                        }

                        dailyTotal == dailyGoal -> {
                            context.getString(
                                R.string.goal_reached,
                                100
                            )
                        }

                        else -> {
                            context.getString(
                                R.string.goal_exceeded,
                                percentage
                            )
                        }
                    }

                    textSize = 14f

                    setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                    )

                    setPadding(0, 4, 0, 4)

                    setTextColor(
                        context.getColor(R.color.nutrition)
                    )
                }

                rows.addView(statusText)

                if (dailyTotal < dailyGoal) {

                    val remainingText = TextView(context).apply {
                        text = context.getString(
                            R.string.remaining_calories,
                            dailyGoal - dailyTotal
                        )

                        textSize = 14f
                        setPadding(0, 4, 0, 12)
                    }

                    rows.addView(remainingText)

                } else if (dailyTotal > dailyGoal) {

                    val exceededText = TextView(context).apply {
                        text = context.getString(
                            R.string.exceeded_calories,
                            dailyTotal - dailyGoal
                        )

                        textSize = 14f
                        setPadding(0, 4, 0, 12)
                    }

                    rows.addView(exceededText)
                }
            }
        }
    }
}


// Original Dashboard editor binding
internal fun SheetEditorBinding.bindEditor(
    profile: Profile,
    totals: DailyTotals,
    editProfile: Boolean,
    onSave: (Profile, DailyTotals) -> Unit
) {
    profileFields.isVisible = editProfile
    hint.isVisible = !editProfile

    if (editProfile) {
        title.setText(R.string.your_profile)
        save.setText(R.string.save_profile)

        firstName.setText(profile.name)
        heightCm.setText(profile.heightCm.takeIf { it > 0 }?.display())
        weightKg.setText(profile.weightKg.takeIf { it > 0 }?.display())
    }

    val initial = if (editProfile) {
        profile.goals
    } else {
        totals
    }

    sleepHours.setText(initial.sleepHours.display())

    exerciseMinutes.setText(
        String.format(
            Locale.ENGLISH,
            "%d",
            initial.exerciseMinutes
        )
    )

    calories.setText(
        String.format(
            Locale.ENGLISH,
            "%d",
            initial.calories
        )
    )

    fun readInputs(): Pair<Profile, DailyTotals>? {

        val minimum = if (editProfile) 1.0 else 0.0

        val hours = sleepHours.readNumber(
            if (editProfile) 0.1 else 0.0,
            24.0,
            decimal = true
        )

        val minutes = exerciseMinutes.readNumber(
            minimum,
            1440.0
        )

        val kcal = calories.readNumber(
            minimum,
            99999.0
        )

        val name = firstName.text.toString().trim()

        val cm = if (editProfile) {
            heightCm.readNumber(
                1.0,
                300.0,
                decimal = true
            )
        } else {
            profile.heightCm
        }

        val kg = if (editProfile) {
            weightKg.readNumber(
                1.0,
                999.0,
                decimal = true
            )
        } else {
            profile.weightKg
        }

        firstName.error =
            if (editProfile && name.isEmpty()) {
                root.context.getString(R.string.name_required)
            } else {
                null
            }

        if (
            hours == null ||
            minutes == null ||
            kcal == null ||
            cm == null ||
            kg == null ||
            firstName.error != null
        ) {
            return null
        }

        val values = DailyTotals(
            hours,
            minutes.toInt(),
            kcal.toInt()
        )

        return if (editProfile) {
            Profile(name, cm, kg, values) to totals
        } else {
            profile to values
        }
    }

    listOf(
        firstName,
        heightCm,
        weightKg,
        sleepHours,
        exerciseMinutes,
        calories
    ).forEach { editText ->

        editText.doAfterTextChanged {
            save.isEnabled = readInputs() != null
        }
    }

    save.setOnClickListener {

        val (updatedProfile, updatedTotals) =
            readInputs() ?: return@setOnClickListener

        onSave(updatedProfile, updatedTotals)
    }
}


// Read and validate numeric input
private fun EditText.readNumber(
    min: Double,
    max: Double,
    decimal: Boolean = false
): Double? {

    val raw = text.toString().replace(',', '.')

    val value = if (
        decimal &&
        raw.substringAfter('.', "").length <= 1
    ) {
        raw.toDoubleOrNull()
    } else {
        raw.toIntOrNull()?.toDouble()
    }

    if (value == null || value !in min..max) {
        error = context.getString(
            R.string.invalid_range,
            min.display(),
            max.display()
        )

        return null
    }

    error = null

    return value
}
