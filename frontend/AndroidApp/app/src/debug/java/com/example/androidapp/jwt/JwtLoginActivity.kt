package com.example.androidapp.jwt                                                                 // Author: Ryan. Login stand-in adapted from workshop 6.

import android.app.Activity                                                                        // Same two-activity flow as the lecturer.
import android.content.Intent                                                                      // Open the protected screen.
import android.os.Build                                                                            // Select the local test server.
import android.os.Bundle                                                                           // Activity state.
import android.view.inputmethod.EditorInfo                                                         // Support Done on the keyboard.
import com.example.androidapp.R                                                                    // Shared app resource IDs.
import com.example.androidapp.databinding.ActivityJwtLoginBinding                                  // Bind activity_jwt_login.xml.
import kotlinx.coroutines.CancellationException                                                    // Respect activity cancellation.
import kotlinx.coroutines.CoroutineScope                                                           // Run the API call asynchronously.
import kotlinx.coroutines.Dispatchers                                                              // Update views on the main thread.
import kotlinx.coroutines.cancel                                                                   // Stop work when the activity ends.
import kotlinx.coroutines.launch                                                                   // Start the login coroutine.
import kotlinx.coroutines.withContext                                                              // Keep Keystore work off the UI thread.
import java.io.IOException                                                                         // Distinguish connection failures from login errors.

class JwtLoginActivity : Activity() {                                                              // Replace this form with the team's login screen.
    private val api = createApiService()                                                           // Use the shared Retrofit interface.
    private val mainScope = CoroutineScope(Dispatchers.Main)                                       // Own the screen's work.
    private lateinit var binding: ActivityJwtLoginBinding                                          // Login views.
    private lateinit var tokenStorage: TokenStorage                                                // Access the saved JWT.

    override fun onCreate(savedInstanceState: Bundle?) {                                           // Prepare the sign-in screen.
        super.onCreate(savedInstanceState)                                                         // Let Android restore the activity.
        binding = ActivityJwtLoginBinding.inflate(layoutInflater)                                  // Create the layout.
        setContentView(binding.root)                                                               // Display it.
        tokenStorage = TokenStorage(this, demo = true)                                             // Open the app's session store.
        initButtons()                                                                              // Handle button and keyboard submissions.
        tryStartingProtectedActivity()                                                             // Let the API revalidate a saved session.
    }                                                                                              // End of setup.

    override fun onDestroy() {                                                                     // Leaving this screen cancels its network request.
        mainScope.cancel()                                                                         // Prevent late updates to the old views.
        super.onDestroy()                                                                          // Finish activity cleanup.
    }                                                                                              // End of cleanup.

    private fun tryStartingProtectedActivity() {                                                   // A stored token is only a candidate.
        binding.loginButton.isEnabled = false                                                      // Prevent a second login while checking.
        mainScope.launch {                                                                         // Wait for storage without blocking input.
            val token = withContext(Dispatchers.IO) { tokenStorage.readToken() }                   // Decrypt locally.
            if (token.isNotBlank()) startProtectedActivity()                                       // The next screen contacts the API.
            else binding.loginButton.isEnabled = true                                              // Let the user sign in.
        }                                                                                          // End of storage check.
    }                                                                                              // End of automatic navigation.

    private fun initButtons() {                                                                    // Use the lecturer's button listener.
        binding.loginButton.setOnClickListener {                                                   // Read credentials only when submitted.
            val username = binding.usernameText.text?.toString().orEmpty().trim()                  // Ignore outer spaces.
            val password = binding.passwordText.text?.toString().orEmpty()                         // Preserve password characters.
            if (username.isBlank() || password.isBlank()) {                                        // Avoid an empty request.
                binding.statusText.setText(R.string.jwt_missing_login)                             // Explain what to enter.
                return@setOnClickListener                                                          // Keep the form open.
            }                                                                                      // End of required fields.
            logIn(username, password)                                                              // Request a JWT.
        }                                                                                          // End of click listener.
        binding.passwordText.setOnEditorActionListener { _, action, _ ->                           // Keyboard shortcut.
            if (action == EditorInfo.IME_ACTION_DONE && binding.loginButton.isEnabled) {           // Submit once.
                binding.loginButton.performClick()                                                 // Reuse the same validation.
            } else false                                                                           // Leave other keys to Android.
        }                                                                                          // End of keyboard listener.
    }                                                                                              // End of button setup.

    private fun logIn(username: String, password: String) {                                        // Match the workshop method.
        binding.loginButton.isEnabled = false                                                      // Prevent duplicate requests.
        binding.statusText.setText(R.string.jwt_logging_in)                                        // Show progress.
        mainScope.launch {                                                                         // Retrofit suspends while waiting for the server.
            try {                                                                                  // Only accept a successful response with a usable JWT.
                val response = api.login(LoginRequest(username, password))                         // POST /api/auth/login.
                val body = response.body()                                                         // Read the response DTO.
                if (response.isSuccessful && !body?.token.isNullOrBlank()) {                       // Login accepted.
                    withContext(Dispatchers.IO) { tokenStorage.saveToken(body.token) }             // Encrypt JWT.
                    binding.passwordText.setText("")                                               // Remove the password from the form.
                    startProtectedActivity()                                                       // Do not pass the JWT through an intent.
                } else if (response.code() == 401) {                                               // Credentials rejected.
                    binding.statusText.setText(R.string.jwt_invalid_login)                         // Do not reveal which field failed.
                } else {                                                                           // Unexpected response.
                    binding.statusText.text = getString(R.string.jwt_api_error, response.code())   // HTTP status.
                }                                                                                  // End of response handling.
            } catch (e: CancellationException) {                                                   // Activity closed.
                throw e                                                                            // Propagate cancellation.
            } catch (_: IOException) {                                                             // API unavailable.
                binding.statusText.setText(R.string.jwt_connection_error)                          // Explain how to reconnect.
            } catch (_: Exception) {                                                               // Validation or local encryption failed.
                binding.statusText.setText(R.string.jwt_login_error)                               // Keep secrets out of error messages.
            } finally {                                                                            // Allow another attempt after an error.
                binding.loginButton.isEnabled = true                                               // Restore the button.
            }                                                                                      // End of login request.
        }                                                                                          // End of coroutine.
    }                                                                                              // End of login.

    private fun startProtectedActivity() {                                                         // Open the temporary protected screen.
        startActivity(Intent(this, ProtectedActivity::class.java))                                 // Explicit intent.
        finish()                                                                                   // Remove the login form from the back stack.
    }                                                                                              // End of navigation.
}                                                                                                  // End of activity.

internal fun createApiService(): ApiService {                                                      // Debug-only URL for both test activities.
    val emulator = Build.HARDWARE in listOf("goldfish", "ranchu")                                  // Android Studio emulator.
    val host = if (emulator && Build.VERSION.SDK_INT < 37) "10.0.2.2" else "127.0.0.1"             // Use adb reverse for phones and API 37+ emulators.
    return createApiService("http://$host:5288/")                                                  // Delegate to the shared Retrofit factory.
}                                                                                                  // End of debug connection.
