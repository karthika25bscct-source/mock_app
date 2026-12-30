package com.tyretrack.app.services

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.security.crypto.EncryptedSharedPreferences.PrefKeyEncryptionScheme
import androidx.security.crypto.EncryptedSharedPreferences.PrefValueEncryptionScheme

data class SecureProfile(
    val userId: String?,
    val fullName: String,
    val email: String
)

class ProfileStore(context: Context) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val preferences = EncryptedSharedPreferences.create(
        context,
        "tyretrack_secure_profile",
        masterKey,
        PrefKeyEncryptionScheme.AES256_SIV,
        PrefValueEncryptionScheme.AES256_GCM
    )

    fun save(fullName: String, email: String, userId: String?) {
        preferences.edit()
            .putString(KEY_FULL_NAME, fullName)
            .putString(KEY_EMAIL, email)
            .putString(KEY_USER_ID, userId)
            .apply()
    }

    fun load(): SecureProfile? {
        val fullName = preferences.getString(KEY_FULL_NAME, null) ?: return null
        val email = preferences.getString(KEY_EMAIL, null) ?: return null
        return SecureProfile(
            userId = preferences.getString(KEY_USER_ID, null),
            fullName = fullName,
            email = email
        )
    }

    fun updateSession(email: String, userId: String, fullName: String?) {
        val existing = load()
        save(
            fullName = fullName?.takeIf { it.isNotBlank() }
                ?: existing?.fullName
                ?: "TyreTrack User",
            email = email,
            userId = userId
        )
    }

    companion object {
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_USER_ID = "user_id"
    }
}
