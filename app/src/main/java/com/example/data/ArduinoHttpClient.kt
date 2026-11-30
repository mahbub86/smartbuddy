package com.example.data

import android.util.Log
import com.example.model.DispatchStatus
import com.example.model.RobotCommand
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ArduinoHttpClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(true)
        .build()

    fun buildCommandUrl(arduinoIp: String, command: RobotCommand): String {
        val baseUrl = normalizeBaseUrl(arduinoIp)
        return when (command) {
            is RobotCommand.Mood -> {
                // Moods: http://<IP>/mood?v=<happy|sad|angry|sleep|surprised>
                val mood = command.mood.apiValue.trim().lowercase()
                    .replace(Regex("[^a-z]"), "")
                "$baseUrl/mood?v=$mood"
            }

            is RobotCommand.Draw -> {
                // Custom 16x16 grid: http://<IP>/draw?g=<256_char_binary_string>
                // Strip spaces/newlines/non-bits so the query stays a pure 0/1 payload.
                val grid = command.grid
                    .replace("\r", "")
                    .replace("\n", "")
                    .replace(" ", "")
                    .filter { it == '0' || it == '1' }
                "$baseUrl/draw?g=$grid"
            }

            is RobotCommand.Text -> {
                // Text: http://<IP>/text?t=<URLEncoder.encode(text, "UTF-8")>
                val encoded = URLEncoder.encode(command.value, "UTF-8")
                "$baseUrl/text?t=$encoded"
            }
        }
    }

    suspend fun sendCommand(
        arduinoIp: String,
        command: RobotCommand
    ): DispatchStatus {
        val urlString = buildCommandUrl(arduinoIp, command)
        return executeGet(urlString)
    }

    suspend fun pingArduino(arduinoIp: String): DispatchStatus {
        val baseUrl = normalizeBaseUrl(arduinoIp)
        return executeGet("$baseUrl/mood?v=happy")
    }

    private suspend fun executeGet(urlString: String): DispatchStatus = withContext(Dispatchers.IO) {
        Log.i(TAG, "GET $urlString")
        try {
            val request = Request.Builder()
                .url(urlString)
                .get()
                .header("Connection", "close")
                .header("Accept", "*/*")
                .header("Accept-Encoding", "identity")
                .header("User-Agent", "SmartBuddyAndroid/1.0")
                .build()

            client.newCall(request).execute().use { response ->
                val code = response.code
                val body = response.body?.string()?.trim().orEmpty()
                Log.i(TAG, "HTTP $code for $urlString body=${body.take(160)}")

                if (code in 200..299) {
                    DispatchStatus.Success(
                        url = urlString,
                        httpCode = code,
                        responseBody = body.ifEmpty { "OK" }
                    )
                } else {
                    DispatchStatus.Error(
                        url = urlString,
                        message = "Arduino returned HTTP $code${if (body.isNotEmpty()) ": $body" else ""}"
                    )
                }
            }
        } catch (e: Exception) {
            val message = e.localizedMessage ?: e.javaClass.simpleName
            Log.e(TAG, "FAIL $urlString: $message", e)
            DispatchStatus.Error(
                url = urlString,
                message = message
            )
        }
    }

    private fun normalizeBaseUrl(rawIp: String): String {
        val trimmed = rawIp.trim().trimEnd('/')
        val clean = trimmed.ifEmpty { BuddyPreferences.DEFAULT_ARDUINO_IP }
            .removePrefix("http://")
            .removePrefix("https://")
            .trim()
            .trimEnd('/')
        return "http://$clean"
    }

    companion object {
        private const val TAG = "SmartBuddyNet"
        private const val TIMEOUT_SECONDS = 5L
    }
}
