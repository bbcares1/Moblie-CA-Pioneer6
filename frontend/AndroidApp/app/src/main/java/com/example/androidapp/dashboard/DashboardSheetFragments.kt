
package com.example.androidapp.dashboard

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import androidx.annotation.LayoutRes
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.databinding.SheetHistoryBinding
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.repository.WellnessRepository
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.time.LocalDate
import kotlinx.coroutines.launch

internal abstract class DashboardSheet(@LayoutRes layout: Int) :
    BottomSheetDialogFragment(layout) {

    protected val dashboard by navGraphViewModels<DashboardViewModel>(
        R.id.dashboard_graph
    )

    override fun onStart() {
        super.onStart()
        (requireDialog() as BottomSheetDialog).behavior.state =
            BottomSheetBehavior.STATE_EXPANDED
    }
}

internal class RecordsFragment : HistorySheet(meals = false)

internal class MealsFragment : HistorySheet(meals = true)

internal abstract class HistorySheet(
    private val meals: Boolean
) : DashboardSheet(R.layout.sheet_history) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = SheetHistoryBinding.bind(view)
        val repository = WellnessRepository()

        var allRecords: List<WellnessRecord> = emptyList()
        var allMeals: List<Meal> = emptyList()

        var fromDate: LocalDate? = null
        var toDate: LocalDate? = null
        var newestFirst = true

        binding.title.setText(
            if (meals) R.string.meals else R.string.records
        )

        binding.subtitle.text = getString(R.string.loading_records)

        // Filter records
        fun applyFilters() {
            val keyword = binding.searchInput.text
                .toString()
                .trim()

            if (meals) {
                val filteredMeals = allMeals.filter { meal ->

                    val date = runCatching {
                        LocalDate.parse(meal.date.take(10))
                    }.getOrNull()

                    val matchesDate = date != null &&
                            (fromDate?.let { date >= it } ?: true) &&
                            (toDate?.let { date <= it } ?: true)

                    val matchesKeyword =
                        meal.name.contains(keyword, ignoreCase = true)

                    matchesDate && matchesKeyword
                }

                binding.bindMealHistory(
                    meals = filteredMeals,
                    dailyGoal = dashboard.current.profile.goals.calories,
                    newestFirst = newestFirst,
                    showDailyTotal = keyword.isBlank()
                )

            } else {
                val filteredRecords = allRecords.filter { record ->

                    val date = runCatching {
                        LocalDate.parse(record.date.take(10))
                    }.getOrNull()

                    val matchesDate = date != null &&
                            (fromDate?.let { date >= it } ?: true) &&
                            (toDate?.let { date <= it } ?: true)

                    val searchableText = listOfNotNull(
                        record.activity,
                        record.notes,
                        if (record.sleepHours != null) {
                            getString(R.string.sleep_keyword)
                        } else {
                            null
                        }
                    ).joinToString(" ")

                    val matchesKeyword =
                        searchableText.contains(keyword, ignoreCase = true)

                    matchesDate && matchesKeyword
                }

                binding.bindRecordHistory(
                    records = filteredRecords,
                    sleepGoal = dashboard.current.profile.goals.sleepHours,
                    exerciseGoal = dashboard.current.profile.goals.exerciseMinutes,
                    newestFirst = newestFirst
                )
            }
        }

        // Date picker
        fun showDatePicker(
            initialDate: LocalDate?,
            onSelected: (LocalDate) -> Unit
        ) {
            val date = initialDate ?: LocalDate.now()

            DatePickerDialog(
                requireContext(),
                { _, year, month, day ->
                    onSelected(LocalDate.of(year, month + 1, day))
                },
                date.year,
                date.monthValue - 1,
                date.dayOfMonth
            ).show()
        }

        binding.startDate.setOnClickListener {
            showDatePicker(fromDate) { selectedDate ->
                fromDate = selectedDate
                binding.startDate.text = selectedDate.toString()
                applyFilters()
            }
        }

        binding.endDate.setOnClickListener {
            showDatePicker(toDate) { selectedDate ->
                toDate = selectedDate
                binding.endDate.text = selectedDate.toString()
                applyFilters()
            }
        }

        // Sorting
        binding.sortOrder.text = getString(R.string.newest_first)

        binding.sortOrder.setOnClickListener {
            newestFirst = !newestFirst

            binding.sortOrder.text = getString(
                if (newestFirst) {
                    R.string.newest_first
                } else {
                    R.string.oldest_first
                }
            )

            applyFilters()
        }

        // Clear filters
        binding.clearFilters.setOnClickListener {
            fromDate = null
            toDate = null

            binding.startDate.setText(R.string.from_date)
            binding.endDate.setText(R.string.to_date)
            binding.searchInput.setText("")

            applyFilters()
        }

        binding.searchInput.doAfterTextChanged {
            applyFilters()
        }

        binding.editToday.setOnClickListener {
            findNavController().navigate(R.id.editTodayFromHistory)
        }

        // Retrieve data from backend
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                if (meals) {
                    allMeals = repository.getMeals(1)
                } else {
                    val sleepRecords =
                        repository.getSleepRecords(1)

                    val exerciseRecords =
                        repository.getExerciseRecords(1)

                    allRecords = sleepRecords + exerciseRecords
                }

                binding.subtitle.text = getString(
                    if (meals) {
                        R.string.nutrition_history
                    } else {
                        R.string.sleep_exercise_history
                    }
                )

                applyFilters()

            } catch (e: Exception) {
                binding.subtitle.text = getString(
                    R.string.unable_to_load_records,
                    e.message ?: ""
                )
            }
        }
    }
}

internal class ProfileFragment : EditorSheet(editProfile = true)

internal class LogRecordFragment : EditorSheet(editProfile = false)

internal abstract class EditorSheet(
    private val editProfile: Boolean
) : DashboardSheet(R.layout.sheet_editor) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val (profile, totals) = dashboard.current

        SheetEditorBinding.bind(view).bindEditor(
            profile,
            totals,
            editProfile
        ) { updatedProfile, updatedTotals ->

            dashboard.save(updatedProfile, updatedTotals)

            findNavController().popBackStack()
        }
    }
}
