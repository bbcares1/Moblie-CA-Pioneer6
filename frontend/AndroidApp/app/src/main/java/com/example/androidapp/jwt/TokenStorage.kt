package com.example.androidapp.jwt                                                            // Author: Ryan. Workshop 6 storage API with encrypted values.

import android.content.Context                                                                // Access the app's private preferences.
import android.security.keystore.KeyGenParameterSpec                                          // Describe the local encryption key.
import android.security.keystore.KeyProperties                                                // Select the permitted uses.
import androidx.core.content.edit                                                             // Save related preferences in one operation.
import android.util.Base64                                                                    // Store binary values as strings.
import java.security.KeyStore                                                                 // Retrieve the device key.
import javax.crypto.Cipher                                                                    // Encrypt and authenticate the stored JWT.
import javax.crypto.KeyGenerator                                                              // Create a key on first use.
import javax.crypto.SecretKey                                                                 // The device's storage key, separate from the server's JWT key.
import javax.crypto.spec.GCMParameterSpec                                                     // Supply the saved IV for decryption.

interface JwtSession {                                                                        // The two operations needed by a protected API call.
    fun readToken(): String                                                                   // Return an empty string when signed out.
    fun clearSession()                                                                        // Remove the local token after a 401.
}                                                                                             // End of shared session contract.

class TokenStorage(context: Context, demo: Boolean = false) : JwtSession {                    // Keep the lecturer's three public methods.
    private val storeName = if (demo) "android_jwt_demo" else "android_jwt_session"           // Isolate local demo credentials.
    private val preferences = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)   // One session.

    fun saveToken(token: String) {                                                            // Called after the API accepts the credentials.
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")                                  // Authenticated encryption.
        cipher.init(Cipher.ENCRYPT_MODE, getKey())                                            // The provider creates a fresh IV.
        val encrypted = cipher.doFinal(token.toByteArray())                                   // Encrypt the token and attach its tag.
        preferences.edit {                                                                    // Save both values together.
            putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))                 // Public nonce.
            putString(TOKEN_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))            // Ciphertext only.
        }                                                                                     // Apply both changes together.
    }                                                                                         // End of save.

    override fun readToken(): String {                                                        // Missing or unreadable storage requires a fresh sign-in.
        val saved = preferences.getString(TOKEN_KEY, null) ?: return ""                       // No current token.
        return try {                                                                          // A reinstall or a missing key can make old data unusable.
            val iv = Base64.decode(preferences.getString("iv", ""), Base64.NO_WRAP)           // Restore the IV.
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")                              // Match the encryption format.
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))             // Check a 128-bit tag.
            String(cipher.doFinal(Base64.decode(saved, Base64.NO_WRAP)), Charsets.UTF_8)      // Return JWT.
        } catch (_: Exception) {                                                              // Never fall back to plain text.
            clearSession()                                                                    // Discard unusable data.
            ""                                                                                // The caller returns to the login screen.
        }                                                                                     // End of recovery.
    }                                                                                         // End of read.

    override fun clearSession() {                                                             // Used on logout or HTTP 401.
        preferences.edit { clear() }                                                          // Drop the encrypted token and its IV.
    }                                                                                         // End of clear.

    private fun getKey(): SecretKey {                                                         // Keep key material in Android Keystore.
        val store = KeyStore.getInstance("AndroidKeyStore")                                   // Open the system provider.
        store.load(null)                                                                      // Load this app's keys.
        val existing = store.getKey(storeName, null) as? SecretKey                            // Look up our private alias.
        if (existing != null) return existing                                                 // Reuse it across launches.

        val uses = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT             // Storage only.
        val spec = KeyGenParameterSpec.Builder(storeName, uses)                               // Define the key once.
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)                                      // Match the cipher mode.
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)                     // GCM needs no padding.
            .build()                                                                          // Finish the specification.
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")                    // Device provider.
        generator.init(spec)                                                                  // Apply the settings.
        return generator.generateKey()                                                        // New app-specific key.
    }                                                                                         // End of key lookup.

    companion object {                                                                        // Keep the workshop preference names.
        private const val TOKEN_KEY = "jwt_token"                                             // Only encrypted data goes here.
    }                                                                                         // End of constants.
}                                                                                             // End of storage.
