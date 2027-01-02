package com.example.androidapp.records

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.dashboard.DashboardViewModel
import com.example.androidapp.dashboard.SleepEditor
import com.example.androidapp.dashboard.Metric
import com.example.androidapp.databinding.FragmentRecordsBinding
import com.example.androidapp.exercise.ExerciseEditor
import com.example.androidapp.meals.MEALS_CHANGED
import com.example.androidapp.model.ExerciseRecord
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.returnToLogin
import com.google.android.material.tabs.TabLayout

// Authors: Junie, f11620196-cell and Imran
class RecordsFragment : Fragment(R.layout.fragment_records) {

    private val model by viewModels<RecordsViewModel>()

    private val dashboard by navGraphViewModels<DashboardViewModel>(
        R.id.dashboard_graph
    )

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val binding = FragmentRecordsBinding.bind(view)
        val adapter = RecordsAdapter { openEntry(it) }

        binding.list.adapter = adapter

        setUpTabs(binding)
        binding.calendar.setOnClickListener { chooseDay() }

        binding.retry.setOnClickListener {
            model.load()
        }

        // Sleep
        binding.addSleep.setOnClickListener {
            SleepEditor.open(childFragmentManager)
        }

        childFragmentManager.setFragmentResultListener(
            "sleepSaved",
            viewLifecycleOwner
        ) { _, _ ->
            model.load()
        }

        // Exercise: refresh after Create, Update or Delete
        childFragmentManager.setFragmentResultListener(
            "exerciseChanged",
            viewLifecycleOwner
        ) { _, _ ->
            model.load()
        }

        // Nutrition
        binding.addMeal.setOnClickListener {
            findNavController().navigate(R.id.mealForm)
        }

        // Exercise Create: open dialog directly
        binding.addExercise.setOnClickListener {
            ExerciseEditor.open(childFragmentManager)
        }

        fun render() = render(binding, adapter)

        model.filters.observe(viewLifecycleOwner) {
            render()
        }

        model.records.observe(viewLifecycleOwner) {
            render()
        }

        parentFragmentManager.setFragmentResultListener(
            MEALS_CHANGED,
            viewLifecycleOwner
        ) { _, _ ->
            model.load()
        }
    }

    override fun onStart() {
        super.onStart()
        model.load()
    }

    private fun setUpTabs(binding: FragmentRecordsBinding) {

        listOf(
            R.string.sleep,
            R.string.exercise,
            R.string.nutrition
        ).forEach { title ->
            binding.tabs.addTab(
                binding.tabs.newTab().setText(title),
                false
            )
        }

        binding.tabs.getTabAt(
            checkNotNull(model.filters.value).category.ordinal
        )?.select()

        binding.tabs.addOnTabSelectedListener(
            object : TabLayout.OnTabSelectedListener {

                override fun onTabSelected(tab: TabLayout.Tab) {
                    model.filter {
                        copy(category = Category.entries[tab.position])
                    }
                }

                override fun onTabUnselected(tab: TabLayout.Tab) = Unit

                override fun onTabReselected(tab: TabLayout.Tab) = Unit
            }
        )
    }

    private fun render(
        binding: FragmentRecordsBinding,
        adapter: RecordsAdapter
    ) {
        val filters = checkNotNull(model.filters.value)
        val state = checkNotNull(model.records.value)

        binding.addSleep.isVisible =
            filters.category == Category.Sleep

        binding.addMeal.isVisible =
            filters.category == Category.Nutrition

        binding.addExercise.isVisible =
            filters.category == Category.Exercise

        val items = if (state is RecordsState.Loaded) {
            buildRecordItems(
                requireContext(),
                state,
                filters,
                dashboard.current.profile.goals
            )
        } else {
            emptyList()
        }

        adapter.submitList(items)

        val empty = state is RecordsState.Loaded && items.isEmpty()
        binding.emptyIcon.isVisible = empty
        binding.emptyHint.isVisible = empty
        binding.list.isVisible = !empty
        if (empty) {
            val metric = Metric.entries[filters.category.ordinal]
            binding.emptyIcon.setImageResource(metric.icon)
            binding.emptyHint.setText(when (filters.category) {
                Category.Sleep -> R.string.empty_sleep
                Category.Exercise -> R.string.empty_exercise
                Category.Nutrition -> R.string.empty_meals
            })
        }
        val message = when {
            state is RecordsState.SignedOut -> {
                requireActivity().returnToLogin(R.string.jwt_expired)
                null
            }

            state is RecordsState.Loading ->
                R.string.loading_records

            state is RecordsState.Failed ->
                state.message

            empty -> when (filters.category) {
                Category.Sleep -> R.string.no_sleep
                Category.Exercise -> R.string.no_exercise
                Category.Nutrition -> R.string.no_meals
            }

            else -> null
        }

        binding.message.text = message?.let(::getString)
        binding.message.isVisible = message != null

        binding.retry.isVisible =
            state is RecordsState.Failed
    }

}

// Authors: Junie, Jia, f11620196-cell and Imran
internal fun Fragment.openEntry(entry: RecordItem.Entry) {
    when (val item = entry.open) {
        is Meal -> findNavController().navigate(R.id.mealForm, Bundle().apply { putSerializable("meal", item) })
        is ExerciseRecord -> ExerciseEditor.open(childFragmentManager, item)
        is WellnessRecord -> SleepEditor.open(childFragmentManager, item)
    }
}
