
package com.example.androidapp.exercise

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.R
import com.example.androidapp.api.ExerciseRequest
import com.example.androidapp.databinding.DialogExerciseBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.ExerciseRecord
import com.example.androidapp.repository.ExerciseRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.returnToLogin
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.gson.JsonParser
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

// Author: f11620196-cell
class ExerciseEditor : DialogFragment() {

    companion object {
        private const val RESULT_KEY = "exerciseChanged"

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

    private lateinit var date: LocalDate

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("date", date.toString())
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {

        val context = requireContext()
        val args = requireArguments()

        val id = args.getInt("id")
        val originalDate = requireNotNull(args.getString("date"))

        date = LocalDate.parse(
            savedInstanceState?.getString("date") ?: originalDate
        )

        val fields = DialogExerciseBinding.inflate(layoutInflater)
        val repository = ExerciseRepository(TokenStorage(context))

        // Display date using the same format as Sleep.
        fields.exerciseDate.setText(
            getString(R.string.sleep_date, date)
        )

        // Load existing Exercise data.
        fields.exerciseActivity.setText(
            args.getString("activity") ?: "",
            false
        )

        fields.exerciseMinutes.setText(
            if (id == 0) "" else args.getInt("minutes").toString()
        )

        fields.exerciseNotes.setText(
            args.getString("notes") ?: ""
        )

        // Exercise Type dropdown.
        val types = listOf(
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
            context,
            android.R.layout.simple_dropdown_item_1line,
            types
        )

        fields.exerciseActivity.setAdapter(adapter)

        fields.exerciseActivity.setOnClickListener {
            adapter.filter.filter(null) {
                fields.exerciseActivity.showDropDown()
            }
        }

        fields.exerciseActivity.setOnFocusChangeListener { _, focused ->
            if (focused) {
                adapter.filter.filter(null) {
                    fields.exerciseActivity.showDropDown()
                }
            }
        }

        // Date picker.
        fields.exerciseDate.setOnClickListener {
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    date = LocalDate.of(year, month + 1, day)

                    fields.exerciseDate.setText(
                        getString(R.string.sleep_date, date)
                    )
                },
                date.year,
                date.monthValue - 1,
                date.dayOfMonth
            ).show()
        }

        // Create dialog.
        val dialogBuilder = MaterialAlertDialogBuilder(context)
            .setTitle(
                if (id == 0) R.string.add_exercise_title
                else R.string.record_exercise_title
            )
            .setView(fields.root)
            .setPositiveButton(
                if (id == 0) R.string.exercise_add
                else R.string.record_save,
                null
            )
            .setNegativeButton(android.R.string.cancel, null)

        if (id != 0) {
            dialogBuilder.setNeutralButton(
                R.string.exercise_delete,
                null
            )
        }

        val dialog = dialogBuilder.create()

        fun enable(enabled: Boolean) {
            isCancelable = enabled

            fields.exerciseDate.isEnabled = enabled
            fields.exerciseActivity.isEnabled = enabled
            fields.exerciseMinutes.isEnabled = enabled
            fields.exerciseNotes.isEnabled = enabled

            dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = enabled
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).isEnabled = enabled
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.isEnabled = enabled
        }

        // Save, update or delete Exercise.
        fun submit(request: ExerciseRequest?) {

            enable(false)

            lifecycleScope.launch {
                try {
                    when {
                        request == null -> {
                            repository.deleteExercise(id)
                        }

                        id == 0 -> {
                            repository.createExercise(request)
                        }

                        else -> {
                            repository.updateExercise(id, request)
                        }
                    }

                    val message = when {
                        request == null ->
                            R.string.exercise_deleted_successfully

                        id == 0 ->
                            R.string.exercise_added_successfully

                        else ->
                            R.string.exercise_updated_successfully
                    }

                    Toast.makeText(
                        context,
                        message,
                        Toast.LENGTH_SHORT
                    ).show()

                    parentFragmentManager.setFragmentResult(
                        RESULT_KEY,
                        Bundle.EMPTY
                    )

                    dismissAllowingStateLoss()

                } catch (e: CancellationException) {
                    throw e

                } catch (_: SessionExpiredException) {
                    requireActivity().returnToLogin(R.string.jwt_expired)

                } catch (e: Exception) {
                    enable(true)

                    val httpException = e as? HttpException

                    val errorCode = httpException?.response()
                        ?.errorBody()
                        ?.string()
                        ?.let { body ->
                            runCatching {
                                JsonParser.parseString(body)
                                    .asJsonObject["code"]?.asString
                            }.getOrNull()
                        }

                    val message = when {
                        errorCode == "daily_exercise_limit" ->
                            R.string.exercise_daily_limit

                        else -> when (httpException?.code()) {
                            400, 422 -> R.string.exercise_daily_limit_error
                            403 -> R.string.record_forbidden
                            404 -> R.string.record_not_found
                            409 -> R.string.record_conflict
                            503 -> R.string.exercise_service_unavailable
                            else -> R.string.exercise_save_error
                        }
                    }

                    Toast.makeText(
                        context,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        dialog.setOnShowListener {

            // Save or Add.
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val activity = fields.exerciseActivity.text
                        .toString()
                        .trim()
                        .takeIf { it.isNotEmpty() }

                    val minutes = fields.exerciseMinutes.text
                        .toString()
                        .toIntOrNull()

                    val notes = fields.exerciseNotes.text
                        .toString()
                        .trim()
                        .takeIf { it.isNotEmpty() }

                    if (activity != null && activity.length > 100) {
                        fields.exerciseActivity.error =
                            getString(R.string.record_activity_error)
                        return@setOnClickListener
                    }

                    if (minutes == null || minutes !in 1..1440) {
                        fields.exerciseMinutes.error =
                            getString(R.string.record_duration_error)
                        return@setOnClickListener
                    }

                    val request = ExerciseRequest(
                        date = date.toString(),
                        activity = activity,
                        exerciseMinutes = minutes,
                        notes = notes
                    )

                    submit(request)
                }

            // Delete existing Exercise.
            if (id != 0) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setOnClickListener {

                        MaterialAlertDialogBuilder(context)
                            .setTitle(R.string.exercise_delete_title)
                            .setMessage(R.string.exercise_delete_message)
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton(R.string.exercise_delete) { _, _ ->
                                submit(null)
                            }
                            .show()
                    }
            }
        }

        return dialog
    }
}
