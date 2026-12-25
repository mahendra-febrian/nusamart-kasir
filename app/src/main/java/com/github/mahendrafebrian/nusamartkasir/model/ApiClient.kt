package com.github.mahendrafebrian.nusamartkasir.model

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.github.mahendrafebrian.nusamartkasir.controller.LoginActivity
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class ApiClient(context: Context) {

    private val appContext = context.applicationContext
    private val sessionManager = SessionManager(appContext)
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    companion object {
        // 10.0.2.2 maps to host localhost on Android Emulator; update to your API host/port
        const val BASE_URL = "http://10.0.2.2:8000"
    }

    interface ApiCallback {
        fun onSuccess(responseBody: String)
        fun onError(message: String, statusCode: Int = -1)
    }

    fun request(
        method: String,
        endpoint: String,
        jsonBody: JSONObject? = null,
        requiresAuth: Boolean = true,
        callback: ApiCallback
    ) {
        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(BASE_URL + endpoint)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")

                    if (requiresAuth) {
                        val token = sessionManager.getToken()
                        if (!token.isNullOrBlank()) {
                            setRequestProperty("Authorization", "Bearer $token")
                        }
                    }

                    if (jsonBody != null && (method == "POST" || method == "PUT" || method == "PATCH")) {
                        doOutput = true
                        OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                            writer.write(jsonBody.toString())
                            writer.flush()
                        }
                    }
                }

                val statusCode = connection.responseCode
                val stream = if (statusCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val responseText =
                    stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText) ?: ""

                mainHandler.post {
                    when {
                        statusCode in 200..299 -> {
                            callback.onSuccess(responseText)
                        }
                        statusCode == 401 && requiresAuth -> {
                            handleSessionExpired()
                            callback.onError("Session expired", 401)
                        }
                        else -> {
                            val serverMessage = extractErrorMessage(responseText, statusCode)
                            callback.onError(serverMessage, statusCode)
                        }
                    }
                }
            } catch (e: Exception) {
                mainHandler.post {
                    callback.onError(
                        e.localizedMessage ?: "Network error. Please check your connection."
                    )
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun handleSessionExpired() {
        sessionManager.clearSession()
        val intent = Intent(appContext, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(LoginActivity.EXTRA_SESSION_MESSAGE, "Session expired")
        }
        appContext.startActivity(intent)
    }

    private fun extractErrorMessage(responseText: String, statusCode: Int): String {
        return try {
            val json = JSONObject(responseText)
            json.optString("message").ifBlank {
                json.optString("error").ifBlank { "Request failed ($statusCode)" }
            }
        } catch (_: Exception) {
            if (statusCode == 401) "Invalid email or password" else "Request failed ($statusCode)"
        }
    }
}