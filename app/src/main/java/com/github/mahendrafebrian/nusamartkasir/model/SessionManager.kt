package com.github.mahendrafebrian.nusamartkasir.model

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "nusamart_kasir_session"
        private const val KEY_TOKEN = "auth_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_ROLE = "role"
        private const val KEY_BRANCH = "branch"
    }

    fun saveSession(token: String, user: User) {
        prefs.edit().apply {
            putString(KEY_TOKEN, token)
            putInt(KEY_USER_ID, user.id)
            putString(KEY_FULL_NAME, user.fullName)
            putString(KEY_ROLE, user.role)
            putString(KEY_BRANCH, user.branch)
            apply()
        }
    }

    fun getToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun getUser(): User? {
        val id = prefs.getInt(KEY_USER_ID, -1)
        val fullName = prefs.getString(KEY_FULL_NAME, null) ?: return null
        val role = prefs.getString(KEY_ROLE, null) ?: return null
        val branch = prefs.getString(KEY_BRANCH, null) ?: return null
        return if (id != -1) User(id, fullName, role, branch) else null
    }

    fun hasValidToken(): Boolean = !getToken().isNullOrBlank()

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}