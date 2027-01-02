package com.example.androidapp.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.AccountActivity
import com.example.androidapp.R
import com.example.androidapp.confirmLogout
import com.example.androidapp.databinding.FragmentProfileBinding
import com.example.androidapp.records.formatAmount
import com.example.androidapp.returnToLogin
import com.google.android.material.bottomnavigation.BottomNavigationView

// Authors: Tai Yu Ko, Ryan and Imran
class ProfileFragment : Fragment(R.layout.fragment_profile) {
    private val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)
    private val account = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val tab = result.data?.getIntExtra("tab", 0) ?: return@registerForActivityResult
        requireActivity().findViewById<BottomNavigationView>(R.id.navigation).selectedItemId = tab
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ui = FragmentProfileBinding.bind(view)
        val edit = View.OnClickListener { findNavController().navigate(R.id.editProfile) }
        with(ui) {
            listOf(profileCard.edit, editGoals, editProfile, sleepRow, exerciseRow, foodRow)
                .forEach { it.setOnClickListener(edit) }
            accountButton.setOnClickListener {
                account.launch(Intent(requireContext(), AccountActivity::class.java))
            }
            logout.setOnClickListener { (requireActivity() as AppCompatActivity).confirmLogout(it) }
        }
        dashboard.state.observe(viewLifecycleOwner) { state ->
            if (state.status == R.string.jwt_expired) {
                requireActivity().returnToLogin(state.status)
                return@observe
            }
            val goals = state.profile.goals
            ui.profileCard.bindProfile(state.profile)
            ui.sleepGoal.text = Metric.Sleep.formatAmount(requireContext(), goals.sleepHours)
            ui.exerciseGoal.text = Metric.Exercise.formatAmount(requireContext(), goals.exerciseMinutes.toDouble())
            ui.foodGoal.text = Metric.Nutrition.formatAmount(requireContext(), goals.calories.toDouble())
        }
        if (dashboard.current.profile.name.isBlank()) dashboard.refresh()
    }
}
