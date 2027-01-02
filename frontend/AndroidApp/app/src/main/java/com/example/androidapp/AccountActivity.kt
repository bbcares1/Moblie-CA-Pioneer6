package com.example.androidapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.androidapp.jwt.TokenStorage
import com.example.androidapp.jwt.authorizedCall
import com.example.androidapp.jwt.createApiService
import com.example.androidapp.databinding.ActivityAccountBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.Response
import java.io.IOException

class AccountActivity : AppCompatActivity() {  // Authors: Ryan and Imran
    private val api = createApiService()
    private lateinit var binding: ActivityAccountBinding
    private lateinit var tokenStorage: TokenStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAccountBinding.inflate(layoutInflater)
        setContentView(binding.root)
        fitAppWindow(binding.root)
        binding.navigation.selectedItemId = R.id.profile
        binding.navigation.setOnItemSelectedListener {
            setResult(RESULT_OK, Intent().putExtra("tab", it.itemId))
            finish()
            true
        }
        tokenStorage = TokenStorage(this)
        initButtons()
    }

    override fun onStart() {
        super.onStart()
        loadProfile()
    }

    private fun initButtons() {
        binding.backButton.setOnClickListener { finish() }
        binding.reloadButton.setOnClickListener { loadProfile() }
        binding.adminButton.setOnClickListener { checkAdmin() }
        binding.logoutButton.setOnClickListener { confirmLogout(it) }
    }

    private fun loadProfile() {
        if (!binding.reloadButton.isEnabled) return
        binding.profilePanel.visibility = View.GONE
        request(R.string.jwt_checking, api::getProfile) { response ->
            val profile = response.body()
            if (response.isSuccessful && profile != null) {
                binding.name.text = profile.displayName
                binding.usernameText.text = getString(R.string.account_number, profile.username)
                binding.profileText.text = getString(R.string.number_value, profile.profileId)
                binding.roleText.text = if (profile.role == "USER") getString(R.string.member) else profile.role
                binding.expiryText.text = runCatching {
                    val format = java.time.format.DateTimeFormatter.ofPattern("d MMM, HH:mm 'UTC'", java.util.Locale.ENGLISH)
                    java.time.Instant.parse(profile.expiresAt).atZone(java.time.ZoneOffset.UTC).format(format)
                }.getOrDefault(profile.expiresAt)
                binding.profilePanel.visibility = View.VISIBLE
                binding.statusText.setText(R.string.jwt_verified)
                binding.statusText.setTextColor(getColor(R.color.success))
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

    private fun <T> request(
        status: Int,
        call: suspend (String) -> Response<T>,
        showResult: (Response<T>) -> Unit
    ) {
        if (!binding.reloadButton.isEnabled) return
        setButtonsEnabled(false)
        binding.statusText.setTextColor(getColor(R.color.ink))
        binding.statusText.setText(status)
        lifecycleScope.launch {
            try {
                val response = authorizedCall(tokenStorage, call)
                if (response == null) returnToLogin(R.string.jwt_expired)
                else showResult(response)
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                binding.statusText.setText(R.string.jwt_connection_error)
            } catch (_: Exception) {
                binding.statusText.setText(R.string.jwt_request_error)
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

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.reloadButton.isEnabled = enabled
        binding.adminButton.isEnabled = enabled
        binding.logoutButton.isEnabled = enabled
    }

}

// Authors: Ryan and Imran
internal fun AppCompatActivity.confirmLogout(button: View) {
    val storage = TokenStorage(this)
    fun endSession(message: Int) {
        storage.clearSession()
        returnToLogin(message)
    }
    confirmAction(R.string.logout_title, getString(R.string.logout_body), R.string.jwt_logout) {
        button.isEnabled = false
        lifecycleScope.launch {
            try {
                val response = authorizedCall(storage, createApiService()::logout)
                if (response == null || response.isSuccessful) {
                    endSession(R.string.jwt_logged_out)
                    return@launch
                }
            } catch (e: IOException) {
                // The server may still have an active session.
            } finally {
                button.isEnabled = true
            }
            confirmAction(R.string.device_logout, getString(R.string.jwt_local_warning), R.string.jwt_local_logout) {
                endSession(R.string.jwt_local_done)
            }
        }
    }
}

fun Activity.returnToLogin(message: Int) {
    if (isFinishing) return
    Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
    val intent = Intent(this, LoginActivity::class.java)
    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
    startActivity(intent)
    finish()
}
