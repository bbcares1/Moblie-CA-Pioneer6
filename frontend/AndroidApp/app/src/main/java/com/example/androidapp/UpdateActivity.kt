package com.example.androidapp

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.api.ExerciseRequest
import com.example.androidapp.api.RetrofitClient
import com.example.androidapp.api.UpdateApiService
import com.example.androidapp.databinding.ActivityUpdateBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.repository.ExerciseRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.UpdateRepository
import com.example.androidapp.repository.UpdateResult
import java.io.IOException
import java.security.GeneralSecurityException
import java.time.LocalDate
import kotlinx.coroutines.launch
import retrofit2.HttpException

// Author: Jia
// Exercise CRUD integration
class UpdateActivity : AppCompatActivity() {

    // Existing Sleep and Nutrition repository
    private val repository by lazy {
        UpdateRepository(
            RetrofitClient.retrofit.create(
                UpdateApiService::class.java
            ),
            TokenStorage(this)
        )
    }

    // New Exercise repository
    // Author: f11620196-cell
    private val exerciseRepository by lazy {
        ExerciseRepository(TokenStorage(this))
    }

    private lateinit var binding: ActivityUpdateBinding

    private var recordId = -1
    private var recordType = ""

    private val isNewExercise: Boolean
        get() = recordType == "exercise" && recordId <= 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityUpdateBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val edges = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                edges.left,
                edges.top,
                edges.right,
                edges.bottom
            )

            insets
        }

        recordId = intent.getIntExtra("recordId", -1)

        recordType = intent.getStringExtra("recordType")
            ?.lowercase() ?: ""

        setupRecordType()
        setupExerciseTypes()

        if (savedInstanceState == null) {
            loadRecordData()
        }

        if (isNewExercise) {
            binding.tvTitle.text = getString(R.string.add_exercise_title)
            binding.btnSave.text = getString(R.string.exercise_add)
        }

        binding.btnDeleteExercise.visibility =
            if (recordType == "exercise" && recordId > 0) {
                View.VISIBLE
            } else {
                View.GONE
            }

        binding.btnDeleteExercise.setOnClickListener {
            confirmDeleteExercise()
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

    // Author: f11620196-cell
    // Exercise type dropdown and custom input
    private fun setupExerciseTypes() {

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
            this,
            android.R.layout.simple_dropdown_item_1line,
            exerciseTypes
        )

        binding.etActivity.setAdapter(adapter)

        // Show all options without clearing the current text
        binding.etActivity.setOnClickListener {
            adapter.filter.filter(null) {
                binding.etActivity.showDropDown()
            }
        }

        binding.etActivity.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                adapter.filter.filter(null) {
                    binding.etActivity.showDropDown()
                }
            }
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
                ?.substringBefore("T")
                ?: LocalDate.now().toString()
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
                    intent.getStringExtra("activity") ?: "",
                    false
                )

                if (intent.hasExtra("exerciseMinutes")) {
                    binding.etExerciseMinutes.setText(
                        intent.getIntExtra(
                            "exerciseMinutes", 0
                        ).toString()
                    )
                }

                binding.etExerciseNotes.setText(
                    intent.getStringExtra("notes") ?: ""
                )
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

        DatePickerDialog(
            this,
            { _, year, month, day ->

                val selectedDate = LocalDate.of(
                    year,
                    month + 1,
                    day
                )

                binding.etDate.setText(selectedDate.toString())
                binding.etDate.error = null
            },
            currentDate.year,
            currentDate.monthValue - 1,
            currentDate.dayOfMonth
        ).show()
    }

    private fun validateAndUpdate() {

        binding.tvUpdateStatus.visibility = View.GONE

        val date = binding.etDate.text.toString().trim()

        if (recordId <= 0 && recordType != "exercise") {
            showStatus(R.string.record_id_error)
            return
        }

        if (runCatching {
                LocalDate.parse(date)
            }.isFailure
        ) {
            binding.etDate.error =
                getString(R.string.record_date_error)
            return
        }

        when (recordType) {

            "exercise" -> {

                val activity = binding.etActivity.text
                    .toString().trim()

                val minutes = binding.etExerciseMinutes.text
                    .toString().toIntOrNull()

                val notes = binding.etExerciseNotes.text
                    .toString().trim()
                    .takeIf { it.isNotEmpty() }

                if (activity.isBlank() || activity.length > 100) {
                    binding.etActivity.error =
                        getString(R.string.record_activity_error)
                    return
                }

                if (minutes == null || minutes !in 1..1440) {
                    binding.etExerciseMinutes.error =
                        getString(R.string.record_duration_error)
                    return
                }

                saveExercise(
                    ExerciseRequest(
                        date = date,
                        activity = activity,
                        exerciseMinutes = minutes,
                        notes = notes
                    )
                )
            }

            "sleep" -> {

                val hours = binding.etSleepHours.text
                    .toString()
                    .replace(',', '.')
                    .toDoubleOrNull()

                if (hours == null ||
                    !hours.isFinite() ||
                    hours !in 0.0..24.0
                ) {
                    binding.etSleepHours.error =
                        getString(R.string.record_sleep_error)
                    return
                }

                updateExistingRecord(
                    UpdateRecordDto.Sleep(date, hours)
                )
            }

            "nutrition" -> {

                val name = binding.etFoodName.text
                    .toString().trim()

                val calories = binding.etCalories.text
                    .toString().toIntOrNull()

                if (name.isBlank()) {
                    binding.etFoodName.error =
                        getString(R.string.record_food_error)
                    return
                }

                if (calories == null || calories < 0) {
                    binding.etCalories.error =
                        getString(R.string.record_calorie_error)
                    return
                }

                updateExistingRecord(
                    UpdateRecordDto.Meal(date, name, calories)
                )
            }
        }
    }

    // Author: f11620196-cell
    // Create or update Exercise
    private fun saveExercise(request: ExerciseRequest) {

        lifecycleScope.launch {

            setSaving(true)

            try {

                if (isNewExercise) {
                    exerciseRepository.createExercise(request)
                } else {
                    exerciseRepository.updateExercise(
                        recordId,
                        request
                    )
                }

                finishUpdate()

            } catch (_: SessionExpiredException) {

                returnToLogin(R.string.jwt_expired)

            } catch (e: HttpException) {

                when (e.code()) {
                    400, 422 -> showStatus(R.string.record_check)
                    403 -> showStatus(R.string.record_forbidden)
                    404 -> showStatus(R.string.record_not_found)
                    409 -> showStatus(R.string.record_conflict)
                    503 -> showStatus(R.string.records_unavailable)
                    else -> showStatus(R.string.record_server_error)
                }

            } catch (_: GeneralSecurityException) {

                returnToLogin(R.string.jwt_expired)

            } catch (_: IOException) {

                showStatus(R.string.record_connection_error)

            } finally {

                setSaving(false)
            }
        }
    }

    // Existing Sleep and Nutrition update
    private fun updateExistingRecord(data: UpdateRecordDto) {

        lifecycleScope.launch {

            setSaving(true)

            try {

                when (repository.save(recordId, data)) {

                    UpdateResult.SAVED -> finishUpdate()

                    UpdateResult.INVALID ->
                        showStatus(R.string.record_check)

                    UpdateResult.SIGN_IN ->
                        returnToLogin(R.string.jwt_expired)

                    UpdateResult.UNAVAILABLE ->
                        showStatus(R.string.records_unavailable)

                    UpdateResult.FORBIDDEN ->
                        showStatus(R.string.record_forbidden)

                    UpdateResult.NOT_FOUND ->
                        showStatus(R.string.record_not_found)

                    UpdateResult.CONFLICT ->
                        showStatus(R.string.record_conflict)

                    UpdateResult.NETWORK_ERROR ->
                        showStatus(R.string.record_connection_error)

                    UpdateResult.SERVER_ERROR ->
                        showStatus(R.string.record_server_error)
                }

            } finally {

                setSaving(false)
            }
        }
    }

    // Author: f11620196-cell
// Delete confirmation
    private fun confirmDeleteExercise() {

        AlertDialog.Builder(this)
            .setTitle(R.string.exercise_delete_title)
            .setMessage(R.string.exercise_delete_message)
            .setNegativeButton(R.string.exercise_cancel, null)
            .setPositiveButton(R.string.exercise_delete) { _, _ ->
                deleteExercise()
            }
            .show()
    }

    // Author: f11620196-cell
    // Delete Exercise
    private fun deleteExercise() {

        lifecycleScope.launch {

            setSaving(true)

            try {

                exerciseRepository.deleteExercise(recordId)

                finishUpdate(R.string.exercise_deleted_successfully)

            } catch (_: SessionExpiredException) {

                returnToLogin(R.string.jwt_expired)

            } catch (e: HttpException) {

                when (e.code()) {
                    404 -> showStatus(R.string.record_not_found)
                    403 -> showStatus(R.string.record_forbidden)
                    503 -> showStatus(R.string.records_unavailable)
                    else -> showStatus(R.string.record_server_error)
                }

            } catch (_: GeneralSecurityException) {

                returnToLogin(R.string.jwt_expired)

            } catch (_: IOException) {

                showStatus(R.string.record_connection_error)

            } finally {

                setSaving(false)
            }
        }
    }

    private fun finishUpdate(successMessage: Int? = null) {

        setResult(
            RESULT_OK,
            Intent().apply {
                putExtra("recordId", recordId)
                putExtra("recordType", recordType)
            }
        )

        val message = successMessage?.let { getString(it) } ?: when {
            isNewExercise -> getString(R.string.exercise_added_successfully)
            recordType == "exercise" -> getString(R.string.exercise_updated_successfully)
            else -> getString(R.string.record_saved)
        }

        Toast.makeText(
            applicationContext,
            message,
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }

    private fun setSaving(saving: Boolean) {

        with(binding) {

            listOf(
                btnSave,
                btnCancel,
                btnDeleteExercise,
                etDate,
                etSleepHours,
                etActivity,
                etExerciseMinutes,
                etExerciseNotes,
                etFoodName,
                etCalories
            ).forEach {
                it.isEnabled = !saving
            }

            btnSave.text = when {
                saving -> getString(R.string.record_saving)
                isNewExercise -> getString(R.string.exercise_add)
                else -> getString(R.string.record_save)
            }
        }
    }

    private fun showStatus(message: Int) {

        binding.tvUpdateStatus.setText(message)
        binding.tvUpdateStatus.visibility = View.VISIBLE
    }
}
