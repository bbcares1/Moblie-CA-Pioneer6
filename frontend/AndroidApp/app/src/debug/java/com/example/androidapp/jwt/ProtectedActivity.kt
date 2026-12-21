package com.example.androidapp.jwt

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import com.example.androidapp.R
import com.example.androidapp.databinding.ActivityJwtProtectedBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import retrofit2.Response
import java.io.IOException

class ProtectedActivity : Activity() {  // Author: Ryan
    private val api = createApiService()
    private val mainScope = CoroutineScope(Dispatchers.Main)
    private lateinit var binding: ActivityJwtProtectedBinding
    private lateinit var tokenStorage: TokenStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityJwtProtectedBinding.inflate(layoutInflater)
        setContentView(binding.root)
        tokenStorage = TokenStorage(this, demo = true)
        initButtons()
    }

    override fun onStart() {
        super.onStart()
        loadProfile()
    }

    override fun onDestroy() {
        mainScope.cancel()
        super.onDestroy()
    }

    private fun initButtons() {
        binding.reloadButton.setOnClickListener { loadProfile() }
        binding.adminButton.setOnClickListener { checkAdmin() }
        binding.logoutButton.setOnClickListener { logout() }
    }

    private fun loadProfile() {
        if (!binding.reloadButton.isEnabled) return
        binding.profilePanel.visibility = View.GONE
        request(R.string.jwt_checking, api::getProfile) { response ->
            val profile = response.body()
            if (response.isSuccessful && profile != null) {
                binding.usernameText.text = profile.username
                binding.profileText.text = getString(R.string.jwt_profile_id, profile.profileId)
                binding.roleText.text = profile.role
                binding.expiryText.text = profile.expiresAt
                binding.profilePanel.visibility = View.VISIBLE
                binding.statusText.setText(R.string.jwt_verified)
            } else handleError(response.code())
        }
    }

    private fun checkAdmin() {
        request(R.string.jwt_checking_admin, api::checkAdmin) { response ->
            val result = response.body()
            if (response.isSuccessful && result != null) {
                binding.statusText.text = getString(R.string.jwt_allowed, result.message)
            } else handleError(response.code())
        }
    }

    private fun logout() {
        request(R.string.jwt_logging_out, api::logout, signingOut = true) { response ->
            if (response.isSuccessful) {
                returnToLogin(R.string.jwt_logged_out, clear = true)
            } else offerLocalLogout()
        }
    }

    private fun <T> request(
        status: Int,
        call: suspend (String) -> Response<T>,
        signingOut: Boolean = false,
        showResult: (Response<T>) -> Unit
    ) {
        if (!binding.reloadButton.isEnabled) return
        setButtonsEnabled(false)
        binding.statusText.setText(status)
        mainScope.launch {
            try {
                val response = authorizedCall(tokenStorage, call)
                if (response == null) returnToLogin(R.string.jwt_expired)
                else showResult(response)
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                binding.statusText.setText(R.string.jwt_connection_error)
                if (signingOut) offerLocalLogout()
            } catch (_: Exception) {
                binding.statusText.setText(R.string.jwt_request_error)
                if (signingOut) offerLocalLogout()
            } finally {
                setButtonsEnabled(true)
            }
        }
    }

    private fun handleError(code: Int) {
        when (code) {
            403 -> binding.statusText.setText(R.string.jwt_forbidden)
            else -> binding.statusText.text = getString(R.string.jwt_api_error, code)
        }
    }

    private fun offerLocalLogout() {
        binding.statusText.setText(R.string.jwt_logout_failed)
        AlertDialog.Builder(this)
            .setMessage(R.string.jwt_local_warning)
            .setNegativeButton(R.string.jwt_cancel, null)
            .setPositiveButton(R.string.jwt_local_logout) { _, _ -> returnToLogin(R.string.jwt_local_done, clear = true) }
            .show()
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.reloadButton.isEnabled = enabled
        binding.adminButton.isEnabled = enabled
        binding.logoutButton.isEnabled = enabled
    }

    private fun returnToLogin(message: Int, clear: Boolean = false) {
        if (clear) tokenStorage.clearSession()
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
        val intent = Intent(this, JwtLoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finish()
    }
}
