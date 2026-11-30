package com.example.model

enum class AiMode {
    CLOUD_OPENROUTER,
    LOCAL_OFFLINE
}

enum class SpeechLang(val localeTag: String?, val shortLabel: String) {
    AUTO(null, "Auto"),
    BENGALI("bn-BD", "বাংলা"),
    ENGLISH("en-US", "English")
}

enum class RobotMood(val apiValue: String, val displayName: String) {
    HAPPY("happy", "Happy"),
    SAD("sad", "Sad"),
    ANGRY("angry", "Angry"),
    SLEEP("sleep", "Sleepy"),
    SURPRISED("surprised", "Surprised");

    companion object {
        fun fromValue(raw: String): RobotMood {
            val normalized = raw.trim().lowercase()
            return entries.firstOrNull { it.apiValue == normalized } ?: when {
                normalized.contains("sleep") || normalized.contains("tired") -> SLEEP
                normalized.contains("ang") || normalized.contains("mad") -> ANGRY
                normalized.contains("surp") || normalized.contains("shock") || normalized.contains("wow") -> SURPRISED
                normalized.contains("sad") || normalized.contains("cry") -> SAD
                else -> HAPPY
            }
        }
    }
}

sealed interface RobotCommand {
    val rawJson: String

    data class Mood(
        val mood: RobotMood,
        override val rawJson: String
    ) : RobotCommand

    data class Draw(
        val grid: String,
        override val rawJson: String
    ) : RobotCommand

    data class Text(
        val value: String,
        override val rawJson: String
    ) : RobotCommand
}

sealed interface DispatchStatus {
    data object Idle : DispatchStatus
    data class Sending(val url: String) : DispatchStatus
    data class Success(
        val url: String,
        val httpCode: Int,
        val responseBody: String
    ) : DispatchStatus

    data class Error(
        val url: String,
        val message: String
    ) : DispatchStatus
}

sealed interface LocalModelStatus {
    data object NotSelected : LocalModelStatus
    data class SelectedReady(val fileName: String, val cachedPath: String) : LocalModelStatus
    data class CopyingAndLoading(val fileName: String) : LocalModelStatus
    data class Loaded(val fileName: String, val cachedPath: String) : LocalModelStatus
    data class Error(val message: String) : LocalModelStatus
}

enum class PipelinePhase {
    IDLE,
    LISTENING,
    THINKING,
    SENDING_ARDUINO,
    COMPLETED,
    ERROR
}

data class SmartBuddyUiState(
    val arduinoIp: String = "192.168.68.53",
    val aiMode: AiMode = AiMode.CLOUD_OPENROUTER,
    val openRouterApiKey: String = "",
    val hasEnvFallbackKey: Boolean = false,
    val localModelUri: String = "",
    val localModelName: String = "",
    val localModelStatus: LocalModelStatus = LocalModelStatus.NotSelected,
    val isSettingsCardExpanded: Boolean = false,
    val speechLang: SpeechLang = SpeechLang.AUTO,
    val isListening: Boolean = false,
    val rmsDb: Float = 0f,
    val liveTranscript: String = "",
    val pipelinePhase: PipelinePhase = PipelinePhase.IDLE,
    val statusDetail: String = "Ready. Tap the mic or ask Buddy below in বাংলা or English.",
    val brainSourceLabel: String = "Mode 1: OpenRouter Cloud Qwen",
    val lastCommand: RobotCommand? = null,
    val lastRawModelOutput: String = "",
    val dispatchStatus: DispatchStatus = DispatchStatus.Idle,
    val speechAvailable: Boolean = true,
    val errorBanner: String? = null
)
