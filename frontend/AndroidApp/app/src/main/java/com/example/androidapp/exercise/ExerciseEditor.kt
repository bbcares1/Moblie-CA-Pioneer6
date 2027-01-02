package com.example.androidapp.exercise

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.viewModels
import com.example.androidapp.R
import com.example.androidapp.confirmAction
import com.example.androidapp.databinding.DialogExerciseBinding
import com.example.androidapp.expandSheet
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.api.ExerciseRequest
import com.example.androidapp.model.ExerciseRecord
import com.google.gson.JsonParser
import com.example.androidapp.meals.toReadableDate
import com.example.androidapp.records.RecordSaveViewModel
import com.example.androidapp.repository.ExerciseRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.returnToLogin
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.time.LocalDate
import retrofit2.HttpException

// Authors: f11620196-cell and Imran
class ExerciseEditor : BottomSheetDialogFragment(R.layout.dialog_exercise) {
    companion object {
        fun open(
            manager: FragmentManager,
            record: ExerciseRecord? = null
        ) {
            if (manager.findFragmentByTag("exerciseEditor") != null) return

            ExerciseEditor().apply {
                arguments = Bundle().apply {
                    putInt("id", record?.id ?: 0)
                    putString(
                        "date",
                        record?.date?.take(10) ?: LocalDate.now().toString()
                    )
                    putString("activity", record?.activity)
                    putInt("minutes", record?.exerciseMinutes ?: 0)
                    putString("notes", record?.notes)
                }
            }.show(manager, "exerciseEditor")
        }
    }

    private val model by viewModels<RecordSaveViewModel>()
    private lateinit var date: LocalDate
    private var picker: DatePickerDialog? = null

    override fun onStart() {
        super.onStart()
        expandSheet()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("date", date.toString())
    }

    override fun onDestroyView() {
        picker?.dismiss()
        picker = null
        super.onDestroyView()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val args = requireArguments()
        val id = args.getInt("id")
        val original = requireNotNull(args.getString("date"))
        date = LocalDate.parse(savedInstanceState?.getString("date") ?: original)
        val repository = ExerciseRepository(TokenStorage(requireContext().applicationContext))
        val fields = DialogExerciseBinding.bind(view)
        with(fields) {
            title.setText(if (id == 0) R.string.add_exercise_title else R.string.edit_activity)
            save.setText(if (id == 0) R.string.save_exercise else R.string.record_save)
            close.setOnClickListener { dismiss() }
            cancel.setOnClickListener { dismiss() }
            exerciseDate.setText(date.toString().toReadableDate())
            exerciseDate.setOnClickListener {
                picker = DatePickerDialog(requireContext(), { _, year, month, day ->
                    date = LocalDate.of(year, month + 1, day)
                    exerciseDate.setText(date.toString().toReadableDate())
                    status.isVisible = false
                }, date.year, date.monthValue - 1, date.dayOfMonth).also { it.show() }
            }

            val types = listOf("Running", "Swimming", "Cycling", "Walking", "Yoga", "Gym",
                "Hiking", "Dancing", "Basketball", "Football", "Other")
            val choices = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, types)
            exerciseActivity.setAdapter(choices)
            exerciseActivity.setText(args.getString("activity"), false)
            exerciseActivity.setOnClickListener {
                choices.filter.filter(null) { exerciseActivity.showDropDown() }
            }
            if (id != 0) exerciseMinutes.setText(getString(R.string.number_value, args.getInt("minutes")))
            exerciseNotes.setText(args.getString("notes"))
            save.setOnClickListener {
                status.isVisible = false
                val minutes = exerciseMinutes.text.toString().toIntOrNull()
                if (minutes == null || minutes !in 1..1440) {
                    exerciseMinutes.error = getString(R.string.record_duration_error)
                    return@setOnClickListener
                }
                val input = ExerciseRequest(
                    date = date.toString(),
                    activity = exerciseActivity.text.toString().trim().ifBlank { null },
                    exerciseMinutes = minutes,
                    notes = exerciseNotes.text.toString().trim().ifBlank { null }
                )
                val message = if (id == 0) R.string.exercise_added_successfully else R.string.exercise_updated_successfully
                model.submit(message) {
                    if (id == 0) repository.createExercise(input) else repository.updateExercise(id, input)
                }
            }

            delete.isVisible = id != 0
            delete.setOnClickListener {
                requireContext().confirmAction(
                    R.string.exercise_delete_title, getString(R.string.exercise_delete_message),
                    R.string.exercise_delete, destructive = true
                ) {
                    model.submit(R.string.exercise_deleted_successfully) { repository.deleteExercise(id) }
                }
            }
            model.saving.observe(viewLifecycleOwner) { saving ->
                isCancelable = !saving
                listOf(exerciseDate, exerciseActivity, exerciseMinutes, exerciseNotes, save, cancel, close, delete)
                    .forEach { it.isEnabled = !saving }
            }
            model.saved.observe(viewLifecycleOwner) {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                parentFragmentManager.setFragmentResult("exerciseChanged", Bundle.EMPTY)
                dismiss()
            }
            model.failure.observe(viewLifecycleOwner) { error ->
                if (error == null) return@observe
                model.failure.value = null
                if (error is SessionExpiredException) {
                    requireActivity().returnToLogin(R.string.jwt_expired)
                    return@observe
                }
                val http = error as? HttpException
                val code = runCatching {
                    http?.response()?.errorBody()?.string()?.let { JsonParser.parseString(it).asJsonObject["code"]?.asString }
                }.getOrNull()
                status.setText(when {
                    code == "daily_exercise_limit" -> R.string.exercise_daily_limit
                    else -> when (http?.code()) {
                        400, 422 -> R.string.exercise_daily_limit_error
                        403 -> R.string.record_forbidden
                        404 -> R.string.record_not_found
                        409 -> R.string.record_conflict
                        503 -> R.string.exercise_service_unavailable
                        else -> R.string.exercise_save_error
                    }
                })
                status.isVisible = true
            }
        }
    }
}
