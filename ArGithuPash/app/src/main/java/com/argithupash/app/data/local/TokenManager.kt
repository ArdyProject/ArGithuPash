package com.argithupash.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class TokenManager(context: Context) {

    companion object {
        private const val PREF_FILE_NAME = "argithupash_secure_prefs"
        private const val FALLBACK_PREF_FILE_NAME = "argithupash_fallback_prefs"
        private const val KEY_GITHUB_TOKEN = "github_classic_token"
    }

    private val sharedPreferences: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREF_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        context.getSharedPreferences(FALLBACK_PREF_FILE_NAME, Context.MODE_PRIVATE)
    }

    fun saveToken(token: String) {
        sharedPreferences.edit()
            .putString(KEY_GITHUB_TOKEN, token.trim())
            .apply()
    }

    fun getToken(): String? {
        return sharedPreferences.getString(KEY_GITHUB_TOKEN, null)?.takeIf { it.isNotBlank() }
    }

    fun hasToken(): Boolean = !getToken().isNullOrBlank()

    fun clearToken() {
        sharedPreferences.edit()
            .remove(KEY_GITHUB_TOKEN)
            .apply()
    }

    fun getMaskedToken(): String {
        val token = getToken() ?: return "-"
        return if (token.length > 8) {
            "${token.take(4)}••••••••••••${token.takeLast(4)}"
        } else {
            "••••••••••••"
        }
    }
}
