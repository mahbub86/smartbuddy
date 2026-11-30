package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.model.SpeechLang

/**
 * Mic toggles: first tap starts, second tap stops.
 * Session stays "active" through silence wait so a second press always stops
 * instead of accidentally starting a new listen.
 */
class SpeechRecognitionManager(
    private val context: Context,
    private val listeningChanged: (Boolean) -> Unit,
    private val rmsChanged: (Float) -> Unit,
    private val partialResult: (String) -> Unit,
    private val finalResult: (String) -> Unit,
    private val errorMessage: (message: String, isSoft: Boolean) -> Unit
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    /** True from start until user stop / final transcript / hard error. */
    private var sessionActive = false
    private var ignoreNextError = false
    private var lastPartial: String = ""
    private var deliveredFinalForSession = false
    private var userRequestedStop = false

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun isSessionActive(): Boolean = sessionActive

    fun startListening(language: SpeechLang) {
        if (!isAvailable()) {
            errorMessage(
                "Speech recognition service is not available on this device.",
                false
            )
            return
        }

        cancelQuietly()
        ensureRecognizer()

        lastPartial = ""
        deliveredFinalForSession = false
        userRequestedStop = false
        sessionActive = true

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            // Slightly longer listen window (~2.8–3.5s silence).
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 3200)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                3500
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                2800
            )

            when (language) {
                SpeechLang.BENGALI -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                }
                SpeechLang.ENGLISH -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
                }
                SpeechLang.AUTO -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                }
            }
        }

        try {
            ignoreNextError = false
            listeningChanged(true)
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            endSessionUi()
            errorMessage(
                e.localizedMessage ?: "Failed to start microphone recognition.",
                false
            )
        }
    }

    /**
     * Second mic press: stop capture immediately, then send whatever was heard.
     */
    fun stopListening() {
        if (!sessionActive) {
            deliverPartialIfNeeded()
            return
        }

        userRequestedStop = true
        // Flip UI off right away so the button returns to Mic.
        listeningChanged(false)
        rmsChanged(0f)

        runCatching { speechRecognizer?.stopListening() }

        // Finalize with partial if engine is slow / returns soft error.
        mainHandler.postDelayed({ deliverPartialIfNeeded() }, 600)
    }

    fun release() {
        ignoreNextError = true
        mainHandler.removeCallbacksAndMessages(null)
        cancelQuietly()
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    private fun endSessionUi() {
        sessionActive = false
        listeningChanged(false)
        rmsChanged(0f)
    }

    private fun cancelQuietly() {
        mainHandler.removeCallbacksAndMessages(null)
        ignoreNextError = true
        sessionActive = false
        runCatching { speechRecognizer?.cancel() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    private fun deliverTranscript(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || deliveredFinalForSession) return
        deliveredFinalForSession = true
        sessionActive = false
        mainHandler.removeCallbacksAndMessages(null)
        listeningChanged(false)
        rmsChanged(0f)
        finalResult(cleaned)
    }

    private fun deliverPartialIfNeeded() {
        if (deliveredFinalForSession) return
        val pending = lastPartial.trim()
        if (pending.isNotEmpty()) {
            deliverTranscript(pending)
        } else if (userRequestedStop) {
            sessionActive = false
            listeningChanged(false)
        }
    }

    private fun ensureRecognizer() {
        if (speechRecognizer != null) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (sessionActive && !userRequestedStop) {
                        listeningChanged(true)
                    }
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    if (sessionActive && !userRequestedStop) {
                        rmsChanged(rmsdB)
                    }
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    // Keep sessionActive=true until results/stop so a second mic
                    // press still means Stop, not Start.
                    if (!userRequestedStop && sessionActive) {
                        listeningChanged(true)
                    }
                }

                override fun onError(error: Int) {
                    val wasIgnoring = ignoreNextError
                    ignoreNextError = false
                    rmsChanged(0f)

                    if (wasIgnoring) {
                        deliverPartialIfNeeded()
                        return
                    }

                    val soft = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_CLIENT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY

                    if (soft && lastPartial.isNotBlank()) {
                        deliverTranscript(lastPartial)
                        return
                    }

                    sessionActive = false
                    listeningChanged(false)
                    errorMessage(mapSpeechError(error), soft)
                }

                override fun onResults(results: Bundle?) {
                    rmsChanged(0f)
                    val matches = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        .orEmpty()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }

                    val best = matches.firstOrNull()
                        ?: lastPartial.trim().takeIf { it.isNotEmpty() }

                    if (best != null) {
                        deliverTranscript(best)
                    } else {
                        sessionActive = false
                        listeningChanged(false)
                        errorMessage(
                            "No speech detected. Tap the mic and try again.",
                            true
                        )
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull { it.isNotBlank() }
                        ?.trim()
                    if (partial != null) {
                        lastPartial = partial
                        partialResult(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
    }

    private fun mapSpeechError(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
        SpeechRecognizer.ERROR_CLIENT -> "Ready. Tap the mic and speak again."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Speech needs internet (or an offline language pack). Check connection and retry."
        SpeechRecognizer.ERROR_NO_MATCH ->
            "Didn't catch that. Tap mic again, or switch language to বাংলা / English."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Mic is busy. Tap again in a moment."
        SpeechRecognizer.ERROR_SERVER -> "Speech recognition server error."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
            "No voice heard. Hold the phone closer and tap the mic again."
        else -> "Speech recognition error (code $code)."
    }
}
