package com.example.androidapp.dashboard

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import androidx.navigation.navOptions
import com.example.androidapp.R
import com.example.androidapp.databinding.FragmentDashboardBinding
import com.example.androidapp.databinding.ItemDayBinding
import com.example.androidapp.records.Category
import com.example.androidapp.records.RecordsState
import com.example.androidapp.records.RecordsViewModel
import com.example.androidapp.records.bindEntries
import com.example.androidapp.records.chooseDay
import com.example.androidapp.records.showDay
import com.example.androidapp.returnToLogin
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Authors: bbcares1, f11620196-cell, Ryan, Junie and Imran
class DashboardFragment : Fragment(R.layout.fragment_dashboard) {
    private val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)
    private val records by viewModels<RecordsViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ui = FragmentDashboardBinding.bind(view)
        val nav = findNavController()
        ui.logRecord.setOnClickListener { nav.navigate(R.id.logRecordSheet) }
        ui.calendar.setOnClickListener { chooseDay() }
        ui.review.setOnClickListener { nav.navigate(R.id.goalReview) }
        ui.sleepCard.root.setOnClickListener { showRecords(Category.Sleep) }
        ui.exerciseCard.root.setOnClickListener { showRecords(Category.Exercise) }
        ui.nutritionCard.root.setOnClickListener { showRecords(Category.Nutrition) }
        ui.refreshToday.setOnClickListener { reload() }
        val today = LocalDate.now()
        ui.date.text = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH))
        val monday = today.minusDays(today.dayOfWeek.value - 1L)
        repeat(7) { index ->
            val date = monday.plusDays(index.toLong())
            val day = ItemDayBinding.inflate(layoutInflater, ui.week, true)
            day.weekday.text = date.dayOfWeek.name.take(1)
            day.number.text = getString(R.string.number_value, date.dayOfMonth)
            if (date == today) {
                day.number.setBackgroundResource(R.drawable.today)
                day.number.setTextColor(requireContext().getColor(R.color.lime))
            }
            day.root.contentDescription = date.toString()
            day.root.setOnClickListener { if (date == today) reload() else showDay(date) }
            day.root.isEnabled = date <= today
            if (date > today) day.root.alpha = 0.48f
        }
        bindEntries(ui.list, records, today) { message ->
            ui.empty.isVisible = message != null
            ui.empty.text = message?.let(::getString)
            ui.empty.setOnClickListener { reload() }
        }
        records.records.observe(viewLifecycleOwner) { state ->
            if (state !is RecordsState.Loading && dashboard.current.status != R.string.loading_records) {
                dashboard.refresh()
            }
        }
        dashboard.state.observe(viewLifecycleOwner) { state ->
            if (state.status == R.string.jwt_expired) {
                requireActivity().returnToLogin(state.status)
                return@observe
            }
            val failed = state.status == R.string.today_failed || state.status == R.string.no_store
            ui.dayStatus.isVisible = failed
            ui.dayStatus.setText(state.status)
            ui.refreshToday.isVisible = failed
            val goals = state.profile.goals
            ui.sleepCard.bindMetric(Metric.Sleep, state.totals?.sleepHours, goals)
            ui.exerciseCard.bindMetric(Metric.Exercise, state.totals?.exerciseMinutes?.toDouble(), goals)
            ui.nutritionCard.bindMetric(Metric.Nutrition, state.totals?.calories?.toDouble(), goals)
        }
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() = records.load()

    private fun showRecords(category: Category) {
        val args = Bundle().apply { putString("category", category.name) }
        findNavController().navigate(R.id.records, args, navOptions { launchSingleTop = true })
    }

    fun scrollToTop() {
        view?.let { FragmentDashboardBinding.bind(it).root.smoothScrollTo(0, 0) }
        reload()
    }
}
