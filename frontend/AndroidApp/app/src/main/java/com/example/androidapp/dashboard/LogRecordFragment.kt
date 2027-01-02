package com.example.androidapp.dashboard

import android.app.Application
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import com.example.androidapp.R
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.meals.MEALS_CHANGED
import com.example.androidapp.meals.message
import com.example.androidapp.model.LogRecordRequest
import com.example.androidapp.repository.DailyExerciseLimit
import com.example.androidapp.repository.DailySleepLimit
import com.example.androidapp.repository.LogRecordRepository
import com.example.androidapp.repository.UpdateResult
import com.example.androidapp.returnToLogin
import java.time.LocalDate
import kotlinx.coroutines.launch

// Authors: Junie Jia and f11620196-cell

internal class LogRecordViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = LogRecordRepository(TokenStorage(app))

    private val _saving = MutableLiveData(false)
    val saving: LiveData<Boolean> = _saving

    private val _result = MutableLiveData<UpdateResult?>()
    val result: LiveData<UpdateResult?> = _result

    private val _remainingHours = MutableLiveData<String?>()
    val remainingHours: LiveData<String?> = _remainingHours

    private val _exerciseLimitExceeded = MutableLiveData(false)
    val exerciseLimitExceeded: LiveData<Boolean> = _exerciseLimitExceeded

    fun save(record: LogRecordRequest) {
        if (_saving.value == true) return

        _saving.value = true
        _result.value = null
        _remainingHours.value = null
        _exerciseLimitExceeded.value = false

        viewModelScope.launch {
            try {
                _result.value = repository.save(record)
            } catch (e: DailySleepLimit) {
                _remainingHours.value = e.remainingHours
            } catch (e: DailyExerciseLimit) {
                _exerciseLimitExceeded.value = true
            } finally {
                _saving.value = false
            }
        }
    }
}


// Authors: Junie and Imran
internal class LogRecordFragment : DashboardSheet(R.layout.sheet_editor) {
    private val model by viewModels<LogRecordViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = SheetEditorBinding.bind(view)

        binding.profileFields.isVisible = false

        binding.save.setOnClickListener {
            validateAndSave(binding)
        }

        model.saving.observe(viewLifecycleOwner) { saving ->
            isCancelable = !saving
            binding.save.isEnabled = !saving
            isCancelable = !saving
            binding.save.setText(
                if (saving) R.string.record_saving
                else R.string.save_record
            )
        }

        model.remainingHours.observe(viewLifecycleOwner) { hours ->
            if (hours != null) {
                binding.status.text =
                    getString(R.string.sleep_daily_limit, hours)
                binding.status.isVisible = true
                binding.sleepHours.requestFocus()
            }
        }

        model.exerciseLimitExceeded.observe(viewLifecycleOwner) { exceeded ->
            if (exceeded) {
                showStatus(binding, R.string.exercise_daily_limit)
                binding.exerciseMinutes.requestFocus()
            }
        }

        model.result.observe(viewLifecycleOwner) {
            showResult(binding, it)
        }
    }

    private fun validateAndSave(binding: SheetEditorBinding) {
        binding.status.isVisible = false

        val fields = listOf(
            binding.sleepHours,
            binding.exerciseMinutes,
            binding.calories
        )

        fields.forEach {
            it.error = null
        }

        val hours = binding.sleepHours
            .takeIf { !it.text.isNullOrBlank() }
            ?.readNumber(0.0, 24.0, decimal = true)

        val minutes = binding.exerciseMinutes
            .takeIf { !it.text.isNullOrBlank() }
            ?.readNumber(0.0, 1440.0)

        val kcal = binding.calories
            .takeIf { !it.text.isNullOrBlank() }
            ?.readNumber(1.0, 99999.0)

        if (fields.any { it.error != null }) return

        val record = LogRecordRequest(
            date = LocalDate.now().toString(),
            sleepHours = hours?.takeIf { it > 0 },
            exerciseMinutes = minutes?.toInt()?.takeIf { it > 0 },
            calories = kcal?.toInt()?.takeIf { it > 0 }
        )

        if (
            record.sleepHours == null &&
            record.exerciseMinutes == null &&
            record.calories == null
        ) {
            showStatus(binding, R.string.log_record_empty)
            return
        }

        model.save(record)
    }

    private fun showResult(binding: SheetEditorBinding, result: UpdateResult?) {
        when (result) {
            null -> Unit

            UpdateResult.SAVED -> {
                Toast.makeText(
                    requireContext(),
                    R.string.log_record_saved,
                    Toast.LENGTH_SHORT
                ).show()

                // Home listens for this and reads the new totals from the API.
                parentFragmentManager.setFragmentResult(
                    MEALS_CHANGED,
                    Bundle.EMPTY
                )

                findNavController().popBackStack(
                    R.id.logRecordSheet,
                    true
                )
            }

            UpdateResult.SIGN_IN ->
                requireActivity().returnToLogin(R.string.jwt_expired)

            else -> showStatus(binding, result.message())
        }
    }

    private fun showStatus(binding: SheetEditorBinding, message: Int) {
        binding.status.setText(message)
        binding.status.isVisible = true
    }
}
