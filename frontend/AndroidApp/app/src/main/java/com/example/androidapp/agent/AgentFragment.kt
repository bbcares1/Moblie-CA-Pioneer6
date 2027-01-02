package com.example.androidapp.agent

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.dashboard.DashboardViewModel
import com.example.androidapp.dashboard.Metric
import com.example.androidapp.dashboard.display
import com.example.androidapp.databinding.AgentMetricBinding
import com.example.androidapp.databinding.AgentRecommendationBinding
import com.example.androidapp.databinding.FragmentAgentBinding
import com.example.androidapp.returnToLogin
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

// Author: Imran
class AgentFragment : Fragment(R.layout.fragment_agent) {
    private val model by viewModels<AgentViewModel>()
    private val dashboard by navGraphViewModels<DashboardViewModel>(R.id.dashboard_graph)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ui = FragmentAgentBinding.bind(view)
        val nav = findNavController()
        val history = nav.currentDestination?.id == R.id.savedRecommendations
        ui.title.setText(if (history) R.string.agent_saved else R.string.agent_review)
        ui.saved.isVisible = !history
        ui.saved.setOnClickListener { nav.navigate(R.id.savedRecommendations) }
        ui.back.setOnClickListener { nav.popBackStack() }
        ui.save.setOnClickListener { model.decide(true) }
        if (model.state.value == null) model.load(dashboard.current.profile.goals, history)

        model.state.observe(viewLifecycleOwner) { state ->
            val review = state.review
            ui.loading.isVisible = state.busy
            ui.metrics.isVisible = review != null
            ui.save.isVisible = review?.proposalId != null && state.approved == null && state.error == null
            ui.save.isEnabled = !state.busy
            ui.secondary.isEnabled = !state.busy
            ui.secondary.isVisible = !history && review != null || state.error != null
            ui.result.isVisible = state.history.isNullOrEmpty()
            ui.suggestion.isVisible = false
            ui.summary.isVisible = false
            ui.headline.isVisible = state.history == null
            ui.detail.isVisible = !state.busy && state.history.isNullOrEmpty()

            if (review != null) {
                bindMetric(ui.sleep, Metric.Sleep, review.sleep)
                bindMetric(ui.exercise, Metric.Exercise, review.exercise)
                ui.checks.text = review.checks.joinToString(" → ")
            }
            when {
                state.error == R.string.jwt_expired -> requireActivity().returnToLogin(R.string.jwt_expired)
                state.error != null -> {
                    ui.headline.setText(R.string.agent_error)
                    ui.detail.setText(state.error)
                    if (review == null) {
                        ui.secondary.setText(R.string.agent_retry)
                        ui.secondary.setOnClickListener { model.load(dashboard.current.profile.goals, history) }
                    } else openSaved(ui)
                }
                state.busy -> ui.headline.setText(when {
                    history -> R.string.agent_loading_saved
                    review != null -> R.string.agent_confirming
                    else -> R.string.agent_loading
                })
                state.history != null -> {
                    ui.detail.setText(R.string.agent_empty)
                    showHistory(ui, state.history)
                }
                state.approved != null -> {
                    ui.headline.setText(if (state.approved) R.string.agent_confirmed else R.string.agent_dismissed)
                    ui.detail.isVisible = state.approved
                    ui.detail.text = review?.advice
                    openSaved(ui)
                }
                review != null -> showReview(ui, review)
            }
        }
    }

    private fun showReview(ui: FragmentAgentBinding, review: Review) {
        if (review.proposalId != null) {
            val metric = if (review.category == "Sleep") Metric.Sleep else Metric.Exercise
            val values = if (metric == Metric.Sleep) review.sleep else review.exercise
            ui.suggestion.isVisible = true
            ui.suggestion.setCompoundDrawablesRelativeWithIntrinsicBounds(metric.icon, 0, 0, 0)
            val average = values.average
            ui.headline.text = if (average != null) {
                getString(R.string.shortfall, (values.goal - average).display(), metric.unit)
            } else getString(R.string.agent_next)
            val advice = review.advice.orEmpty()
            ui.detail.text = advice.substringAfter(". ")
            ui.summary.text = advice.substringBefore(". ", "").let { if (it.isEmpty()) "" else "$it." }
            ui.summary.isVisible = ui.summary.text.isNotEmpty()
            ui.secondary.setText(R.string.agent_dismiss)
            ui.secondary.setOnClickListener { model.decide(false) }
            return
        }
        val metrics = listOf(review.sleep, review.exercise)
        val (heading, detail) = when {
            metrics.any { it.records.size < 3 } -> R.string.agent_need to R.string.agent_need_note
            metrics.all { (it.average ?: 0.0) >= it.goal } -> R.string.agent_good to R.string.agent_good_note
            else -> R.string.agent_no_action to R.string.agent_no_action_note
        }
        ui.headline.setText(heading)
        ui.detail.setText(detail)
        openSaved(ui)
    }

    private fun openSaved(ui: FragmentAgentBinding) {
        ui.secondary.setText(R.string.agent_open_saved)
        ui.secondary.setOnClickListener { findNavController().navigate(R.id.savedRecommendations) }
    }

    private fun bindMetric(ui: AgentMetricBinding, metric: Metric, check: GoalCheck) {
        val color = requireContext().getColor(metric.color)
        ui.icon.setImageResource(metric.icon)
        ui.icon.setColorFilter(color)
        ui.name.setText(metric.title)
        ui.average.setTextColor(color)
        ui.average.text = check.average?.let { getString(R.string.agent_avg, it.display(), metric.unit) }
            ?: getString(R.string.agent_nodata)
        ui.goal.text = getString(R.string.agent_goal, check.goal.display(), metric.unit)
        ui.count.text = getString(R.string.agent_window, check.records.size, check.days)
    }

    private fun showHistory(ui: FragmentAgentBinding, items: List<Recommendation>) {
        ui.history.removeAllViews()
        val date = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
        val clock = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
        var previousDay = ""
        for (item in items) {
            val card = AgentRecommendationBinding.inflate(layoutInflater, ui.history, true)
            val saved = LocalDateTime.parse(item.savedAtUtc.removeSuffix("Z")).atOffset(ZoneOffset.UTC)
            val local = saved.atZoneSameInstant(ZoneId.systemDefault())
            val day = local.format(date)
            card.day.isVisible = previousDay != day
            card.day.text = day
            previousDay = day
            card.heading.text = item.category
            val icon = if (item.category == "Sleep") Metric.Sleep.icon else Metric.Exercise.icon
            card.heading.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0)
            card.time.text = local.format(clock)
            card.advice.text = item.advice.substringAfter(". ")
            card.summary.text = item.advice.substringBefore(". ", "").let { if (it.isEmpty()) "" else "$it." }
            card.summary.isVisible = card.summary.text.isNotEmpty()
        }
    }
}
