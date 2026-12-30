package com.example.androidapp.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.annotation.LayoutRes
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.returnToLogin
import com.example.androidapp.AccountActivity
import com.example.androidapp.R
import com.example.androidapp.databinding.SheetEditorBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

// Authors: bbcares1 and f11620196-cell
internal abstract class DashboardSheet(@LayoutRes layout: Int) :
    BottomSheetDialogFragment(layout) {

    protected val dashboard by navGraphViewModels<DashboardViewModel>(
        R.id.dashboard_graph
    )

    override fun onStart() {
        super.onStart()
        (requireDialog() as BottomSheetDialog).behavior.state =
            BottomSheetBehavior.STATE_EXPANDED
    }
}

// Authors: bbcares1 and f11620196-cell
internal class ProfileFragment : EditorSheet(editProfile = true)

// Authors: bbcares1 and f11620196-cell
internal class LogRecordFragment : EditorSheet(editProfile = false) {
    private val sleep by viewModels<HomeSleepViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = SheetEditorBinding.bind(view)
        binding.sleepNotesLayout.visibility = View.VISIBLE
        binding.saveSleep.visibility = View.VISIBLE
        binding.saveSleep.setOnClickListener {
            val hours = binding.sleepHours.readNumber(0.1, 24.0, decimal = true)
                ?: return@setOnClickListener
            sleep.save(hours, binding.sleepNotes.text.toString())
        }
        sleep.state.observe(viewLifecycleOwner) { state ->
            val busy = state == HomeSleepViewModel.State.SAVING
            isCancelable = !busy
            binding.saveSleep.isEnabled = !busy
            binding.saveSleep.setText(if (busy) R.string.saving_sleep else R.string.save_sleep)
            binding.sleepHours.isEnabled = !busy
            binding.sleepNotes.isEnabled = !busy
            binding.exerciseMinutes.isEnabled = !busy
            binding.calories.isEnabled = !busy
            binding.save.visibility = if (busy) View.GONE else View.VISIBLE
            when (state) {
                HomeSleepViewModel.State.SAVED -> {
                    parentFragmentManager.setFragmentResult("sleepChanged", Bundle())
                    android.widget.Toast.makeText(requireContext(), R.string.sleep_saved, android.widget.Toast.LENGTH_SHORT).show()
                    findNavController().popBackStack()
                }
                HomeSleepViewModel.State.EXPIRED -> requireActivity().returnToLogin(R.string.jwt_expired)
                HomeSleepViewModel.State.ERROR -> binding.hint.setText(R.string.sleep_error)
                else -> binding.hint.setText(R.string.record_hint)
            }
        }
    }
}

// Authors: bbcares1 and f11620196-cell
internal abstract class EditorSheet(
    private val editProfile: Boolean
) : DashboardSheet(R.layout.sheet_editor) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val (profile, summary) = dashboard.current
        val totals = DailyTotals(summary?.sleepHours ?: 0.0, summary?.exerciseMinutes ?: 0, summary?.calories ?: 0)

        val binding = SheetEditorBinding.bind(view)
        if (editProfile) {
            binding.accountButton.visibility = View.VISIBLE
            binding.accountButton.setOnClickListener {
                startActivity(Intent(requireContext(), AccountActivity::class.java))
            }
        }
        binding.bindEditor(
            profile,
            totals,
            editProfile
        ) { updatedProfile, updatedTotals ->

            dashboard.save(updatedProfile, updatedTotals, preview = !editProfile)

            findNavController().popBackStack()
        }
    }
}