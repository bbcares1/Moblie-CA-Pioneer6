package com.example.androidapp.jwt

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import com.example.androidapp.R
import com.example.androidapp.databinding.ActivityJwtLoginBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class JwtLoginActivity : Activity() {  // Author: Ryan
    private val api = createApiService()
    private val mainScope = CoroutineScope(Dispatchers.Main)
    private lateinit var binding: ActivityJwtLoginBinding
    private lateinit var tokenStorage: TokenStorage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityJwtLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        tokenStorage = TokenStorage(this, demo = true)
        initButtons()
        tryStartingProtectedActivity()
    }

    override fun onDestroy() {
        mainScope.cancel()
        super.onDestroy()
    }

    private fun tryStartingProtectedActivity() {
        binding.loginButton.isEnabled = false
        mainScope.launch {
            val token = withContext(Dispatchers.IO) { tokenStorage.readToken() }
            if (token.isNotBlank()) startProtectedActivity()
            else binding.loginButton.isEnabled = true
        }
    }

    private fun initButtons() {
        binding.loginButton.setOnClickListener {
            val username = binding.usernameText.text?.toString().orEmpty().trim()
            val password = binding.passwordText.text?.toString().orEmpty()
            if (username.isBlank() || password.isBlank()) {
                binding.statusText.setText(R.string.jwt_missing_login)
                return@setOnClickListener
            }
            logIn(username, password)
        }
        binding.passwordText.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE && binding.loginButton.isEnabled) {
                binding.loginButton.performClick()
            } else false
        }
    }

    private fun logIn(username: String, password: String) {
        binding.loginButton.isEnabled = false
        binding.statusText.setText(R.string.jwt_logging_in)
        mainScope.launch {
            try {
                val response = api.login(LoginRequest(username, password))
                val body = response.body()
                if (response.isSuccessful && !body?.token.isNullOrBlank()) {
                    withContext(Dispatchers.IO) { tokenStorage.saveToken(body.token) }
                    binding.passwordText.setText("")
                    startProtectedActivity()
                } else if (response.code() == 401) {
                    binding.statusText.setText(R.string.jwt_invalid_login)
                } else {
                    binding.statusText.text = getString(R.string.jwt_api_error, response.code())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                binding.statusText.setText(R.string.jwt_connection_error)
            } catch (_: Exception) {
                binding.statusText.setText(R.string.jwt_login_error)
            } finally {
                binding.loginButton.isEnabled = true
            }
        }
    }

    private fun startProtectedActivity() {
        startActivity(Intent(this, ProtectedActivity::class.java))
        finish()
    }
}

internal fun createApiService(): ApiService {
    val emulator = Build.HARDWARE in listOf("goldfish", "ranchu")
    val host = if (emulator && Build.VERSION.SDK_INT < 37) "10.0.2.2" else "127.0.0.1"
    return createApiService("http://$host:5288/")
}
