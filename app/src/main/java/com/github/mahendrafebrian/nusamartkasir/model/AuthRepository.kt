package com.github.mahendrafebrian.nusamartkasir.model

import android.content.Context
import org.json.JSONObject

class AuthRepository(context: Context) {

    private val apiClient = ApiClient(context)
    private val sessionManager = SessionManager(context)

    interface LoginCallback {
        fun onSuccess(user: User)
        fun onError(message: String)
    }

    fun login(email: String, password: String, callback: LoginCallback) {
        val body = JSONObject().apply {
            put("email", email)
            put("password", password)
        }

        apiClient.request(
            method = "POST",
            endpoint = "/auth/login",
            jsonBody = body,
            requiresAuth = false,
            callback = object : ApiClient.ApiCallback {
                override fun onSuccess(responseBody: String) {
                    try {
                        val root = JSONObject(responseBody)
                        val token = root.getString("token")
                        val userObj = root.getJSONObject("user")

                        val user = User(
                            id = userObj.getInt("id"),
                            fullName = userObj.getString("full_name"),
                            role = userObj.getString("role"),
                            branch = userObj.getString("branch")
                        )

                        sessionManager.saveSession(token, user)
                        callback.onSuccess(user)
                    } catch (e: Exception) {
                        callback.onError("Invalid server response format")
                    }
                }

                override fun onError(message: String, statusCode: Int) {
                    callback.onError(message)
                }
            }
        )
    }

    fun logout(onComplete: () -> Unit) {
        apiClient.request(
            method = "POST",
            endpoint = "/auth/logout",
            requiresAuth = true,
            callback = object : ApiClient.ApiCallback {
                override fun onSuccess(responseBody: String) {
                    sessionManager.clearSession()
                    onComplete()
                }

                override fun onError(message: String, statusCode: Int) {
                    sessionManager.clearSession()
                    onComplete()
                }
            }
        )
    }
}