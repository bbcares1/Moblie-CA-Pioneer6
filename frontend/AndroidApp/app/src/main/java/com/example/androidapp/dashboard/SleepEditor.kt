package com.example.androidapp.dashboard

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.R
import com.example.androidapp.databinding.DialogSleepBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.repository.DailySleepLimit
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.SleepRepository
import com.example.androidapp.returnToLogin
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

// Author: Jia
class SleepEditor : DialogFragment() {
    companion object {
        fun open(manager: FragmentManager, record: WellnessRecord? = null) {
            if (manager.findFragmentByTag("sleepEditor") != null) return
            val editor = SleepEditor()
            editor.arguments = Bundle().apply {
                putInt("id", record?.id ?: 0)
                putString("date", record?.date?.take(10) ?: LocalDate.now().toString())
                putString("notes", record?.notes)
                putString("hours", record?.sleepHours?.toString().orEmpty())
            }
            editor.show(manager, "sleepEditor")
        }
    }

    private lateinit var date: LocalDate
    private var childDialog: Dialog? = null

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("date", date.toString())
    }

    override fun onDestroyView() {
        childDialog?.dismiss()
        childDialog = null
        super.onDestroyView()
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val id = requireArguments().getInt("id")
        val original = requireNotNull(requireArguments().getString("date"))
        date = LocalDate.parse(savedInstanceState?.getString("date") ?: original)
        val fields = DialogSleepBinding.inflate(android.view.LayoutInflater.from(context))
        val repository = SleepRepository(TokenStorage(context))
        fields.sleepDuration.setText(requireArguments().getString("hours"))
        fields.sleepNotes.setText(requireArguments().getString("notes"))
        fields.sleepDate.text = getString(R.string.sleep_date, date)
        fields.sleepDate.setOnClickListener {
            childDialog = DatePickerDialog(context, { _, year, month, day ->
                fields.sleepDuration.error = null
                date = LocalDate.of(year, month + 1, day)
                fields.sleepDate.text = getString(R.string.sleep_date, date)
            }, date.year, date.monthValue - 1, date.dayOfMonth).also { it.show() }
        }

        val builder = MaterialAlertDialogBuilder(context)
            .setTitle(if (id == 0) R.string.add_sleep else R.string.edit_sleep)
            .setView(fields.root)
            .setPositiveButton(R.string.sleep_save, null)
            .setNegativeButton(android.R.string.cancel, null)
        if (id != 0) builder.setNeutralButton(R.string.sleep_delete, null)
        val editor = builder.create()

        fun enable(enabled: Boolean) {
            isCancelable = enabled
            fields.sleepDate.isEnabled = enabled
            fields.sleepDuration.isEnabled = enabled
            fields.sleepNotes.isEnabled = enabled
            editor.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = enabled
            editor.getButton(AlertDialog.BUTTON_NEGATIVE).isEnabled = enabled
            editor.getButton(AlertDialog.BUTTON_NEUTRAL)?.isEnabled = enabled
        }

        fun submit(input: UpdateRecordDto.Sleep?) {
            enable(false)
            lifecycleScope.launch {
                try {
                    when {
                        input == null -> repository.delete(id)
                        id == 0 -> repository.create(input)
                        else -> repository.update(id, input)
                    }
                    val message = if (input == null) R.string.sleep_removed else R.string.sleep_saved
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    parentFragmentManager.setFragmentResult("sleepSaved", Bundle())
                    dismissAllowingStateLoss()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: SessionExpiredException) {
                    requireActivity().returnToLogin(R.string.jwt_expired)
                } catch (e: DailySleepLimit) {
                    enable(true)
                    fields.sleepDuration.error = getString(R.string.sleep_daily_limit, e.remainingHours)
                    fields.sleepDuration.requestFocus()
                } catch (e: Exception) {
                    enable(true)
                    val message = when ((e as? HttpException)?.code()) {
                        400 -> R.string.sleep_invalid
                        404 -> R.string.sleep_missing
                        503 -> R.string.records_unavailable
                        else -> R.string.sleep_error
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            }
        }

        editor.setOnShowListener {
            editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val hours = fields.sleepDuration.text.toString().trim().replace(',', '.').toDoubleOrNull()
                if (hours == null || hours !in 0.0..24.0) {
                    fields.sleepDuration.error = getString(R.string.sleep_invalid)
                } else {
                    submit(UpdateRecordDto.Sleep(date.toString(), hours, fields.sleepNotes.text.toString().trim()))
                }
            }
            if (id != 0) editor.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                childDialog = MaterialAlertDialogBuilder(context)
                    .setMessage(getString(R.string.sleep_confirm, original))
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.sleep_delete) { _, _ -> submit(null) }
                    .show()
            }
        }
        return editor
    }
}
