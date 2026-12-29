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
internal class ProfileFragment : DashboardSheet(R.layout.sheet_editor) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val profile = dashboard.current.profile
        val totals = DailyTotals(0.0, 0, 0)

        val binding = SheetEditorBinding.bind(view)
        binding.accountButton.visibility = View.VISIBLE
        binding.accountButton.setOnClickListener {
            startActivity(Intent(requireContext(), AccountActivity::class.java))
        }
        binding.bindEditor(
            profile,
            totals,
            editProfile = true
        ) { updatedProfile, _ ->

            dashboard.saveProfile(updatedProfile)

            findNavController().popBackStack()
        }
    }
}