package com.example.androidapp.dashboard

import android.content.res.ColorStateList
import androidx.core.graphics.ColorUtils
import com.example.androidapp.R
import com.example.androidapp.databinding.CardMetricBinding
import com.example.androidapp.databinding.CardProfileBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

internal fun CardProfileBinding.bindProfile(profile: Profile) {
    val context = root.context
    val pattern = if (context.resources.configuration.screenWidthDp < 370) "EEE, d MMM" else "EEEE, d MMMM"
    avatar.clipToOutline = true
    greeting.text = context.getString(R.string.greeting, profile.name)
    date.text = LocalDate.now().format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
    heightValue.text = context.getString(R.string.metric_value, profile.heightCm.display(), "cm")
    weightValue.text = context.getString(R.string.metric_value, profile.weightKg.display(), "kg")
    bmiValue.text = profile.bmi.display()
}

internal fun CardMetricBinding.bindMetric(metric: Metric, totals: DailyTotals, goals: DailyTotals) {
    val context = root.context
    val value = metric.value(totals)
    val target = metric.value(goals)
    val progress = value / target
    val color = context.getColor(metric.color)
    val tint = ColorUtils.blendARGB(context.getColor(R.color.surface), color, 0.14f)

    title.setText(metric.title)
    amount.text = value.display()
    unit.text = metric.unit
    goal.text = context.getString(R.string.metric_goal, target.display(), metric.unit)
    icon.setImageResource(metric.icon)
    icon.imageTintList = ColorStateList.valueOf(color)
    icon.backgroundTintList = ColorStateList.valueOf(tint)

    // Only the ring stops at 100%. The label can show an exceeded goal.
    ring.setIndicatorColor(color)
    ring.trackColor = tint
    ring.progress = (progress.coerceAtMost(1.0) * ring.max).roundToInt()
    percentage.text = context.getString(R.string.percentage, (progress * 100).roundToInt())
}
