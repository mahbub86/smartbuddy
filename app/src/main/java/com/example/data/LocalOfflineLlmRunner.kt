package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.LocalModelStatus
import com.llamatik.library.platform.LlamaBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class LocalOfflineLlmRunner(
    private val context: Context
) {
    private val mutex = Mutex()

    private var loadedSourceUri: String = ""
    private var loadedCachePath: String = ""
    private var isEngineLoaded: Boolean = false

    private val _status = MutableStateFlow<LocalModelStatus>(LocalModelStatus.NotSelected)
    val status: StateFlow<LocalModelStatus> = _status.asStateFlow()

    fun syncPersistedSelection(uriString: String, fileName: String) {
        if (uriString.isBlank()) {
            if (!isEngineLoaded) {
                _status.value = LocalModelStatus.NotSelected
            }
            return
        }
        val display = fileName.ifBlank { resolveDisplayName(Uri.parse(uriString)) }
        if (loadedSourceUri == uriString && isEngineLoaded) {
            return
        }
        val cachedFile = resolveCacheFile(display)
        _status.value = LocalModelStatus.SelectedReady(
            fileName = display,
            cachedPath = if (cachedFile.exists()) cachedFile.absolutePath else ""
        )
    }

    fun resolveDisplayName(uri: Uri): String {
        var name: String? = null
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) name = cursor.getString(idx)
                    }
                }
            }
        }
        return name?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "qwen-0.8b.gguf" }
            ?: "qwen-0.8b.gguf"
    }

    suspend fun loadModel(uriString: String, displayName: String): Result<Unit> = mutex.withLock {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            val err = IllegalStateException("Offline Llamatik GGUF mode requires Android 8.0 (API 26) or higher.")
            _status.value = LocalModelStatus.Error(err.message ?: "Unsupported Android version")
            return@withLock Result.failure(err)
        }
        if (uriString.isBlank()) {
            val err = IllegalStateException("Select a local .gguf model file first.")
            _status.value = LocalModelStatus.Error(err.message ?: "No model selected")
            return@withLock Result.failure(err)
        }

        if (loadedSourceUri == uriString && isEngineLoaded && File(loadedCachePath).exists()) {
            return@withLock Result.success(Unit)
        }

        unloadInternal()

        val uri = Uri.parse(uriString)
        val fileName = displayName.ifBlank { resolveDisplayName(uri) }
        _status.value = LocalModelStatus.CopyingAndLoading(fileName)

        return@withLock withContext(Dispatchers.IO) {
            runCatching {
                val cachedFile = copyUriToCacheIfNeeded(uri, fileName)
                val initialized = LlamaBridge.initGenerateModel(cachedFile.absolutePath)
                if (!initialized) {
                    throw IllegalStateException("LlamaBridge failed to initialize $fileName.")
                }

                loadedSourceUri = uriString
                loadedCachePath = cachedFile.absolutePath
                isEngineLoaded = true
                _status.value = LocalModelStatus.Loaded(
                    fileName = fileName,
                    cachedPath = cachedFile.absolutePath
                )
            }.onFailure { throwable ->
                unloadInternal()
                _status.value = LocalModelStatus.Error(
                    throwable.localizedMessage ?: "Failed to load GGUF model with Llamatik."
                )
            }
        }
    }

    suspend fun generateRobotCommandJson(
        userTranscript: String,
        modelUriString: String,
        modelDisplayName: String
    ): Result<String> {
        if (modelUriString.isBlank()) {
            return Result.failure(
                IllegalStateException("No local .gguf model selected.")
            )
        }

        if (loadedSourceUri != modelUriString || !isEngineLoaded) {
            val loadResult = loadModel(modelUriString, modelDisplayName)
            if (loadResult.isFailure) {
                return Result.failure(
                    loadResult.exceptionOrNull()
                        ?: IllegalStateException("Could not load local .gguf model.")
                )
            }
        }

        // Normalize voice STT noise the same way typed Send does (collapse spaces).
        val cleanedUser = userTranscript.trim().replace(Regex("\\s+"), " ")
        val chatPrompt = QwenPromptConfig.buildChatMlPrompt(cleanedUser)

        return mutex.withLock {
            withContext(Dispatchers.IO) {
                runCatching {
                    val output = LlamaBridge.generate(chatPrompt).trim()
                    if (output.isEmpty()) {
                        throw IllegalStateException("Local GGUF model produced an empty response.")
                    }
                    output
                }
            }
        }
    }

    private fun copyUriToCacheIfNeeded(uri: Uri, fileName: String): File {
        val targetFile = resolveCacheFile(fileName)
        if (targetFile.exists() && targetFile.length() > 0L && loadedSourceUri == uri.toString()) {
            return targetFile
        }
        val tempFile = File(context.cacheDir, "${targetFile.name}.tmp")
        context.contentResolver.openInputStream(uri)?.use { input ->
            tempFile.outputStream().use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        } ?: throw IllegalStateException("Unable to open selected .gguf file from storage.")

        if (targetFile.exists()) {
            targetFile.delete()
        }
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        return targetFile
    }

    private fun resolveCacheFile(fileName: String): File {
        val sanitized = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "qwen-0.8b.gguf" }
        return File(context.cacheDir, sanitized)
    }

    suspend fun unloadModel() = mutex.withLock {
        unloadInternal()
    }

    private fun unloadInternal() {
        if (isEngineLoaded) {
            runCatching { LlamaBridge.nativeCancelGenerate() }
            runCatching { LlamaBridge.shutdown() }
        }
        isEngineLoaded = false
        loadedSourceUri = ""
        loadedCachePath = ""
    }

    fun release() {
        unloadInternal()
    }
}
