package com.example.androidapp.exercise

import android.widget.ArrayAdapter
import com.example.androidapp.R
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import android.content.Intent
import com.example.androidapp.databinding.ActivityUpdateBinding
import com.example.androidapp.api.ExerciseRequest
// Author: f11620196-cell
// Exercise type dropdown and custom input
fun setupExerciseTypes(
    view: MaterialAutoCompleteTextView
) {
    val exerciseTypes = listOf(
        "Running",
        "Swimming",
        "Cycling",
        "Walking",
        "Yoga",
        "Gym",
        "Hiking",
        "Dancing",
        "Basketball",
        "Football",
        "Other"
    )

    val adapter = ArrayAdapter(
        view.context,
        android.R.layout.simple_dropdown_item_1line,
        exerciseTypes
    )

    view.setAdapter(adapter)

    view.setOnClickListener {
        adapter.filter.filter(null) {
            view.showDropDown()
        }
    }

    view.setOnFocusChangeListener { _, hasFocus ->
        if (hasFocus) {
            adapter.filter.filter(null) {
                view.showDropDown()
            }
        }
    }
}
// Author: f11620196-cell
// Load existing Exercise record data
fun loadExerciseRecordData(
    binding: ActivityUpdateBinding,
    intent: Intent
) {
    binding.etActivity.setText(
        intent.getStringExtra("activity") ?: "",
        false
    )

    if (intent.hasExtra("exerciseMinutes")) {
        binding.etExerciseMinutes.setText(
            intent.getIntExtra("exerciseMinutes", 0).toString()
        )
    }

    binding.etExerciseNotes.setText(
        intent.getStringExtra("notes") ?: ""
    )
}

// Author: f11620196-cell
// Validate Exercise input and create request
fun createExerciseRequest(
    binding: ActivityUpdateBinding,
    date: String
): ExerciseRequest? {

    val activity = binding.etActivity.text
        .toString().trim()
        .takeIf { it.isNotEmpty() }

    val minutes = binding.etExerciseMinutes.text
        .toString().toIntOrNull()

    val notes = binding.etExerciseNotes.text
        .toString().trim()
        .takeIf { it.isNotEmpty() }

    if (activity != null && activity.length > 100) {
        binding.etActivity.error =
            binding.root.context.getString(R.string.record_activity_error)
        return null
    }

    if (minutes == null || minutes !in 1..1440) {
        binding.etExerciseMinutes.error =
            binding.root.context.getString(R.string.record_duration_error)
        return null
    }

    return ExerciseRequest(
        date = date,
        activity = activity,
        exerciseMinutes = minutes,
        notes = notes
    )
}
