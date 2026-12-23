package com.example.androidapp.dashboard

import android.os.Bundle
import android.view.View
import androidx.annotation.LayoutRes
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.databinding.SheetHistoryBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

internal abstract class DashboardSheet(@LayoutRes layout: Int) : BottomSheetDialogFragment(layout) {
    protected val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)

    override fun onStart() {
        super.onStart()
        (requireDialog() as BottomSheetDialog).behavior.state = BottomSheetBehavior.STATE_EXPANDED
    }
}

internal class RecordsFragment : HistorySheet(meals = false)
internal class MealsFragment : HistorySheet(meals = true)

internal abstract class HistorySheet(private val meals: Boolean) : DashboardSheet(R.layout.sheet_history) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = SheetHistoryBinding.bind(view)
        binding.bindHistory(sampleWeek.dropLast(1) + dashboard.current.totals, meals)
        binding.editToday.setOnClickListener {
            findNavController().navigate(R.id.editTodayFromHistory)
        }
    }
}

internal class ProfileFragment : EditorSheet(editProfile = true)
internal class LogRecordFragment : EditorSheet(editProfile = false)

internal abstract class EditorSheet(private val editProfile: Boolean) : DashboardSheet(R.layout.sheet_editor) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val (profile, totals) = dashboard.current
        SheetEditorBinding.bind(view).bindEditor(profile, totals, editProfile) { updatedProfile, updatedTotals ->
            dashboard.save(updatedProfile, updatedTotals)
            findNavController().popBackStack()
        }
    }
}
