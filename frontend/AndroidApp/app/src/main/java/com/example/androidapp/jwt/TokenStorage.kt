package com.example.androidapp.jwt

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.content.edit
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface JwtSession {  // Author: Ryan
    fun readToken(): String
    fun clearSession()
}

class TokenStorage(context: Context, demo: Boolean = false) : JwtSession {  // Author: Ryan
    private val storeName = if (demo) "android_jwt_demo" else "android_jwt_session"
    private val preferences = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)

    fun saveToken(token: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.doFinal(token.toByteArray())
        preferences.edit {
            putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            putString(TOKEN_KEY, Base64.encodeToString(encrypted, Base64.NO_WRAP))
        }
    }

    override fun readToken(): String {
        val saved = preferences.getString(TOKEN_KEY, null) ?: return ""
        return try {
            val iv = Base64.decode(preferences.getString("iv", ""), Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(Base64.decode(saved, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) {
            clearSession()
            ""
        }
    }

    override fun clearSession() {
        preferences.edit { clear() }
    }

    private fun getKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore")
        store.load(null)
        val existing = store.getKey(storeName, null) as? SecretKey
        if (existing != null) return existing

        val uses = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        val spec = KeyGenParameterSpec.Builder(storeName, uses)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val TOKEN_KEY = "jwt_token"
    }
}
