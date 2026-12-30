package com.example.androidapp.dashboard

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.databinding.FragmentDashboardBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.jwt.createApiService
import com.example.androidapp.meals.MEALS_CHANGED
import com.example.androidapp.records.Category
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.repository.WellnessRepository
import com.example.androidapp.returnToLogin
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

// Authors: bbcares1, f11620196-cell, Ryan and Junie
class DashboardFragment : Fragment(R.layout.fragment_dashboard) {
    private val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)
    private var refresh: Job? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentDashboardBinding.bind(view)
        val nav = findNavController()
        binding.logRecord.setOnClickListener { nav.navigate(R.id.logRecordSheet) }
        binding.profileCard.root.setOnClickListener { nav.navigate(R.id.profile) }
        binding.sleepCard.root.setOnClickListener { showRecords(Category.Sleep) }
        binding.exerciseCard.root.setOnClickListener { showRecords(Category.Exercise) }
        binding.nutritionCard.root.setOnClickListener { showRecords(Category.Nutrition) }
        binding.nutritionCard.quickAdd.isVisible = true
        binding.nutritionCard.quickAdd.setOnClickListener { nav.navigate(R.id.mealForm) }
        binding.refreshToday.setOnClickListener { loadToday() }
        parentFragmentManager.setFragmentResultListener(MEALS_CHANGED, viewLifecycleOwner) { _, _ -> loadToday() }
        parentFragmentManager.setFragmentResultListener("sleepChanged", viewLifecycleOwner) { _, _ -> loadToday() }

        dashboard.state.observe(viewLifecycleOwner) { state ->
            val profile = state.profile
            val totals = state.totals
            binding.dayStatus.setText(state.status)
            binding.profileCard.bindProfile(profile)
            binding.sleepCard.bindMetric(Metric.Sleep, totals?.sleepHours, profile.goals)
            binding.exerciseCard.bindMetric(Metric.Exercise, totals?.exerciseMinutes?.toDouble(), profile.goals)
            binding.nutritionCard.bindMetric(Metric.Nutrition, totals?.calories?.toDouble(), profile.goals)
        }
    }

    override fun onResume() {
        super.onResume()
        loadToday()
    }

    private fun showRecords(category: Category) {
        val nav = findNavController()
        val options = NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setPopUpTo(R.id.home, inclusive = false, saveState = true)
            .build()
        nav.navigate(R.id.records, Bundle().apply { putString("category", category.name) }, options)
    }

    private fun loadToday() {
        refresh?.cancel()
        val storage = TokenStorage(requireContext())
        val records = WellnessRepository(storage)
        refresh = viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = authorizedCall(storage, createApiService()::getProfile)
                    ?: throw SessionExpiredException()
                val account = response.body() ?: throw IOException("Profile unavailable")
                dashboard.showAccount(account)
                dashboard.showToday(records.getToday(), R.string.today_saved)
            } catch (_: SessionExpiredException) {
                requireActivity().returnToLogin(R.string.jwt_expired)
            } catch (e: HttpException) {
                dashboard.showToday(null, if (e.code() == 503) R.string.no_store else R.string.today_failed)
            } catch (_: IOException) {
                dashboard.showToday(null, R.string.today_failed)
            }
        }
    }

    fun scrollToTop() {
        view?.let { FragmentDashboardBinding.bind(it).root.smoothScrollTo(0, 0) }
    }
}