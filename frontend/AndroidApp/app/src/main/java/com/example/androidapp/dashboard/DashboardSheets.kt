package com.example.androidapp.dashboard

import android.view.LayoutInflater
import android.widget.EditText
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.androidapp.R
import com.example.androidapp.databinding.RowHistoryBinding
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.databinding.SheetHistoryBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun SheetHistoryBinding.bindHistory(week: List<DailyTotals>, meals: Boolean) {
    val context = root.context
    val today = LocalDate.now()
    val formatter = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    title.setText(if (meals) R.string.meals else R.string.records)
    subtitle.setText(if (meals) R.string.calorie_totals else R.string.sleep_and_exercise)
    week.asReversed().forEachIndexed { index, day ->
        val row = RowHistoryBinding.inflate(LayoutInflater.from(context), rows, true)
        row.date.text = today.minusDays(index.toLong()).format(formatter)
        row.value.text = if (meals) {
            context.getString(R.string.metric_value, day.calories.toDouble().display(), "kcal")
        } else {
            context.getString(R.string.record_summary, day.sleepHours.display(), day.exerciseMinutes)
        }
    }
}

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
        heightCm.setText(profile.heightCm.display())
        weightKg.setText(profile.weightKg.display())
    }

    val initial = if (editProfile) profile.goals else totals
    sleepHours.setText(initial.sleepHours.display())
    exerciseMinutes.setText(String.format(Locale.ENGLISH, "%d", initial.exerciseMinutes))
    calories.setText(String.format(Locale.ENGLISH, "%d", initial.calories))

    fun readInputs(): Pair<Profile, DailyTotals>? {
        val minimum = if (editProfile) 1.0 else 0.0
        val hours = sleepHours.readNumber(if (editProfile) 0.1 else 0.0, 24.0, decimal = true)
        val minutes = exerciseMinutes.readNumber(minimum, 1440.0)
        val kcal = calories.readNumber(minimum, 99999.0)
        val name = firstName.text.toString().trim()
        val cm = if (editProfile) heightCm.readNumber(1.0, 300.0, decimal = true) else profile.heightCm
        val kg = if (editProfile) weightKg.readNumber(1.0, 999.0, decimal = true) else profile.weightKg
        firstName.error = if (editProfile && name.isEmpty()) root.context.getString(R.string.name_required) else null

        if (hours == null || minutes == null || kcal == null || cm == null || kg == null ||
            firstName.error != null) return null

        val values = DailyTotals(hours, minutes.toInt(), kcal.toInt())
        return if (editProfile) Profile(name, cm, kg, values) to totals else profile to values
    }

    listOf(firstName, heightCm, weightKg, sleepHours, exerciseMinutes, calories).forEach {
        it.doAfterTextChanged { save.isEnabled = readInputs() != null }
    }
    save.setOnClickListener {
        val (updatedProfile, updatedTotals) = readInputs() ?: return@setOnClickListener
        onSave(updatedProfile, updatedTotals)
    }
}

private fun EditText.readNumber(min: Double, max: Double, decimal: Boolean = false): Double? {
    val raw = text.toString().replace(',', '.')
    val value = if (decimal && raw.substringAfter('.', "").length <= 1) {
        raw.toDoubleOrNull()
    } else {
        raw.toIntOrNull()?.toDouble()
    }
    if (value == null || value !in min..max) {
        error = context.getString(R.string.invalid_range, min.display(), max.display())
        return null
    }
    error = null
    return value
}
