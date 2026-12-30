
package com.example.androidapp.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.annotation.LayoutRes
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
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
    @LayoutRes layout: Int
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

// Authors: bbcares1 and f11620196-cell
internal class ProfileFragment : EditorSheet(editProfile = true)

// Authors: bbcares1 and f11620196-cell
internal class LogRecordFragment : EditorSheet(editProfile = false)

// Authors: bbcares1, f11620196-cell and Tai Yu Ko
internal abstract class EditorSheet(
    private val editProfile: Boolean
) : DashboardSheet(R.layout.sheet_editor) {

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val (profile, summary) = dashboard.current

        val totals = DailyTotals(
            summary?.sleepHours ?: 0.0,
            summary?.exerciseMinutes ?: 0,
            summary?.calories ?: 0
        )

        val binding = SheetEditorBinding.bind(view)

        // Only ProfileFragment displays the Account button.
        if (editProfile) {
            binding.accountButton.visibility = View.VISIBLE

            binding.accountButton.setOnClickListener {
                startActivity(
                    Intent(
                        requireContext(),
                        AccountActivity::class.java
                    )
                )
            }
        }

        // Reuse the team's existing Retrofit and JWT architecture.
        val repository = if (editProfile) {
            ProfileRepository(
                TokenStorage(requireContext())
            )
        } else {
            null
        }

        var isSaving = false

        // Bind Profile data and handle the Save button.
        fun showEditor(loadedProfile: Profile) {

            binding.bindEditor(
                loadedProfile,
                totals,
                editProfile
            ) { updatedProfile, updatedTotals ->
                if (isSaving) return@bindEditor

                // Preserve LogRecordFragment behavior.
                if (!editProfile) {
                    dashboard.save(
                        updatedProfile,
                        updatedTotals,
                        preview = true
                    )

                    findNavController().popBackStack()
                    return@bindEditor
                }

                isSaving = true
                binding.save.isEnabled = false
                listOf(
                    binding.firstName,
                    binding.heightCm,
                    binding.weightKg,
                    binding.sleepHours,
                    binding.exerciseMinutes,
                    binding.calories
                ).forEach { it.isEnabled = false }

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val request = UpdateProfileRequest(
                            displayName = updatedProfile.name,
                            heightCm = updatedProfile.heightCm,
                            weightKg = updatedProfile.weightKg,
                            sleepGoalHours = updatedProfile.goals.sleepHours,
                            exerciseGoalMinutes = updatedProfile.goals.exerciseMinutes,
                            calorieGoalKcal = updatedProfile.goals.calories
                        )

                        // PUT /api/profile/me
                        val saved = requireNotNull(repository)
                            .saveProfile(request)


                        // Use confirmed Backend values.
                        val confirmedProfile = updatedProfile.copy(
                            name = saved.displayName
                                ?: updatedProfile.name,
                            heightCm = saved.heightCm
                                ?: updatedProfile.heightCm,
                            weightKg = saved.weightKg
                                ?: updatedProfile.weightKg
                        )

                        // Update Android UI after Backend success.
                        dashboard.save(
                            confirmedProfile,
                            updatedTotals,
                            preview = false
                        )

                        // Close the Bottom Sheet.
                        findNavController().popBackStack()

                    } catch (e: CancellationException) {
                        throw e

                    } catch (e: Exception) {
                        isSaving = false
                        listOf(
                            binding.firstName,
                            binding.heightCm,
                            binding.weightKg,
                            binding.sleepHours,
                            binding.exerciseMinutes,
                            binding.calories
                        ).forEach { it.isEnabled = true }
                        binding.save.isEnabled = true

                        Toast.makeText(
                            requireContext(),
                            "Unable to save profile: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

        // ProfileFragment: load saved data from MySQL.
        if (editProfile) {

            binding.save.isEnabled = false

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    // GET /api/profile/me
                    val saved = requireNotNull(repository)
                        .getProfile()

                    val loadedProfile = if (saved != null) {
                        profile.copy(
                            name = saved.displayName ?: profile.name,
                            heightCm = saved.heightCm ?: 0.0,
                            weightKg = saved.weightKg ?: 0.0,
                            goals = DailyTotals(
                                saved.sleepGoalHours ?: profile.goals.sleepHours,
                                saved.exerciseGoalMinutes ?: profile.goals.exerciseMinutes,
                                saved.calorieGoalKcal ?: profile.goals.calories
                            )
                        )
                    } else {
                        profile
                    }

                    dashboard.save(
                        loadedProfile,
                        totals,
                        preview = false
                    )

                    showEditor(loadedProfile)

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

        } else {
            // LogRecordFragment does not require Profile API.
            showEditor(profile)
        }
    }
}
