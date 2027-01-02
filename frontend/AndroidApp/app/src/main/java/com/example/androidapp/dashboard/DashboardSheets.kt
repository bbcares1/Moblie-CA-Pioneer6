package com.example.androidapp.dashboard

import android.widget.EditText
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.example.androidapp.R
import com.example.androidapp.databinding.SheetEditorBinding
import java.util.Locale

// Profile and daily editor: bbcares1
// Original Dashboard editor binding
internal fun SheetEditorBinding.bindEditor(
    profile: Profile,
    totals: DailyTotals,
    editProfile: Boolean,
    onSave: (Profile, DailyTotals) -> Unit,
    draft: ProfileEditorDraft? = null,
    onDraftChanged: (ProfileEditorDraft) -> Unit = {}
) {
    profileFields.isVisible = editProfile
    hint.isVisible = !editProfile

    if (editProfile) {
        title.setText(R.string.your_profile)
        save.setText(R.string.save_profile)

        val initialDraft = draft ?: ProfileEditorDraft.from(profile)
        firstName.setText(initialDraft.name)
        heightCm.setText(initialDraft.heightCm)
        weightKg.setText(initialDraft.weightKg)
        sleepHours.setText(initialDraft.sleepGoalHours)
        exerciseMinutes.setText(initialDraft.exerciseGoalMinutes)
        calories.setText(initialDraft.nutritionGoalCalories)
    }

    val initial = if (editProfile) {
        profile.goals
    } else {
        totals
    }

    if (!editProfile) sleepHours.setText(initial.sleepHours.display())

    if (!editProfile) {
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
    }

    fun readInputs(): Pair<Profile, DailyTotals>? {

        val minimum = if (editProfile) 1.0 else 0.0

        val hours = if (!editProfile && sleepHours.text.isNullOrBlank()) {
            initial.sleepHours
        } else sleepHours.readNumber(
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
                50.0,
                300.0,
                decimal = true
            )
        } else {
            profile.heightCm
        }

        val kg = if (editProfile) {
            weightKg.readNumber(
                1.0,
                500.0,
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

    val editors = listOf(
        firstName,
        heightCm,
        weightKg,
        sleepHours,
        exerciseMinutes,
        calories
    )
    editors.forEach { editText ->
        editText.doAfterTextChanged {
            if (editProfile) {
                onDraftChanged(
                    ProfileEditorDraft(
                        name = firstName.text.toString(),
                        heightCm = heightCm.text.toString(),
                        weightKg = weightKg.text.toString(),
                        sleepGoalHours = sleepHours.text.toString(),
                        exerciseGoalMinutes = exerciseMinutes.text.toString(),
                        nutritionGoalCalories = calories.text.toString()
                    )
                )
            }
            save.isEnabled = readInputs() != null
        }
    }

    save.isEnabled = readInputs() != null

    save.setOnClickListener {

        val (updatedProfile, updatedTotals) =
            readInputs() ?: return@setOnClickListener

        onSave(updatedProfile, updatedTotals)
    }
}


// Read and validate numeric input
// internal: LogRecordFragment also uses this function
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