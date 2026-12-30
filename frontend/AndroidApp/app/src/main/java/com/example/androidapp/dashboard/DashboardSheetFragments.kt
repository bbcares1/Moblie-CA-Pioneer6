package com.example.androidapp.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.annotation.LayoutRes
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.AccountActivity
import com.example.androidapp.R
import com.example.androidapp.api.ExerciseRequest
import com.example.androidapp.api.UpdateProfileRequest
import com.example.androidapp.databinding.SheetEditorBinding
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.repository.ExerciseRepository
import com.example.androidapp.repository.ProfileRepository
import com.example.androidapp.repository.SessionExpiredException
import com.example.androidapp.returnToLogin
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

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

        // Reuse the existing Profile API.
        val repository = if (editProfile) {
            ProfileRepository(TokenStorage(requireContext()))
        } else {
            null
        }

        // Bind editor and handle saving.
        fun showEditor(loadedProfile: Profile) {

            binding.bindEditor(
                loadedProfile,
                totals,
                editProfile
            ) { updatedProfile, updatedTotals ->

                if (!editProfile) {

                    // Save Exercise only.
                    viewLifecycleOwner.lifecycleScope.launch {

                        binding.save.isEnabled = false

                        try {
                            if (updatedTotals.exerciseMinutes > 0) {

                                val storage = TokenStorage(requireContext())
                                val exerciseRepository =
                                    ExerciseRepository(storage)

                                val request = ExerciseRequest(
                                    date = LocalDate.now().toString(),
                                    activity = null,
                                    exerciseMinutes =
                                        updatedTotals.exerciseMinutes,
                                    notes = "Daily log"
                                )

                                exerciseRepository.createExercise(request)
                            }

                            findNavController().popBackStack()

                        } catch (_: SessionExpiredException) {

                            requireActivity().returnToLogin(
                                R.string.jwt_expired
                            )

                        } catch (e: HttpException) {

                            binding.hint.setText(
                                when (e.code()) {
                                    400 -> R.string.exercise_daily_limit_error
                                    503 -> R.string.exercise_service_unavailable
                                    else -> R.string.exercise_save_error
                                }
                            )

                            binding.hint.isVisible = true

                        } catch (_: IOException) {

                            binding.hint.setText(
                                R.string.exercise_network_error
                            )

                            binding.hint.isVisible = true

                        } finally {
                            if (isAdded) {
                                binding.save.isEnabled = true
                            }
                        }
                    }

                    return@bindEditor
                }

                // Save Profile to Backend.
                binding.save.isEnabled = false

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        val request = UpdateProfileRequest(
                            displayName = updatedProfile.name,
                            heightCm = updatedProfile.heightCm,
                            weightKg = updatedProfile.weightKg
                        )

                        val saved = requireNotNull(repository)
                            .saveProfile(request)

                        val confirmedProfile = updatedProfile.copy(
                            name = saved.displayName
                                ?: updatedProfile.name,
                            heightCm = saved.heightCm
                                ?: updatedProfile.heightCm,
                            weightKg = saved.weightKg
                                ?: updatedProfile.weightKg
                        )

                        dashboard.save(
                            confirmedProfile,
                            updatedTotals,
                            preview = false
                        )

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

            // Start Exercise input from zero to avoid duplicate totals.
            if (!editProfile) {
                binding.exerciseMinutes.setText("0")
            }
        }

        // ProfileFragment: load saved data from MySQL.
        if (editProfile) {

            binding.save.isEnabled = false

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val saved = requireNotNull(repository).getProfile()

                    val loadedProfile = if (saved != null) {
                        profile.copy(
                            name = saved.displayName ?: profile.name,
                            heightCm = saved.heightCm ?: 0.0,
                            weightKg = saved.weightKg ?: 0.0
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