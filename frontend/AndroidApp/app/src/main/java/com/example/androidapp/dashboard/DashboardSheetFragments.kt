package com.example.androidapp.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.returnToLogin
import com.example.androidapp.AccountActivity
import com.example.androidapp.R
import com.example.androidapp.api.UpdateProfileRequest
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.repository.ProfileRepository
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// Authors: bbcares1 and f11620196-cell
internal abstract class DashboardSheet(
    layout: Int
) : BottomSheetDialogFragment(layout) {

    protected val dashboard by navGraphViewModels<DashboardViewModel>(
        R.id.dashboard_graph
    )

    override fun onStart() {
        super.onStart()
        (requireDialog() as BottomSheetDialog).behavior.state =
            BottomSheetBehavior.STATE_EXPANDED
    }
}

// Authors: bbcares1, f11620196-cell and Tai Yu Ko
internal class ProfileFragment : DashboardSheet(R.layout.sheet_editor) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val profile = dashboard.current.profile
        val binding = SheetEditorBinding.bind(view)

        // Account button
        binding.accountButton.visibility = View.VISIBLE
        binding.accountButton.setOnClickListener {
            startActivity(
                Intent(
                    requireContext(),
                    AccountActivity::class.java
                )
            )
        }

        val repository = ProfileRepository(
            TokenStorage(requireContext())
        )

        // Load saved Profile and Daily Goals from Backend.
        binding.save.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val saved = repository.getProfile()

                val loadedProfile = if (saved != null) {
                    profile.copy(
                        name = saved.displayName ?: profile.name,
                        heightCm = saved.heightCm ?: 0.0,
                        weightKg = saved.weightKg ?: 0.0,
                        goals = DailyTotals(
                            saved.sleepGoalHours,
                            saved.exerciseGoalMinutes,
                            saved.nutritionGoalCalories
                        )
                    )
                } else {
                    profile
                }

                dashboard.saveProfile(loadedProfile)

                // Display Profile editor.
                binding.bindEditor(
                    loadedProfile,
                    DailyTotals(0.0, 0, 0),
                    editProfile = true
                ) { updatedProfile, _ ->

                    binding.save.isEnabled = false

                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            val request = UpdateProfileRequest(
                                displayName = updatedProfile.name,
                                heightCm = updatedProfile.heightCm,
                                weightKg = updatedProfile.weightKg,
                                sleepGoalHours =
                                    updatedProfile.goals.sleepHours,
                                exerciseGoalMinutes =
                                    updatedProfile.goals.exerciseMinutes,
                                nutritionGoalCalories =
                                    updatedProfile.goals.calories
                            )

                            // Save Profile and Daily Goals to Backend.
                            val savedProfile =
                                repository.saveProfile(request)

                            val confirmedProfile = updatedProfile.copy(
                                name = savedProfile.displayName
                                    ?: updatedProfile.name,
                                heightCm = savedProfile.heightCm
                                    ?: updatedProfile.heightCm,
                                weightKg = savedProfile.weightKg
                                    ?: updatedProfile.weightKg,
                                goals = DailyTotals(
                                    savedProfile.sleepGoalHours,
                                    savedProfile.exerciseGoalMinutes,
                                    savedProfile.nutritionGoalCalories
                                )
                            )

                            // Update Home after Backend success.
                            dashboard.saveProfile(confirmedProfile)

                            findNavController().popBackStack()

                        } catch (e: CancellationException) {
                            throw e

                        } catch (e: Exception) {
                            binding.save.isEnabled = true

                            Toast.makeText(
                                requireContext(),
                                "Unable to save profile: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Unable to load profile: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
