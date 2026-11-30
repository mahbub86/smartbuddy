package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import com.example.model.AiMode
import com.example.model.SpeechLang

class BuddyPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var arduinoIp: String
        get() = prefs.getString(KEY_ARDUINO_IP, DEFAULT_ARDUINO_IP) ?: DEFAULT_ARDUINO_IP
        set(value) {
            prefs.edit().putString(KEY_ARDUINO_IP, value.trim().ifEmpty { DEFAULT_ARDUINO_IP }).apply()
        }

    var aiMode: AiMode
        get() {
            val saved = prefs.getString(KEY_AI_MODE, AiMode.CLOUD_OPENROUTER.name)
            return runCatching { AiMode.valueOf(saved ?: AiMode.CLOUD_OPENROUTER.name) }
                .getOrDefault(AiMode.CLOUD_OPENROUTER)
        }
        set(value) {
            prefs.edit().putString(KEY_AI_MODE, value.name).apply()
        }

    var openRouterApiKey: String
        get() = prefs.getString(KEY_OPENROUTER_API_KEY, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_OPENROUTER_API_KEY, value.trim()).apply()
        }

    var localModelUri: String
        get() = prefs.getString(KEY_LOCAL_MODEL_URI, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LOCAL_MODEL_URI, value.trim()).apply()
        }

    var localModelName: String
        get() = prefs.getString(KEY_LOCAL_MODEL_NAME, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LOCAL_MODEL_NAME, value.trim()).apply()
        }

    var speechLang: SpeechLang
        get() {
            val saved = prefs.getString(KEY_SPEECH_LANG, SpeechLang.AUTO.name)
            return runCatching { SpeechLang.valueOf(saved ?: SpeechLang.AUTO.name) }
                .getOrDefault(SpeechLang.AUTO)
        }
        set(value) {
            prefs.edit().putString(KEY_SPEECH_LANG, value.name).apply()
        }

    fun effectiveOpenRouterKey(): String {
        val userKey = openRouterApiKey.trim()
        if (userKey.isNotEmpty()) return userKey
        val buildKey = runCatching { BuildConfig.OPENROUTER_API_KEY }.getOrDefault("").trim()
        return if (buildKey.isNotEmpty() && buildKey != PLACEHOLDER_KEY) buildKey else ""
    }

    fun hasBuildConfigFallbackKey(): Boolean {
        val buildKey = runCatching { BuildConfig.OPENROUTER_API_KEY }.getOrDefault("").trim()
        return buildKey.isNotEmpty() && buildKey != PLACEHOLDER_KEY
    }

    companion object {
        private const val PREFS_NAME = "smart_buddy_prefs"
        private const val KEY_ARDUINO_IP = "arduino_ip"
        private const val KEY_AI_MODE = "ai_mode"
        private const val KEY_OPENROUTER_API_KEY = "openrouter_api_key"
        private const val KEY_LOCAL_MODEL_URI = "local_model_uri"
        private const val KEY_LOCAL_MODEL_NAME = "local_model_name"
        private const val KEY_SPEECH_LANG = "speech_lang"
        private const val PLACEHOLDER_KEY = "MY_OPENROUTER_API_KEY"
        const val DEFAULT_ARDUINO_IP = "192.168.68.53"
    }
}
