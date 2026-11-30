package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ArduinoHttpClient
import com.example.data.BuddyPreferences
import com.example.data.LocalOfflineLlmRunner
import com.example.data.OfflineKeywordFallback
import com.example.data.OpenRouterQwenClient
import com.example.data.QwenJsonParser
import com.example.data.SpeechTranscriptNormalizer
import com.example.data.SpriteLibrary
import com.example.model.AiMode
import com.example.model.DispatchStatus
import com.example.model.PipelinePhase
import com.example.model.RobotCommand
import com.example.model.RobotMood
import com.example.model.SmartBuddyUiState
import com.example.model.SpeechLang
import com.example.speech.SpeechRecognitionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SmartBuddyViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = BuddyPreferences(application)
    private val openRouterClient = OpenRouterQwenClient()
    private val localRunner = LocalOfflineLlmRunner(application)
    private val arduinoClient = ArduinoHttpClient()

    private val speechManager = SpeechRecognitionManager(
        context = application,
        listeningChanged = { listening ->
            _uiState.update { state ->
                state.copy(
                    isListening = listening,
                    pipelinePhase = if (listening) {
                        PipelinePhase.LISTENING
                    } else if (state.pipelinePhase == PipelinePhase.LISTENING) {
                        PipelinePhase.IDLE
                    } else {
                        state.pipelinePhase
                    },
                    statusDetail = if (listening) {
                        "Listening in ${state.speechLang.shortLabel}... speak now"
                    } else {
                        state.statusDetail
                    }
                )
            }
        },
        rmsChanged = { rms ->
            _uiState.update { it.copy(rmsDb = rms) }
        },
        partialResult = { partial ->
            _uiState.update {
                it.copy(
                    liveTranscript = partial,
                    errorBanner = null,
                    statusDetail = "Heard: \"$partial\" — finishing…"
                )
            }
        },
        // Same entry path as typed "Ask Buddy Anything" so local Qwen gets identical text.
        finalResult = { transcript ->
            submitUserUtterance(transcript, fromVoice = true)
        },
        errorMessage = { message, isSoft ->
            _uiState.update {
                it.copy(
                    isListening = false,
                    pipelinePhase = if (isSoft) PipelinePhase.IDLE else PipelinePhase.ERROR,
                    statusDetail = message,
                    // Soft miss/timeouts stay as status text only — not a red error banner.
                    errorBanner = if (isSoft) null else message
                )
            }
        }
    )

    private val _uiState: MutableStateFlow<SmartBuddyUiState> = MutableStateFlow(
        SmartBuddyUiState(
            arduinoIp = prefs.arduinoIp,
            aiMode = prefs.aiMode,
            openRouterApiKey = prefs.openRouterApiKey,
            hasEnvFallbackKey = prefs.hasBuildConfigFallbackKey(),
            localModelUri = prefs.localModelUri,
            localModelName = prefs.localModelName,
            speechLang = prefs.speechLang,
            speechAvailable = speechManager.isAvailable(),
            brainSourceLabel = if (prefs.aiMode == AiMode.CLOUD_OPENROUTER) {
                "Mode 1: OpenRouter Cloud Qwen"
            } else {
                "Mode 2: Offline Local GGUF"
            }
        )
    )
    val uiState: StateFlow<SmartBuddyUiState> = _uiState.asStateFlow()

    init {
        localRunner.syncPersistedSelection(prefs.localModelUri, prefs.localModelName)
        viewModelScope.launch {
            localRunner.status.collect { modelStatus ->
                _uiState.update { it.copy(localModelStatus = modelStatus) }
            }
        }
    }

    fun toggleSettingsCard() {
        _uiState.update { it.copy(isSettingsCardExpanded = !it.isSettingsCardExpanded) }
    }

    fun onMicClicked() {
        val current = _uiState.value
        // Second press always stops — even during silence-wait after speech ends.
        if (current.isListening || speechManager.isSessionActive()) {
            _uiState.update {
                it.copy(
                    isListening = false,
                    statusDetail = if (it.liveTranscript.isNotBlank()) {
                        "Stopping… sending \"${it.liveTranscript}\""
                    } else {
                        "Stopped listening"
                    }
                )
            }
            speechManager.stopListening()
            return
        }

        _uiState.update {
            it.copy(
                errorBanner = null,
                statusDetail = "Preparing microphone..."
            )
        }
        speechManager.startListening(current.speechLang)
    }

    fun onMicrophonePermissionDenied() {
        _uiState.update {
            it.copy(
                pipelinePhase = PipelinePhase.ERROR,
                statusDetail = "Microphone permission is needed to speak commands.",
                errorBanner = "Microphone permission denied. Enable it in system settings or use Ask Buddy Anything below."
            )
        }
    }

    fun submitTypedCommand(text: String) {
        submitUserUtterance(text, fromVoice = false)
    }

    /**
     * Single gateway for typed + voice. Voice must call this with the recognized
     * string so local Qwen / OpenRouter receive the same prompt payload as Send.
     */
    private fun submitUserUtterance(text: String, fromVoice: Boolean) {
        val normalized = SpeechTranscriptNormalizer.normalize(text)
        if (normalized.isEmpty()) return

        // Avoid overlapping inferences if mic fires twice quickly.
        val phase = _uiState.value.pipelinePhase
        if (phase == PipelinePhase.THINKING || phase == PipelinePhase.SENDING_ARDUINO) {
            return
        }

        val rawTrimmed = text.trim().replace(Regex("\\s+"), " ")
        _uiState.update {
            it.copy(
                liveTranscript = normalized,
                errorBanner = null,
                statusDetail = buildString {
                    if (fromVoice) append("Voice → ") else append("Text → ")
                    append('"').append(normalized).append('"')
                    if (fromVoice && rawTrimmed != normalized) {
                        append(" (fixed STT)")
                    }
                }
            )
        }
        processTranscriptThroughPipeline(normalized)
    }

    fun setSpeechLanguage(lang: SpeechLang) {
        prefs.speechLang = lang
        _uiState.update { it.copy(speechLang = lang) }
    }

    fun updateArduinoIp(ip: String) {
        prefs.arduinoIp = ip
        _uiState.update { it.copy(arduinoIp = ip) }
    }

    fun setAiMode(mode: AiMode) {
        prefs.aiMode = mode
        _uiState.update {
            it.copy(
                aiMode = mode,
                errorBanner = null,
                brainSourceLabel = if (mode == AiMode.CLOUD_OPENROUTER) {
                    "Mode 1: OpenRouter Cloud Qwen"
                } else {
                    "Mode 2: Offline Local GGUF"
                }
            )
        }
    }

    fun updateOpenRouterApiKey(key: String) {
        prefs.openRouterApiKey = key
        _uiState.update { it.copy(openRouterApiKey = key.trim()) }
    }

    fun onLocalModelSelected(uri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val uriString = uri.toString()
        val displayName = localRunner.resolveDisplayName(uri)
        prefs.localModelUri = uriString
        prefs.localModelName = displayName
        _uiState.update {
            it.copy(
                localModelUri = uriString,
                localModelName = displayName,
                errorBanner = null
            )
        }
        localRunner.syncPersistedSelection(uriString, displayName)
        loadSelectedLocalModel()
    }

    fun loadSelectedLocalModel() {
        val uri = _uiState.value.localModelUri
        val name = _uiState.value.localModelName
        viewModelScope.launch {
            localRunner.loadModel(uri, name)
        }
    }

    fun unloadLocalModel() {
        viewModelScope.launch {
            localRunner.unloadModel()
            localRunner.syncPersistedSelection(
                _uiState.value.localModelUri,
                _uiState.value.localModelName
            )
        }
    }

    fun testArduinoConnection() {
        val ip = _uiState.value.arduinoIp
        val previewUrl = arduinoClient.buildCommandUrl(
            ip,
            RobotCommand.Mood(
                mood = RobotMood.HAPPY,
                rawJson = """{"type":"mood","value":"happy"}"""
            )
        )
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    dispatchStatus = DispatchStatus.Sending(previewUrl),
                    statusDetail = "GET $previewUrl",
                    errorBanner = null
                )
            }
            val result = arduinoClient.pingArduino(ip)
            _uiState.update {
                when (result) {
                    is DispatchStatus.Success -> it.copy(
                        dispatchStatus = result,
                        statusDetail = "OK HTTP ${result.httpCode} → ${result.url}",
                        errorBanner = null
                    )
                    is DispatchStatus.Error -> it.copy(
                        dispatchStatus = result,
                        statusDetail = "FAIL ${result.url} — ${result.message}",
                        errorBanner = "Arduino GET failed\n${result.url}\n${result.message}"
                    )
                    else -> it.copy(dispatchStatus = result)
                }
            }
        }
    }

    fun resendLastCommand() {
        val command = _uiState.value.lastCommand ?: return
        viewModelScope.launch {
            dispatchToArduino(command)
        }
    }

    fun clearErrorBanner() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    private fun processTranscriptThroughPipeline(transcript: String) {
        viewModelScope.launch {
            val state = _uiState.value

            val (rawOutput, usedBrainLabel, fallbackNotice) = when (state.aiMode) {
                AiMode.CLOUD_OPENROUTER -> {
                    val effectiveKey = prefs.effectiveOpenRouterKey()
                    if (effectiveKey.isBlank()) {
                        val fallbackJson = OfflineKeywordFallback.resolveJson(transcript)
                        Triple(
                            fallbackJson,
                            "Offline Keyword Fallback",
                            "No OpenRouter API key set yet — used offline keyword fallback."
                        )
                    } else {
                        _uiState.update {
                            it.copy(
                                pipelinePhase = PipelinePhase.THINKING,
                                statusDetail = "Asking OpenRouter Qwen 2.5...",
                                errorBanner = null
                            )
                        }
                        val cloudResult = openRouterClient.generateRobotCommandJson(
                            userTranscript = transcript,
                            apiKey = effectiveKey
                        )
                        if (cloudResult.isSuccess) {
                            val res = cloudResult.getOrThrow()
                            Triple(
                                res.rawContent,
                                "OpenRouter (${res.usedModelId})",
                                null
                            )
                        } else {
                            val errMsg = cloudResult.exceptionOrNull()?.localizedMessage
                                ?: "OpenRouter request failed."
                            _uiState.update {
                                it.copy(
                                    pipelinePhase = PipelinePhase.ERROR,
                                    statusDetail = errMsg,
                                    errorBanner = errMsg
                                )
                            }
                            return@launch
                        }
                    }
                }

                AiMode.LOCAL_OFFLINE -> {
                    // Prefer hand-crafted sprites / mood keywords over tiny GGUF freehand bits.
                    val fastHit = OfflineKeywordFallback.resolveHighConfidenceJson(transcript)
                    when {
                        fastHit != null -> Triple(
                            fastHit,
                            "Sprite/Keyword Router",
                            "Used built-in sprite/mood map (sharp OLED art)."
                        )

                        state.localModelUri.isBlank() -> Triple(
                            OfflineKeywordFallback.resolveJson(transcript),
                            "Offline Keyword Fallback",
                            "No .gguf model selected yet — used offline keyword fallback."
                        )

                        else -> {
                            _uiState.update {
                                it.copy(
                                    pipelinePhase = PipelinePhase.THINKING,
                                    statusDetail = "Running local GGUF (${state.localModelName}) on: \"$transcript\"",
                                    errorBanner = null
                                )
                            }
                            val localResult = localRunner.generateRobotCommandJson(
                                userTranscript = transcript,
                                modelUriString = state.localModelUri,
                                modelDisplayName = state.localModelName
                            )
                            if (localResult.isSuccess) {
                                Triple(
                                    localResult.getOrThrow(),
                                    "Llamatik GGUF (${state.localModelName})",
                                    null
                                )
                            } else {
                                Triple(
                                    OfflineKeywordFallback.resolveJson(transcript),
                                    "Offline Keyword Fallback",
                                    "Local GGUF failed (${localResult.exceptionOrNull()?.localizedMessage}) — used keyword fallback."
                                )
                            }
                        }
                    }
                }
            }

            _uiState.update {
                it.copy(
                    lastRawModelOutput = rawOutput,
                    brainSourceLabel = usedBrainLabel
                )
            }

            var notice = fallbackNotice
            val parsedCommand = QwenJsonParser.parse(rawOutput).getOrElse {
                // Tiny local models often mangle Bangla voice into non-JSON; keywords recover moods/draws.
                val fallbackJson = OfflineKeywordFallback.resolveJson(transcript)
                val recovered = QwenJsonParser.parse(fallbackJson)
                if (recovered.isFailure) {
                    val msg = recovered.exceptionOrNull()?.localizedMessage
                        ?: "Failed to parse Qwen JSON."
                    _uiState.update { stateNow ->
                        stateNow.copy(
                            pipelinePhase = PipelinePhase.ERROR,
                            statusDetail = msg,
                            errorBanner = msg,
                            lastRawModelOutput = rawOutput,
                            brainSourceLabel = "Parse failed"
                        )
                    }
                    return@launch
                }
                val keywordNotice =
                    "Local model JSON invalid — used keyword fallback for \"$transcript\""
                notice = keywordNotice
                _uiState.update { stateNow ->
                    stateNow.copy(
                        lastRawModelOutput = fallbackJson,
                        brainSourceLabel = "Offline Keyword Fallback",
                        statusDetail = keywordNotice
                    )
                }
                recovered.getOrThrow()
            }

            // If model/keywords asked to draw and transcript names a known sprite, force library pixels.
            val command = polishDrawWithSpriteLibrary(parsedCommand, transcript)
            _uiState.update { it.copy(lastCommand = command) }
            dispatchToArduino(command, notice)
        }
    }

    private fun polishDrawWithSpriteLibrary(
        command: RobotCommand,
        transcript: String
    ): RobotCommand {
        if (command !is RobotCommand.Draw) return command
        val sprite = SpriteLibrary.resolveFromText(transcript) ?: return command
        if (command.grid == sprite.grid) return command
        val canonical = org.json.JSONObject()
            .put("type", "draw")
            .put("grid", sprite.grid)
            .put("sprite", sprite.id)
            .toString()
        return RobotCommand.Draw(grid = sprite.grid, rawJson = canonical)
    }

    private suspend fun dispatchToArduino(
        command: RobotCommand,
        fallbackNotice: String? = null
    ) {
        val ip = _uiState.value.arduinoIp
        val targetUrl = arduinoClient.buildCommandUrl(ip, command)
        _uiState.update {
            it.copy(
                pipelinePhase = PipelinePhase.SENDING_ARDUINO,
                dispatchStatus = DispatchStatus.Sending(targetUrl),
                statusDetail = "GET $targetUrl",
                errorBanner = null
            )
        }

        val dispatchResult = arduinoClient.sendCommand(ip, command)
        _uiState.update { state ->
            when (dispatchResult) {
                is DispatchStatus.Success -> state.copy(
                    pipelinePhase = PipelinePhase.COMPLETED,
                    dispatchStatus = dispatchResult,
                    statusDetail = buildString {
                        if (!fallbackNotice.isNullOrBlank()) {
                            append(fallbackNotice)
                            append(' ')
                        }
                        append("OK HTTP ${dispatchResult.httpCode} → ${dispatchResult.url}")
                    },
                    errorBanner = null
                )

                is DispatchStatus.Error -> state.copy(
                    pipelinePhase = PipelinePhase.ERROR,
                    dispatchStatus = dispatchResult,
                    statusDetail = "FAIL ${dispatchResult.url} — ${dispatchResult.message}",
                    errorBanner = buildString {
                        if (!fallbackNotice.isNullOrBlank()) {
                            append(fallbackNotice)
                            append('\n')
                        }
                        append("Arduino GET failed\n")
                        append(dispatchResult.url)
                        append('\n')
                        append(dispatchResult.message)
                    }
                )

                else -> state
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.release()
        localRunner.release()
    }
}
