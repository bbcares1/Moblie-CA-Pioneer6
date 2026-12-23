package com.example.androidapp

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.androidapp.databinding.ActivityUpdateBinding
import java.time.LocalDate

/**
 * Author: Jia
 * Update wellness records
 */
class UpdateActivity : ComponentActivity() {

    private lateinit var binding: ActivityUpdateBinding

    private var recordId = -1
    private var recordType = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        recordId = intent.getIntExtra("recordId", -1)
        recordType = intent.getStringExtra("recordType")
            ?.lowercase() ?: ""

        setupRecordType()

        if (savedInstanceState == null) {
            loadRecordData()
        }

        binding.etDate.setOnClickListener {
            showDatePicker()
        }

        binding.btnSave.setOnClickListener {
            validateAndUpdate()
        }

        binding.btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun setupRecordType() {

        binding.layoutSleep.visibility = View.GONE
        binding.layoutExercise.visibility = View.GONE
        binding.layoutNutrition.visibility = View.GONE

        when (recordType) {

            "sleep" -> {
                binding.tvTitle.text = "Edit Sleep Record"
                binding.layoutSleep.visibility = View.VISIBLE
            }

            "exercise" -> {
                binding.tvTitle.text = "Edit Exercise Record"
                binding.layoutExercise.visibility = View.VISIBLE
            }

            "nutrition" -> {
                binding.tvTitle.text = "Edit Nutrition Record"
                binding.layoutNutrition.visibility = View.VISIBLE
            }

            else -> {
                Toast.makeText(
                    this,
                    "Invalid record type",
                    Toast.LENGTH_SHORT
                ).show()

                finish()
            }
        }
    }

    private fun loadRecordData() {

        binding.etDate.setText(
            intent.getStringExtra("date")
                ?.substringBefore("T") ?: ""
        )

        when (recordType) {

            "sleep" -> {
                if (intent.hasExtra("sleepHours")) {
                    binding.etSleepHours.setText(
                        intent.getDoubleExtra(
                            "sleepHours", 0.0
                        ).toString()
                    )
                }
            }

            "exercise" -> {
                binding.etActivity.setText(
                    intent.getStringExtra("activity") ?: ""
                )

                if (intent.hasExtra("exerciseMinutes")) {
                    binding.etExerciseMinutes.setText(
                        intent.getIntExtra(
                            "exerciseMinutes", 0
                        ).toString()
                    )
                }
            }

            "nutrition" -> {
                binding.etFoodName.setText(
                    intent.getStringExtra("name") ?: ""
                )

                if (intent.hasExtra("calories")) {
                    binding.etCalories.setText(
                        intent.getIntExtra(
                            "calories", 0
                        ).toString()
                    )
                }
            }
        }
    }

    private fun showDatePicker() {

        val currentDate = runCatching {
            LocalDate.parse(binding.etDate.text.toString())
        }.getOrDefault(LocalDate.now())

        val datePicker = DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedDate = LocalDate.of(
                    year,
                    month + 1,
                    day
                )

                binding.etDate.setText(
                    selectedDate.toString()
                )

                binding.etDate.error = null
            },
            currentDate.year,
            currentDate.monthValue - 1,
            currentDate.dayOfMonth
        )

        datePicker.show()
    }

    private fun validateAndUpdate() {

        val date = binding.etDate.text.toString().trim()

        if (recordId <= 0) {
            Toast.makeText(
                this,
                "Invalid record ID",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (runCatching { LocalDate.parse(date) }.isFailure) {
            binding.etDate.error = "Please select a valid date"
            return
        }

        when (recordType) {

            "sleep" -> {

                val hours = binding.etSleepHours.text
                    .toString().toDoubleOrNull()

                if (hours == null || !hours.isFinite()
                    || hours < 0 || hours > 24) {

                    binding.etSleepHours.error =
                        "Enter a value between 0 and 24"

                    return
                }
            }

            "exercise" -> {

                val activity = binding.etActivity.text
                    .toString().trim()

                val minutes = binding.etExerciseMinutes.text
                    .toString().toIntOrNull()

                if (activity.isEmpty()) {
                    binding.etActivity.error =
                        "Please enter an activity"

                    return
                }

                if (minutes == null || minutes <= 0) {
                    binding.etExerciseMinutes.error =
                        "Enter a valid duration"

                    return
                }
            }

            "nutrition" -> {

                val name = binding.etFoodName.text
                    .toString().trim()

                val calories = binding.etCalories.text
                    .toString().toIntOrNull()

                if (name.isEmpty()) {
                    binding.etFoodName.error =
                        "Please enter a food name"

                    return
                }

                if (calories == null || calories < 0) {
                    binding.etCalories.error =
                        "Enter valid calories"

                    return
                }
            }

            else -> return
        }

        Toast.makeText(
            this,
            "Validation passed. API not connected yet.",
            Toast.LENGTH_SHORT
        ).show()
    }
}