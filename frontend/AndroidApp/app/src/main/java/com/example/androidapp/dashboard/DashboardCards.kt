package com.example.androidapp.dashboard

import com.example.androidapp.R
import com.example.androidapp.databinding.CardMetricBinding
import com.example.androidapp.databinding.CardProfileBinding
import kotlin.math.roundToInt

// Authors: bbcares1, Ryan and Imran
internal fun CardProfileBinding.bindProfile(profile: Profile) {
    val context = root.context
    val missing = context.getString(R.string.unset)
    greeting.text = profile.name.ifBlank { missing }
    heightValue.text = if (profile.heightCm > 0) context.getString(R.string.metric_value, profile.heightCm.display(), "cm") else missing
    weightValue.text = if (profile.weightKg > 0) context.getString(R.string.metric_value, profile.weightKg.display(), "kg") else missing
    bmiValue.text = if (profile.bmi > 0) profile.bmi.display() else missing
}

// Authors: bbcares1, Ryan and Imran
internal fun CardMetricBinding.bindMetric(metric: Metric, value: Double?, goals: DailyTotals) {
    val context = root.context
    val target = metric.value(goals)
    title.setText(metric.title)
    amount.text = value?.display() ?: context.getString(R.string.unset)
    unit.text = metric.unit
    val label = if (metric == Metric.Nutrition) R.string.metric_target else R.string.metric_goal
    goal.text = context.getString(label, target.display(), metric.unit)
    icon.setImageResource(metric.icon)
    progress.progress = (((value ?: 0.0) / target) * 100).roundToInt().coerceIn(0, 100)
}
