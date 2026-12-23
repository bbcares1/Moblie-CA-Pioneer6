package com.example.androidapp

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.api.UpdateApiService
import com.example.androidapp.databinding.ActivityUpdateBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.repository.UpdateRepository
import com.example.androidapp.repository.UpdateResult
import java.time.LocalDate
import kotlinx.coroutines.launch

// Author: Jia
class UpdateActivity : AppCompatActivity() {

    private val repository by lazy {
        UpdateRepository(
            RetrofitClient.retrofit.create(UpdateApiService::class.java),
            TokenStorage(this)
        )
    }

    private lateinit var binding: ActivityUpdateBinding

    private var recordId = -1
    private var recordType = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val edges = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(edges.left, edges.top, edges.right, edges.bottom)
            insets
        }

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
                binding.tvTitle.setText(R.string.record_sleep_title)
                binding.layoutSleep.visibility = View.VISIBLE
            }

            "exercise" -> {
                binding.tvTitle.setText(R.string.record_exercise_title)
                binding.layoutExercise.visibility = View.VISIBLE
            }

            "nutrition" -> {
                binding.tvTitle.setText(R.string.record_nutrition_title)
                binding.layoutNutrition.visibility = View.VISIBLE
            }

            else -> {
                Toast.makeText(
                    this,
                    R.string.record_invalid,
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
        binding.tvUpdateStatus.visibility = View.GONE
        val date = binding.etDate.text.toString().trim()
        if (recordId <= 0) {
            showStatus(R.string.record_id_error)
            return
        }
        if (runCatching { LocalDate.parse(date) }.isFailure) {
            binding.etDate.error = getString(R.string.record_date_error)
            return
        }

        val data = when (recordType) {
            "sleep" -> {
                val hours = binding.etSleepHours.text.toString().replace(',', '.').toDoubleOrNull()
                if (hours == null || !hours.isFinite() || hours !in 0.0..24.0) {
                    binding.etSleepHours.error = getString(R.string.record_sleep_error)
                    return
                }
                UpdateRecordDto.Sleep(date, hours)
            }
            "exercise" -> {
                val activity = binding.etActivity.text.toString().trim()
                val minutes = binding.etExerciseMinutes.text.toString().toIntOrNull()
                if (activity.isBlank()) {
                    binding.etActivity.error = getString(R.string.record_activity_error)
                    return
                }
                if (minutes == null || minutes <= 0) {
                    binding.etExerciseMinutes.error = getString(R.string.record_duration_error)
                    return
                }
                UpdateRecordDto.Exercise(date, activity, minutes)
            }
            "nutrition" -> {
                val name = binding.etFoodName.text.toString().trim()
                val calories = binding.etCalories.text.toString().toIntOrNull()
                if (name.isBlank()) {
                    binding.etFoodName.error = getString(R.string.record_food_error)
                    return
                }
                if (calories == null || calories < 0) {
                    binding.etCalories.error = getString(R.string.record_calorie_error)
                    return
                }
                UpdateRecordDto.Meal(date, name, calories)
            }
            else -> return
        }

        lifecycleScope.launch {
            setSaving(true)
            try {
                when (repository.save(recordId, data)) {
                    UpdateResult.SAVED -> {
                        setResult(RESULT_OK, Intent().apply {
                            putExtra("recordId", recordId)
                            putExtra("recordType", recordType)
                        })
                        Toast.makeText(applicationContext, R.string.record_saved, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    UpdateResult.INVALID -> showStatus(R.string.record_check)
                    UpdateResult.SIGN_IN -> returnToLogin(R.string.jwt_expired)
                    UpdateResult.UNAVAILABLE -> showStatus(R.string.records_unavailable)
                    UpdateResult.FORBIDDEN -> showStatus(R.string.record_forbidden)
                    UpdateResult.NOT_FOUND -> showStatus(R.string.record_not_found)
                    UpdateResult.CONFLICT -> showStatus(R.string.record_conflict)
                    UpdateResult.NETWORK_ERROR -> showStatus(R.string.record_connection_error)
                    UpdateResult.SERVER_ERROR -> showStatus(R.string.record_server_error)
                }
            } finally {
                setSaving(false)
            }
        }
    }

    private fun setSaving(saving: Boolean) {
        with(binding) {
            listOf(btnSave, btnCancel, etDate, etSleepHours, etActivity,
                etExerciseMinutes, etFoodName, etCalories).forEach { it.isEnabled = !saving }
            btnSave.setText(if (saving) R.string.record_saving else R.string.record_save)
        }
    }

    private fun showStatus(message: Int) {
        binding.tvUpdateStatus.setText(message)
        binding.tvUpdateStatus.visibility = View.VISIBLE
    }
}
