package com.example.androidapp.records

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.R
import com.example.androidapp.UpdateActivity
import com.example.androidapp.dashboard.DashboardViewModel
import com.example.androidapp.databinding.FragmentRecordsBinding
import com.example.androidapp.meals.MEALS_CHANGED
import com.example.androidapp.model.ExerciseRecord
import com.example.androidapp.model.Meal
import com.example.androidapp.model.WellnessRecord
import com.example.androidapp.returnToLogin
import com.google.android.material.tabs.TabLayout
import java.time.LocalDate

// Authors: Junie and f11620196-cell
class RecordsFragment : Fragment(R.layout.fragment_records) {

    private val model by viewModels<RecordsViewModel>()

    private val dashboard by navGraphViewModels<DashboardViewModel>(
        R.id.dashboard_graph
    )

    // Reload records after a successful Create, Update or Delete
    private val editRecord = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            model.load()
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val binding = FragmentRecordsBinding.bind(view)
        val adapter = RecordsAdapter(::open)

        binding.list.adapter = adapter

        setUpTabs(binding)

        binding.retry.setOnClickListener {
            model.load()
        }

        binding.addMeal.setOnClickListener {
            findNavController().navigate(R.id.mealForm)
        }

        // Exercise Create button
        binding.addExercise.setOnClickListener {
            addExercise()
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

        val message = when {
            state is RecordsState.SignedOut -> {
                requireActivity().returnToLogin(R.string.jwt_expired)
                null
            }

            state is RecordsState.Loading ->
                R.string.loading_records

            state is RecordsState.Failed ->
                state.message

            items.isEmpty() ->
                R.string.no_records_found

            else -> null
        }

        binding.message.text = message?.let(::getString)
        binding.message.isVisible = message != null

        binding.retry.isVisible =
            state is RecordsState.Failed
    }

    private fun open(entry: RecordItem.Entry) {

        when (val item = entry.open) {

            is Meal -> {
                val nav = findNavController()

                if (nav.currentDestination?.id == R.id.records) {
                    nav.navigate(
                        R.id.mealDetails,
                        Bundle().apply {
                            putSerializable("meal", item)
                        }
                    )
                }
            }

            is ExerciseRecord -> {
                editExercise(item)
            }

            is WellnessRecord -> {
                if (item.sleepHours != null) {
                    editSleep(item)
                }
            }
        }
    }

    private fun editSleep(record: WellnessRecord) {

        editRecord.launch(
            Intent(requireContext(), UpdateActivity::class.java).apply {
                putExtra("recordId", record.id)
                putExtra("recordType", "sleep")
                putExtra("date", record.date)
                record.sleepHours?.let {
                    putExtra("sleepHours", it)
                }
            }
        )
    }

    private fun editExercise(record: ExerciseRecord) {

        editRecord.launch(
            Intent(requireContext(), UpdateActivity::class.java).apply {
                putExtra("recordId", record.id)
                putExtra("recordType", "exercise")
                putExtra("date", record.date)
                putExtra("activity", record.activity)
                putExtra("exerciseMinutes", record.exerciseMinutes)
                putExtra("notes", record.notes)
            }
        )
    }

    private fun addExercise() {

        editRecord.launch(
            Intent(requireContext(), UpdateActivity::class.java).apply {
                putExtra("recordId", -1)
                putExtra("recordType", "exercise")
                putExtra("date", LocalDate.now().toString())
            }
        )
    }
}
