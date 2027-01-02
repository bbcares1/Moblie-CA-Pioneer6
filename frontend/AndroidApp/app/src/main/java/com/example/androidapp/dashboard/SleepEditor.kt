package com.example.androidapp.dashboard

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.viewModels
import com.example.androidapp.R
import com.example.androidapp.confirmAction
import com.example.androidapp.databinding.DialogSleepBinding
import com.example.androidapp.expandSheet
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.model.UpdateRecordDto
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.repository.DailySleepLimit
import com.example.androidapp.meals.toReadableDate
import com.example.androidapp.records.RecordSaveViewModel
import com.example.androidapp.repository.SleepRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.returnToLogin
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.time.LocalDate
import retrofit2.HttpException

// Authors: Jia and Imran
class SleepEditor : BottomSheetDialogFragment(R.layout.dialog_sleep) {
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
        val repository = SleepRepository(TokenStorage(requireContext().applicationContext))
        val fields = DialogSleepBinding.bind(view)
        with(fields) {
            title.setText(if (id == 0) R.string.add_sleep else R.string.edit_sleep)
            save.setText(if (id == 0) R.string.save_sleep else R.string.record_save)
            close.setOnClickListener { dismiss() }
            cancel.setOnClickListener { dismiss() }
            sleepDate.setText(date.toString().toReadableDate())
            sleepDate.setOnClickListener {
                picker = DatePickerDialog(requireContext(), { _, year, month, day ->
                    date = LocalDate.of(year, month + 1, day)
                    sleepDate.setText(date.toString().toReadableDate())
                    status.isVisible = false
                }, date.year, date.monthValue - 1, date.dayOfMonth).also { it.show() }
            }

            sleepDuration.setText(args.getString("hours"))
            sleepNotes.setText(args.getString("notes"))
            save.setOnClickListener {
                status.isVisible = false
                val hours = sleepDuration.text.toString().trim().replace(',', '.').toDoubleOrNull()
                if (hours == null || hours !in 0.0..24.0) {
                    sleepDuration.error = getString(R.string.sleep_invalid)
                    return@setOnClickListener
                }
                val input = UpdateRecordDto.Sleep(date.toString(), hours, sleepNotes.text.toString().trim())
                model.submit(R.string.sleep_saved) {
                    if (id == 0) repository.create(input) else repository.update(id, input)
                }
            }

            delete.isVisible = id != 0
            delete.setOnClickListener {
                requireContext().confirmAction(
                    R.string.delete_sleep_title, getString(R.string.sleep_confirm, original.toReadableDate()),
                    R.string.sleep_delete, destructive = true
                ) {
                    model.submit(R.string.sleep_removed) { repository.delete(id) }
                }
            }
            model.saving.observe(viewLifecycleOwner) { saving ->
                isCancelable = !saving
                listOf(sleepDate, sleepDuration, sleepNotes, save, cancel, close, delete)
                    .forEach { it.isEnabled = !saving }
            }
            model.saved.observe(viewLifecycleOwner) {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                parentFragmentManager.setFragmentResult("sleepSaved", Bundle.EMPTY)
                dismiss()
            }
            model.failure.observe(viewLifecycleOwner) { error ->
                if (error == null) return@observe
                model.failure.value = null
                if (error is SessionExpiredException) {
                    requireActivity().returnToLogin(R.string.jwt_expired)
                    return@observe
                }
                status.text = if (error is DailySleepLimit) {
                    getString(R.string.sleep_daily_limit, error.remainingHours)
                } else getString(when ((error as? HttpException)?.code()) {
                    400 -> R.string.sleep_invalid
                    404 -> R.string.sleep_missing
                    503 -> R.string.records_unavailable
                    else -> R.string.sleep_error
                })
                status.isVisible = true
            }
        }
    }
}
