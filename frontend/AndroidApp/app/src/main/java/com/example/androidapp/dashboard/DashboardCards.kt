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

// Authors: bbcares1 and Ryan
internal fun CardProfileBinding.bindProfile(profile: Profile) {
    val context = root.context
    val pattern = if (context.resources.configuration.screenWidthDp < 370) "EEE, d MMM" else "EEEE, d MMMM"
    date.text = LocalDate.now().format(DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
    avatar.clipToOutline = true
    greeting.text = if (profile.name.isBlank()) context.getString(R.string.app_name)
        else context.getString(R.string.greeting, profile.name)
    if (profile.heightCm <= 0 || profile.weightKg <= 0) {
        heightValue.setText(R.string.unset)
        weightValue.setText(R.string.unset)
        bmiValue.setText(R.string.unset)
    } else {
        heightValue.text = context.getString(R.string.metric_value, profile.heightCm.display(), "cm")
        weightValue.text = context.getString(R.string.metric_value, profile.weightKg.display(), "kg")
        bmiValue.text = profile.bmi.display()
    }
}

// Authors: bbcares1 and Ryan
internal fun CardMetricBinding.bindMetric(metric: Metric, value: Double?, goals: DailyTotals) {
    val context = root.context
    val target = metric.value(goals)
    val progress = (value ?: 0.0) / target
    val color = context.getColor(metric.color)
    val tint = ColorUtils.blendARGB(context.getColor(R.color.surface), color, 0.14f)

    title.setText(metric.title)
    amount.text = if (value == null) context.getString(R.string.unset) else value.display()
    unit.text = metric.unit
    goal.text = context.getString(R.string.metric_goal, target.display(), metric.unit)
    icon.setImageResource(metric.icon)
    icon.imageTintList = ColorStateList.valueOf(color)
    icon.backgroundTintList = ColorStateList.valueOf(tint)

    // Only the ring stops at 100%. The label can show an exceeded goal.
    ring.setIndicatorColor(color)
    ring.trackColor = tint
    ring.progress = (progress.coerceAtMost(1.0) * ring.max).roundToInt()
    percentage.text = if (value == null) "" else context.getString(R.string.percentage, (progress * 100).roundToInt())
}
