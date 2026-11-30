package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CloudInferenceResult(
    val rawContent: String,
    val usedModelId: String
)

class OpenRouterQwenClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun generateRobotCommandJson(
        userTranscript: String,
        apiKey: String
    ): Result<CloudInferenceResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException(
                    "OpenRouter API key is missing."
                )
            )
        }

        val primaryResult = callModel(
            modelId = PRIMARY_MODEL_ID,
            userTranscript = userTranscript,
            apiKey = apiKey
        )
        if (primaryResult.isSuccess) {
            return@withContext primaryResult
        }

        val fallbackResult = callModel(
            modelId = FALLBACK_MODEL_ID,
            userTranscript = userTranscript,
            apiKey = apiKey
        )
        if (fallbackResult.isSuccess) {
            return@withContext fallbackResult
        }

        val primaryErr = primaryResult.exceptionOrNull()?.localizedMessage ?: "Primary model failed"
        val fallbackErr = fallbackResult.exceptionOrNull()?.localizedMessage ?: "Fallback model failed"
        Result.failure(IllegalStateException("$primaryErr (Fallback: $fallbackErr)"))
    }

    private fun callModel(
        modelId: String,
        userTranscript: String,
        apiKey: String
    ): Result<CloudInferenceResult> = runCatching {
        val messages = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", QwenPromptConfig.SYSTEM_PROMPT)
                }
            )
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", userTranscript.trim())
                }
            )
        }

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            put("temperature", 0.2)
            put("max_tokens", 512)
        }

        val requestBody = payload.toString()
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(ENDPOINT_URL)
            .addHeader("Authorization", "Bearer ${apiKey.trim()}")
            .addHeader("Content-Type", "application/json")
            .addHeader("HTTP-Referer", "https://smartbuddy.local")
            .addHeader("X-Title", "Smart Buddy AI")
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiErr = runCatching {
                    JSONObject(bodyText).optJSONObject("error")?.optString("message")
                }.getOrNull()
                val detail = apiErr?.takeIf { it.isNotBlank() }
                    ?: bodyText.take(200).ifBlank { "HTTP ${response.code}" }
                throw IllegalStateException("OpenRouter ($modelId) HTTP ${response.code}: $detail")
            }

            val root = JSONObject(bodyText)
            val choices = root.optJSONArray("choices")
                ?: throw IllegalStateException("OpenRouter returned no choices.")
            if (choices.length() == 0) {
                throw IllegalStateException("OpenRouter returned empty choices.")
            }

            val message = choices.getJSONObject(0).optJSONObject("message")
                ?: throw IllegalStateException("OpenRouter choice missing message.")
            val content = message.optString("content", "").trim()
            if (content.isEmpty()) {
                throw IllegalStateException("OpenRouter returned empty content.")
            }
            CloudInferenceResult(rawContent = content, usedModelId = modelId)
        }
    }

    companion object {
        const val ENDPOINT_URL = "https://openrouter.ai/api/v1/chat/completions"
        // Old qwen-2.5 *:free slugs were retired on OpenRouter (HTTP 404).
        const val PRIMARY_MODEL_ID = "google/gemma-4-26b-a4b-it:free"
        const val FALLBACK_MODEL_ID = "google/gemma-4-31b-it:free"
    }
}
