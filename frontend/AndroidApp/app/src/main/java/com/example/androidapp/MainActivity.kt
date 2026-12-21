package com.example.androidapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.example.androidapp.databinding.ActivityMainBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {                                                   // Ryan | XML wellness dashboard.
    private lateinit var binding: ActivityMainBinding                               // Generated from activity_main.xml.
    private val today = LocalDate.now()                                             // Use the phone's local date.
    private var selected = today                                                    // Start on today's summary.

    private data class Day(val sleep: Int?, val activity: Int?, val minutes: Int?)  // Durations use minutes. Activity is a string resource.

    private fun preview(date: LocalDate): Day {                                     // Replace this function once the team's records API is ready.
        if (!BuildConfig.DEBUG) return Day(null, null, null)                        // Keep sample data out of the release display.
        return when (date) {
            today -> Day(450, R.string.walk, 35)                                    // Both records are present.
            today.minusDays(1) -> Day(405, null, null)                              // Sleep only.
            today.minusDays(2) -> Day(null, R.string.cycle, 25)                     // Exercise only.
            else -> Day(null, null, null)                                           // No entries for this date.
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)                       // Inflate the XML once.
        setContentView(binding.root)
        val day = savedInstanceState?.getLong("date", today.toEpochDay())           // Restore the selection after rotation.
        if (day != null) selected = LocalDate.ofEpochDay(day)
        binding.previous.setOnClickListener { showDay(selected.minusDays(1)) }
        binding.next.setOnClickListener { showDay(selected.plusDays(1)) }
        binding.today.setOnClickListener { showDay(today) }
        if (BuildConfig.DEBUG) {
            binding.previewNotice.visibility = View.VISIBLE                         // Make the sample status explicit.
            binding.jwtDemoButton.visibility = View.VISIBLE
            binding.jwtDemoButton.setOnClickListener {
                val screen = "$packageName.jwt.JwtLoginActivity"                    // Debug-only login stays separate.
                startActivity(Intent().setClassName(this, screen))
            }
        }
        showDay(selected)
    }

    private fun showDay(date: LocalDate) {
        selected = date
        val entry = preview(date)
        binding.date.text = date.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
        binding.next.isEnabled = date < today                                       // Stop at today.
        binding.today.isEnabled = date != today
        binding.sleep.text = entry.sleep?.let { getString(R.string.sleep_duration, it / 60, it % 60) }
            ?: getString(R.string.no_sleep)
        binding.exercise.text = entry.minutes?.let { getString(R.string.exercise_duration, it) }
            ?: getString(R.string.no_exercise)
        binding.activity.text = entry.activity?.let { getString(it) }.orEmpty()
        binding.activity.visibility = if (entry.activity == null) View.GONE else View.VISIBLE
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("date", selected.toEpochDay())
        super.onSaveInstanceState(outState)
    }
}
