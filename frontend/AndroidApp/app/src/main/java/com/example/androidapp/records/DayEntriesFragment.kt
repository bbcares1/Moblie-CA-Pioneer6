package com.example.androidapp.records

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import androidx.recyclerview.widget.RecyclerView
import com.example.androidapp.R
import com.example.androidapp.databinding.FragmentDayBinding
import com.example.androidapp.meals.MEALS_CHANGED
import com.example.androidapp.returnToLogin
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Author: Imran
internal fun Fragment.chooseDay(selected: LocalDate = LocalDate.now()) {
    DatePickerDialog(requireContext(), { _, y, m, d -> showDay(LocalDate.of(y, m + 1, d)) },
        selected.year, selected.monthValue - 1, selected.dayOfMonth
    ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
}

// Author: Imran
internal fun Fragment.showDay(day: LocalDate) {
    val nav = findNavController()
    if (day == LocalDate.now()) {
        nav.popBackStack(R.id.home, false)
    } else {
        val args = Bundle().apply { putString("date", day.toString()) }
        val options = navOptions {
            if (nav.currentDestination?.id == R.id.dayEntries) popUpTo(R.id.dayEntries) { inclusive = true }
        }
        nav.navigate(R.id.dayEntries, args, options)
    }
}

// Author: Imran
internal fun Fragment.bindEntries(
    list: RecyclerView, model: RecordsViewModel, date: LocalDate, onStatus: (Int?) -> Unit
) {
    val adapter = RecordsAdapter { openEntry(it) }
    list.adapter = adapter
    model.records.observe(viewLifecycleOwner) { state ->
        when (state) {
            is RecordsState.Loaded -> {
                val entries = state.entriesOn(requireContext(), date)
                adapter.submitList(entries)
                onStatus(if (entries.isEmpty()) R.string.empty_day else null)
            }
            RecordsState.Loading -> onStatus(R.string.loading_records)
            RecordsState.SignedOut -> requireActivity().returnToLogin(R.string.jwt_expired)
            is RecordsState.Failed -> {
                adapter.submitList(emptyList())
                onStatus(state.message)
            }
        }
    }
    for (key in listOf("sleepSaved", "exerciseChanged")) {
        childFragmentManager.setFragmentResultListener(key, viewLifecycleOwner) { _, _ -> model.load() }
    }
    parentFragmentManager.setFragmentResultListener(MEALS_CHANGED, viewLifecycleOwner) { _, _ -> model.load() }
}

// Author: Imran
class DayEntriesFragment : Fragment(R.layout.fragment_day) {
    private val model by viewModels<RecordsViewModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ui = FragmentDayBinding.bind(view)
        val day = LocalDate.parse(requireArguments().getString("date"))
        ui.title.text = day.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH))
        ui.calendar.setOnClickListener { chooseDay(day) }
        ui.back.setOnClickListener { findNavController().popBackStack() }
        ui.today.setOnClickListener { showDay(LocalDate.now()) }
        bindEntries(ui.list, model, day) { message ->
            ui.message.isVisible = message != null
            ui.message.text = message?.let(::getString)
        }
        model.load()
    }
}
