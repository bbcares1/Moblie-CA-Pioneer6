package com.example.androidapp.dashboard

import android.app.Application
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewModelScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navGraphViewModels
import com.example.androidapp.returnToLogin
import com.example.androidapp.AccountActivity
import com.example.androidapp.R
import com.example.androidapp.api.ProfileResponse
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

// Authors: Tai Yu Ko, f11620196-cell and Imran
private fun ProfileResponse.toProfile(fallback: Profile) = Profile(
    name = displayName ?: fallback.name,
    heightCm = heightCm ?: fallback.heightCm,
    weightKg = weightKg ?: fallback.weightKg,
    goals = DailyTotals(sleepGoalHours, exerciseGoalMinutes, nutritionGoalCalories)
)

// Author: Imran
internal sealed class ProfileSave {
    object Saving : ProfileSave()
    data class Saved(val profile: Profile) : ProfileSave()
    object Failed : ProfileSave()
    object SignedOut : ProfileSave()
}

// Authors: Tai Yu Ko, Ryan and Imran
internal class ProfileSaveViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = ProfileRepository(TokenStorage(app))
    private val result = MutableLiveData<ProfileSave>()
    val state: LiveData<ProfileSave> = result

    fun save(profile: Profile) {
        if (result.value == ProfileSave.Saving) return
        result.value = ProfileSave.Saving
        viewModelScope.launch {
            val request = UpdateProfileRequest(
                displayName = profile.name,
                heightCm = profile.heightCm,
                weightKg = profile.weightKg,
                sleepGoalHours = profile.goals.sleepHours,
                exerciseGoalMinutes = profile.goals.exerciseMinutes,
                nutritionGoalCalories = profile.goals.calories
            )
            result.value = try {
                ProfileSave.Saved(repository.saveProfile(request).toProfile(profile))
            } catch (e: CancellationException) {
                throw e
            } catch (_: SessionExpiredException) {
                ProfileSave.SignedOut
            } catch (_: Exception) {
                ProfileSave.Failed
            }
        }
    }
}

// Authors: bbcares1, f11620196-cell, Tai Yu Ko, Ryan and Imran
internal class ProfileFragment : DashboardSheet(R.layout.sheet_editor) {
    private val saveModel by viewModels<ProfileSaveViewModel>()

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val profile = dashboard.current.profile
        val binding = SheetEditorBinding.bind(view)

        binding.title.setText(R.string.your_profile)
        binding.hint.visibility = View.GONE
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

        saveModel.state.observe(viewLifecycleOwner) { result ->
            isCancelable = result != ProfileSave.Saving
            when (result) {
                ProfileSave.Saving -> {
                    binding.status.visibility = View.GONE
                    binding.save.setText(R.string.record_saving)
                    setProfileInputsEnabled(binding, false)
                }
                is ProfileSave.Saved -> {
                    dashboard.saveProfile(result.profile)
                    dashboard.clearProfileDraft()
                    findNavController().popBackStack()
                }
                ProfileSave.Failed -> {
                    setProfileInputsEnabled(binding, true)
                    binding.save.setText(R.string.save_profile)
                    binding.status.setText(R.string.profile_save_failed)
                    binding.status.visibility = View.VISIBLE
                }
                ProfileSave.SignedOut -> requireActivity().returnToLogin(R.string.jwt_expired)
            }
        }

        fun showEditor(draft: ProfileEditorDraft) {
            setProfileInputsEnabled(binding, true)
            binding.bindProfileEditor(draft, dashboard::saveProfileDraft) { updated ->
                dashboard.saveProfileDraft(ProfileEditorDraft.from(updated))
                saveModel.save(updated)
            }
        }

        fun loadProfile() {
            setProfileInputsEnabled(binding, false)
            binding.status.visibility = View.GONE
            binding.save.setText(R.string.profile_loading)
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val loaded = repository.getProfile()?.toProfile(profile) ?: profile
                    dashboard.saveProfile(loaded)
                    showEditor(dashboard.currentProfileDraft ?: ProfileEditorDraft.from(loaded))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: SessionExpiredException) {
                    requireActivity().returnToLogin(R.string.jwt_expired)
                } catch (_: Exception) {
                    binding.status.setText(R.string.profile_load_failed)
                    binding.status.visibility = View.VISIBLE
                    binding.save.setText(R.string.record_retry)
                    binding.save.isEnabled = true
                    binding.save.setOnClickListener { loadProfile() }
                }
            }
        }

        val draft = dashboard.currentProfileDraft
        if (draft != null) showEditor(draft) else loadProfile()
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
