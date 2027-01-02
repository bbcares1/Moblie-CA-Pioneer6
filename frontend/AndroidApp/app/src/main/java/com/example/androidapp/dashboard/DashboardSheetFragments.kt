package com.example.androidapp.dashboard

import android.content.DialogInterface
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
import com.example.androidapp.repository.SessionExpiredException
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

// Authors: bbcares1, f11620196-cell, Tai Yu Ko and Ryan
internal class ProfileFragment : DashboardSheet(R.layout.sheet_editor) {
    private var isSaving = false

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)
        isSaving = false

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

        fun showEditor(loadedProfile: Profile, draft: ProfileEditorDraft?) {
            binding.bindEditor(
                loadedProfile,
                DailyTotals(0.0, 0, 0),
                editProfile = true,
                onSave = { updatedProfile, _ ->
                    if (isSaving) return@bindEditor

                    isSaving = true
                    setProfileInputsEnabled(binding, false)

                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            val request = UpdateProfileRequest(
                                displayName = updatedProfile.name,
                                heightCm = updatedProfile.heightCm,
                                weightKg = updatedProfile.weightKg,
                                sleepGoalHours = updatedProfile.goals.sleepHours,
                                exerciseGoalMinutes = updatedProfile.goals.exerciseMinutes,
                                nutritionGoalCalories = updatedProfile.goals.calories
                            )

                            val savedProfile = repository.saveProfile(request)
                            val confirmedProfile = updatedProfile.copy(
                                name = savedProfile.displayName ?: updatedProfile.name,
                                heightCm = savedProfile.heightCm ?: updatedProfile.heightCm,
                                weightKg = savedProfile.weightKg ?: updatedProfile.weightKg,
                                goals = DailyTotals(
                                    savedProfile.sleepGoalHours,
                                    savedProfile.exerciseGoalMinutes,
                                    savedProfile.nutritionGoalCalories
                                )
                            )

                            dashboard.saveProfile(confirmedProfile)
                            dashboard.clearProfileDraft()
                            findNavController().popBackStack()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: SessionExpiredException) {
                            requireActivity().returnToLogin(R.string.jwt_expired)
                        } catch (e: Exception) {
                            isSaving = false
                            setProfileInputsEnabled(binding, true)
                            Toast.makeText(
                                requireContext(),
                                "Unable to save profile: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                draft = draft,
                onDraftChanged = dashboard::saveProfileDraft
            )
        }

        val existingDraft = dashboard.currentProfileDraft
        if (existingDraft != null) {
            showEditor(profile, existingDraft)
        } else {
            binding.save.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val saved = repository.getProfile()

                    // A response from an earlier load must not replace a draft.
                    dashboard.currentProfileDraft?.let { draft ->
                        showEditor(profile, draft)
                        return@launch
                    }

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
                    showEditor(loadedProfile, null)

                } catch (e: CancellationException) {
                    throw e
                } catch (_: SessionExpiredException) {
                    requireActivity().returnToLogin(R.string.jwt_expired)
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

    override fun onCancel(dialog: DialogInterface) {
        dashboard.clearProfileDraft()
        super.onCancel(dialog)
    }

    override fun onDismiss(dialog: DialogInterface) {
        if (activity?.isChangingConfigurations == false) {
            dashboard.clearProfileDraft()
        }
        super.onDismiss(dialog)
    }

    private fun setProfileInputsEnabled(
        binding: SheetEditorBinding,
        enabled: Boolean
    ) {
        listOf(
            binding.firstName,
            binding.heightCm,
            binding.weightKg,
            binding.sleepHours,
            binding.exerciseMinutes,
            binding.calories
        ).forEach { it.isEnabled = enabled }
        binding.save.isEnabled = enabled
    }
}
