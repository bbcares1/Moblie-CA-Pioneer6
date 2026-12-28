package com.example.androidapp.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.annotation.LayoutRes
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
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
internal class LogRecordFragment : EditorSheet(editProfile = false)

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