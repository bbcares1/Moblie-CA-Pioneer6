package com.example.androidapp.dashboard

import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import com.example.androidapp.R
import com.example.androidapp.databinding.SheetEditorBinding

// Authors: bbcares1, Junie, Jia, Tai Yu Ko and Imran
internal fun SheetEditorBinding.bindProfileEditor(
    draft: ProfileEditorDraft,
    onDraftChanged: (ProfileEditorDraft) -> Unit,
    onSave: (Profile) -> Unit
) {
    save.setText(R.string.save_profile)
    firstName.setText(draft.name)
    heightCm.setText(draft.heightCm)
    weightKg.setText(draft.weightKg)
    sleepHours.setText(draft.sleepGoalHours)
    exerciseMinutes.setText(draft.exerciseGoalMinutes)
    calories.setText(draft.nutritionGoalCalories)

    fun readProfile(): Profile? {
        val name = firstName.text.toString().trim()
        firstName.error = if (name.isEmpty()) root.context.getString(R.string.name_required) else null
        val cm = heightCm.readNumber(50.0, 300.0, decimal = true)
        val kg = weightKg.readNumber(1.0, 500.0, decimal = true)
        val hours = sleepHours.readNumber(0.1, 24.0, decimal = true)
        val minutes = exerciseMinutes.readNumber(1.0, 1440.0)
        val kcal = calories.readNumber(1.0, 99999.0)
        if (name.isEmpty() || cm == null || kg == null || hours == null || minutes == null || kcal == null) {
            return null
        }
        return Profile(name, cm, kg, DailyTotals(hours, minutes.toInt(), kcal.toInt()))
    }

    val fields = listOf(firstName, heightCm, weightKg, sleepHours, exerciseMinutes, calories)
    fun updateSaveButton() {
        save.isEnabled = fields.all { !it.text.isNullOrBlank() } && readProfile() != null
    }

    fields.forEach { field ->
        field.doAfterTextChanged {
            onDraftChanged(
                ProfileEditorDraft(
                    firstName.text.toString(),
                    heightCm.text.toString(),
                    weightKg.text.toString(),
                    sleepHours.text.toString(),
                    exerciseMinutes.text.toString(),
                    calories.text.toString()
                )
            )
            updateSaveButton()
        }
    }
    updateSaveButton()
    save.setOnClickListener {
        val profile = readProfile() ?: return@setOnClickListener
        onSave(profile)
    }
}

// Authors: bbcares1, Junie and Jia
internal fun EditText.readNumber(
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
