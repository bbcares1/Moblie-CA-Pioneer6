package com.example.androidapp.dashboard

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.databinding.FragmentDashboardBinding

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {
    private val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentDashboardBinding.bind(view)
        binding.logRecord.setOnClickListener { findNavController().navigate(R.id.logRecordSheet) }
        binding.profileCard.root.setOnClickListener { findNavController().navigate(R.id.profile) }

        dashboard.state.observe(viewLifecycleOwner) { (profile, totals) ->
            binding.profileCard.bindProfile(profile)
            binding.sleepCard.bindMetric(Metric.Sleep, totals, profile.goals)
            binding.exerciseCard.bindMetric(Metric.Exercise, totals, profile.goals)
            binding.nutritionCard.bindMetric(Metric.Nutrition, totals, profile.goals)
        }
    }

    fun scrollToTop() {
        view?.let { FragmentDashboardBinding.bind(it).root.smoothScrollTo(0, 0) }
    }
}
