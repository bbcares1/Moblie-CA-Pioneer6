package com.example.androidapp.jwt                                                                                           // Author: Ryan. Replaces workshop products with a protected profile.

import android.app.Activity                                                                                                  // Protected demo screen.
import android.app.AlertDialog                                                                                               // Ask before a local-only logout.
import android.content.Intent                                                                                                // Return to the login screen.
import android.os.Bundle                                                                                                     // Android activity state.
import android.view.View                                                                                                     // Hide profile fields until the server responds.
import android.widget.Toast                                                                                                  // Brief sign-out feedback.
import com.example.androidapp.R                                                                                              // Shared app resource IDs.
import com.example.androidapp.databinding.ActivityJwtProtectedBinding                                                        // Bind activity_jwt_protected.xml.
import kotlinx.coroutines.CancellationException                                                                              // Distinguish a closed screen from a failed request.
import kotlinx.coroutines.CoroutineScope                                                                                     // Own requests for this screen.
import kotlinx.coroutines.Dispatchers                                                                                        // UI and storage dispatchers.
import kotlinx.coroutines.cancel                                                                                             // Cancel outstanding work.
import kotlinx.coroutines.launch                                                                                             // Start a request.
import retrofit2.Response                                                                                                    // Keep the actual HTTP status.
import java.io.IOException                                                                                                   // Detect an unavailable API.

class ProtectedActivity : Activity() {                                                                                       // Temporary screen for checking authentication and roles.
    private val api = createApiService()                                                                                     // Use the same endpoints after login.
    private val mainScope = CoroutineScope(Dispatchers.Main)                                                                 // Update views on the UI thread.
    private lateinit var binding: ActivityJwtProtectedBinding                                                                // Protected views.
    private lateinit var tokenStorage: TokenStorage                                                                          // Read and clear the JWT.

    override fun onCreate(savedInstanceState: Bundle?) {                                                                     // Set up the protected screen.
        super.onCreate(savedInstanceState)                                                                                   // Restore activity state.
        binding = ActivityJwtProtectedBinding.inflate(layoutInflater)                                                        // Create the layout.
        setContentView(binding.root)                                                                                         // Show the views.
        tokenStorage = TokenStorage(this, demo = true)                                                                       // Use the same storage as the login screen.
        initButtons()                                                                                                        // Connect each action.
    }                                                                                                                        // End of setup.

    override fun onStart() {                                                                                                 // Check the session when opening or returning to the app.
        super.onStart()                                                                                                      // Resume the activity.
        loadProfile()                                                                                                        // Only display details confirmed by the API.
    }                                                                                                                        // End of foreground check.

    override fun onDestroy() {                                                                                               // The screen is closing.
        mainScope.cancel()                                                                                                   // Stop unfinished calls.
        super.onDestroy()                                                                                                    // Complete cleanup.
    }                                                                                                                        // End of cleanup.

    private fun initButtons() {                                                                                              // All three actions send the same bearer header.
        binding.reloadButton.setOnClickListener { loadProfile() }                                                            // Repeat the protected GET.
        binding.adminButton.setOnClickListener { checkAdmin() }                                                              // Let the API decide access.
        binding.logoutButton.setOnClickListener { logout() }                                                                 // Revoke this token.
    }                                                                                                                        // End of button setup.

    private fun loadProfile() {                                                                                              // Equivalent to the lecturer's loadProducts().
        if (!binding.reloadButton.isEnabled) return                                                                          // Skip a duplicate request.
        binding.profilePanel.visibility = View.GONE                                                                          // Never assume cached details are still valid.
        request(R.string.jwt_checking, api::getProfile) { response ->                                                        // Use the saved session.
            val profile = response.body()                                                                                    // Use the server's profile only.
            if (response.isSuccessful && profile != null) {                                                                  // HTTP 200.
                binding.usernameText.text = profile.username                                                                 // Signed-in account.
                binding.profileText.text = getString(R.string.jwt_profile_id, profile.profileId)                             // Owner ID.
                binding.roleText.text = profile.role                                                                         // Display only. The server decides permissions.
                binding.expiryText.text = profile.expiresAt                                                                  // Server-supplied UTC timestamp.
                binding.profilePanel.visibility = View.VISIBLE                                                               // Reveal validated details.
                binding.statusText.setText(R.string.jwt_verified)                                                            // Explain the successful request.
            } else handleError(response.code())                                                                              // An expired session returns to login.
        }                                                                                                                    // End of protected call.
    }                                                                                                                        // End of profile.

    private fun checkAdmin() {                                                                                               // Both roles may try the same endpoint.
        request(R.string.jwt_checking_admin, api::checkAdmin) { response ->                                                  // Never trust a role supplied by Android.
            val result = response.body()                                                                                     // Server message on success.
            if (response.isSuccessful && result != null) {                                                                   // ADMIN accepted.
                binding.statusText.text = getString(R.string.jwt_allowed, result.message)                                    // Show HTTP 200.
            } else handleError(response.code())                                                                              // A USER receives HTTP 403 and remains signed in.
        }                                                                                                                    // End of admin request.
    }                                                                                                                        // End of access check.

    private fun logout() {                                                                                                   // Revoke first so a copied token also stops working.
        request(R.string.jwt_logging_out, api::logout, signingOut = true) { response ->                                      // Keep the JWT for this call.
            if (response.isSuccessful) {                                                                                     // Confirmed revoked by the server.
                returnToLogin(R.string.jwt_logged_out, clear = true)                                                         // Clear storage and the back stack.
            } else offerLocalLogout()                                                                                        // A server failure does not confirm revocation.
        }                                                                                                                    // End of logout request.
    }                                                                                                                        // End of logout.

    private fun <T> request(                                                                                                 // Shared status and failure handling for this screen.
        status: Int,                                                                                                         // Progress text.
        call: suspend (String) -> Response<T>,                                                                               // The selected protected Retrofit method.
        signingOut: Boolean = false,                                                                                         // Network errors need a clear logout choice.
        showResult: (Response<T>) -> Unit                                                                                    // Display this endpoint's response.
    ) {                                                                                                                      // Begin the request.
        if (!binding.reloadButton.isEnabled) return                                                                          // Allow one request at a time.
        setButtonsEnabled(false)                                                                                             // Block repeated taps.
        binding.statusText.setText(status)                                                                                   // Show the current operation.
        mainScope.launch {                                                                                                   // Keep Retrofit off the UI thread.
            try {                                                                                                            // A JWT must be available before calling a protected route.
                val response = authorizedCall(tokenStorage, call)                                                            // Attach the JWT and handle 401 once.
                if (response == null) returnToLogin(R.string.jwt_expired)                                                    // Missing token or 401.
                else showResult(response)                                                                                    // Preserve 403 for the current screen.
            } catch (e: CancellationException) {                                                                             // Activity destroyed.
                throw e                                                                                                      // Propagate cancellation.
            } catch (_: IOException) {                                                                                       // Transport error, not proof of expiry.
                binding.statusText.setText(R.string.jwt_connection_error)                                                    // Allow retry.
                if (signingOut) offerLocalLogout()                                                                           // Explain the offline option.
            } catch (_: Exception) {                                                                                         // Invalid response.
                binding.statusText.setText(R.string.jwt_request_error)                                                       // No sensitive details in errors.
                if (signingOut) offerLocalLogout()                                                                           // Revocation was not confirmed.
            } finally {                                                                                                      // Finish this operation.
                setButtonsEnabled(true)                                                                                      // Allow another request.
            }                                                                                                                // End of error handling.
        }                                                                                                                    // End of coroutine.
    }                                                                                                                        // End of request helper.

    private fun handleError(code: Int) {                                                                                     // Keep authentication and access decisions separate.
        when (code) {                                                                                                        // Use the actual HTTP status.
            403 -> binding.statusText.setText(R.string.jwt_forbidden)                                                        // Valid session, insufficient role.
            else -> binding.statusText.text = getString(R.string.jwt_api_error, code)                                        // Retry later.
        }                                                                                                                    // End of status handling.
    }                                                                                                                        // End of error helper.

    private fun offerLocalLogout() {                                                                                         // Do not report a successful server logout on failure.
        binding.statusText.setText(R.string.jwt_logout_failed)                                                               // Retain the session for a retry.
        AlertDialog.Builder(this)                                                                                            // Let the user decide whether to clear this device.
            .setMessage(R.string.jwt_local_warning)                                                                          // A remote session could still be active.
            .setNegativeButton(R.string.jwt_cancel, null)                                                                    // Keep the current session.
            .setPositiveButton(R.string.jwt_local_logout) { _, _ -> returnToLogin(R.string.jwt_local_done, clear = true) }   // Local only.
            .show()                                                                                                          // Display the choice.
    }                                                                                                                        // End of offline choice.

    private fun setButtonsEnabled(enabled: Boolean) {                                                                        // Avoid overlapping actions.
        binding.reloadButton.isEnabled = enabled                                                                             // Refresh action.
        binding.adminButton.isEnabled = enabled                                                                              // Role test.
        binding.logoutButton.isEnabled = enabled                                                                             // Logout action.
    }                                                                                                                        // End of button state.

    private fun returnToLogin(message: Int, clear: Boolean = false) {                                                        // Same recovery path for expiry and logout.
        if (clear) tokenStorage.clearSession()                                                                               // Remove the local JWT.
        Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()                                                // Explain the transition.
        val intent = Intent(this, JwtLoginActivity::class.java)                                                              // Return to sign-in.
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK                                      // Clear history.
        startActivity(intent)                                                                                                // Open the login form.
        finish()                                                                                                             // Close this screen.
    }                                                                                                                        // End of navigation.
}                                                                                                                            // End of activity.
