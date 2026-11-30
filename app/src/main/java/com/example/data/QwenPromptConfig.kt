package com.example.data

import com.example.model.RobotCommand
import com.example.model.RobotMood
import org.json.JSONObject

object QwenPromptConfig {

    val SYSTEM_PROMPT: String
        get() = """You are the brain of a 128x64 OLED desk robot. User text may be typed or speech-to-text (Bangla/English). Reply ONLY with one raw JSON object (no markdown).

Moods: {"type":"mood","value":"happy"}
value must be one of: happy, sad, angry, sleep, surprised

Drawing (PREFERRED): pick a built-in sprite id — do NOT invent 256 random bits:
{"type":"draw","sprite":"cat"}
Allowed sprite ids: ${SpriteLibrary.idsForPrompt()}

Only if none of those sprites fit, output a 16x16 grid (exactly 256 chars of 0/1):
{"type":"draw","grid":"0000000110000000..."}

Text (max 12 English chars): {"type":"text","value":"Hello Friend"}

Examples:
User: be happy → {"type":"mood","value":"happy"}
User: খুশি হও → {"type":"mood","value":"happy"}
User: I am sad → {"type":"mood","value":"sad"}
User: go to sleep → {"type":"mood","value":"sleep"}
User: draw a cat → {"type":"draw","sprite":"cat"}
User: বিড়াল আঁকো → {"type":"draw","sprite":"cat"}
User: draw a heart → {"type":"draw","sprite":"heart"}
User: চাঁদ দেখাও → {"type":"draw","sprite":"moon"}
User: hello → {"type":"text","value":"Hello Friend"}"""

    fun buildChatMlPrompt(userText: String): String {
        return buildString {
            append("<|im_start|>system\n")
            append(SYSTEM_PROMPT)
            append("<|im_end|>\n")
            append("<|im_start|>user\n")
            append(userText.trim())
            append("<|im_end|>\n")
            append("<|im_start|>assistant\n")
        }
    }
}

object QwenJsonParser {

    fun parse(rawOutput: String): Result<RobotCommand> {
        return runCatching {
            val cleaned = extractJsonObjectString(rawOutput)
                ?: throw IllegalArgumentException(
                    "AI response did not contain a valid JSON object after stripping markdown."
                )

            val json = try {
                JSONObject(cleaned)
            } catch (e: Exception) {
                throw IllegalArgumentException(
                    "Failed to parse AI JSON: ${e.localizedMessage ?: e.javaClass.simpleName}"
                )
            }

            val type = json.optString("type", "")
                .ifBlank { json.optString("command", "") }
                .trim()
                .lowercase()

            when (type) {
                "mood", "emotion", "face" -> {
                    val rawMood = json.optString("value")
                        .ifBlank { json.optString("mood") }
                        .ifBlank { json.optString("v") }
                        .ifBlank { "happy" }
                    val mood = RobotMood.fromValue(rawMood)
                    val canonical = JSONObject()
                        .put("type", "mood")
                        .put("value", mood.apiValue)
                        .toString()
                    RobotCommand.Mood(mood = mood, rawJson = canonical)
                }

                "draw", "pixel", "grid" -> {
                    val spriteId = json.optString("sprite")
                        .ifBlank { json.optString("name") }
                        .ifBlank { json.optString("object") }
                        .trim()
                        .lowercase()
                    val libraryGrid = spriteId.takeIf { it.isNotEmpty() }
                        ?.let { SpriteLibrary.gridForId(it) }

                    val rawGrid = json.optString("grid")
                        .ifBlank { json.optString("g") }
                        .ifBlank { json.optString("value") }
                    val normalizedGrid = libraryGrid
                        ?: normalizeGrid(rawGrid)
                        ?: SpriteLibrary.resolveFromText(spriteId)?.grid
                        ?: throw IllegalArgumentException(
                            "Invalid draw JSON (need sprite id or 256 bits of '0' and '1')."
                        )
                    val canonical = JSONObject()
                        .put("type", "draw")
                        .put("grid", normalizedGrid)
                        .apply {
                            if (spriteId.isNotEmpty() && SpriteLibrary.gridForId(spriteId) != null) {
                                put("sprite", spriteId)
                            }
                        }
                        .toString()
                    RobotCommand.Draw(grid = normalizedGrid, rawJson = canonical)
                }

                "text", "message", "say" -> {
                    val rawText = json.optString("value")
                        .ifBlank { json.optString("text") }
                        .ifBlank { json.optString("t") }
                        .trim()
                    if (rawText.isEmpty()) {
                        throw IllegalArgumentException("Empty text value in AI JSON response.")
                    }
                    val clamped = rawText.take(12)
                    val canonical = JSONObject()
                        .put("type", "text")
                        .put("value", clamped)
                        .toString()
                    RobotCommand.Text(value = clamped, rawJson = canonical)
                }

                else -> throw IllegalArgumentException("Unknown command type: '$type'")
            }
        }
    }

    /**
     * Strip markdown fences (``` / ```json) and extract the first balanced JSON object.
     */
    private fun extractJsonObjectString(raw: String): String? {
        val stripped = raw
            .replace(Regex("```(?:json|JSON|js|javascript)?\\s*", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()

        val start = stripped.indexOf('{')
        if (start < 0) return null

        var depth = 0
        var inQuotes = false
        var escaped = false
        for (i in start until stripped.length) {
            val ch = stripped[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (ch == '\\' && inQuotes) {
                escaped = true
                continue
            }
            if (ch == '"') {
                inQuotes = !inQuotes
                continue
            }
            if (!inQuotes) {
                if (ch == '{') depth++
                else if (ch == '}') {
                    depth--
                    if (depth == 0) {
                        return stripped.substring(start, i + 1).trim()
                    }
                }
            }
        }
        return null
    }

    private fun normalizeGrid(rawGrid: String): String? {
        // Drop spaces, newlines, and any non-bit characters before validating length.
        val bitsOnly = buildString(256) {
            for (ch in rawGrid) {
                if (ch == '0' || ch == '1') append(ch)
            }
        }
        if (bitsOnly.isEmpty()) return null
        return when {
            bitsOnly.length == 256 -> bitsOnly
            bitsOnly.length > 256 -> bitsOnly.substring(0, 256)
            else -> bitsOnly.padEnd(256, '0')
        }
    }
}

object OfflineKeywordFallback {

    /**
     * High-confidence mood/draw/greeting only. Returns null when the utterance
     * should still go to the local GGUF (unknown free-form text).
     */
    fun resolveHighConfidenceJson(userText: String): String? {
        val json = resolveJson(userText)
        return when {
            json.contains("\"type\":\"mood\"") -> json
            json.contains("\"type\":\"draw\"") -> json
            json.contains("Hello Friend") ||
                json.contains("Bye Friend") ||
                json.contains("Thank You") ||
                json.contains("Love U Too") ||
                json.contains("Good Morning") ||
                json.contains("Good Night") -> json
            else -> null
        }
    }

    fun resolveJson(userText: String): String {
        val lower = SpeechTranscriptNormalizer.normalize(userText).lowercase()

        // 1. Known sprites (hand-crafted) — prefer over freehand GGUF bits
        val drawIntent = containsAny(
            lower,
            "draw", "sketch", "pixel", "show", "আঁক", "আঁকো", "দেখাও", "আঁকো"
        )
        val sprite = SpriteLibrary.resolveFromText(lower)
        if (sprite != null && (drawIntent || isLikelyDrawOnly(lower, sprite))) {
            return """{"type":"draw","grid":"${sprite.grid}","sprite":"${sprite.id}"}"""
        }
        // Generic "draw something" with no known subject → star
        if (drawIntent && sprite == null) {
            val star = SpriteLibrary.gridForId("star")!!
            return """{"type":"draw","grid":"$star","sprite":"star"}"""
        }

        // 2. Emotion intents (English + Bengali)
        val mood = when {
            containsAny(lower, "sleep", "sleepy", "tired", "nap", "ঘুম", "ক্লান্ত") -> "sleep"
            containsAny(lower, "sad", "cry", "unhappy", "দুঃখ", "মন খারাপ", "কান্না") -> "sad"
            containsAny(lower, "angry", "mad", "furious", "রাগ", "ক্ষুব্ধ") -> "angry"
            containsAny(lower, "surpris", "shock", "wow", "amazed", "অবাক", "আশ্চর্য") -> "surprised"
            containsAny(lower, "happy", "glad", "joy", "smile", "খুশি", "আনন্দ") -> "happy"
            else -> null
        }
        if (mood != null) {
            return """{"type":"mood","value":"$mood"}"""
        }

        // 3. Greeting / short text fallback
        val reply = when {
            containsAny(lower, "hello", "hi", "hey", "salam", "হ্যালো", "সালাম", "নমস্কার") -> "Hello Friend"
            containsAny(lower, "bye", "goodbye", "বিদায়", "বিদায়") -> "Bye Friend!"
            containsAny(lower, "thank", "ধন্যবাদ") -> "Thank You!"
            containsAny(lower, "love you", "ভালোবাসি") -> "Love U Too!"
            containsAny(lower, "good morning", "সুপ্রভাত") -> "Good Morning"
            containsAny(lower, "good night", "শুভ রাত্রি") -> "Good Night"
            else -> {
                val asciiWords = userText.replace(Regex("[^A-Za-z0-9 ]"), "").trim()
                if (asciiWords.isNotEmpty()) asciiWords.take(12) else "Hello Friend"
            }
        }
        val escaped = reply.replace("\\", "\\\\").replace("\"", "\\\"")
        return """{"type":"text","value":"$escaped"}"""
    }

    /**
     * True when the utterance is basically just naming the sprite
     * ("cat", "বিড়াল") without also being a greeting that contains "buddy"/robot.
     */
    private fun isLikelyDrawOnly(lower: String, sprite: SpriteLibrary.Sprite): Boolean {
        if (sprite.id == "robot" && containsAny(lower, "hello", "hi", "hey", "buddy")) {
            return false
        }
        val compact = lower.replace(Regex("[\\s।.!,?]"), "")
        return sprite.aliases.any { alias ->
            val a = alias.replace(" ", "")
            compact == a || compact == "a$a" || compact == "the$a"
        }
    }

    private fun containsAny(text: String, vararg needles: String): Boolean =
        needles.any { text.contains(it) }
}

object OledMoodBitmaps {

    fun gridForMood(mood: RobotMood?): String {
        val rows = when (mood) {
            RobotMood.HAPPY -> listOf(
                "0000000000000000",
                "0000111111110000",
                "0011000000001100",
                "0100000000000010",
                "0100110000110010",
                "1001001001001001",
                "1000000000000001",
                "1000000000000001",
                "1000000000000001",
                "1001000000001001",
                "1000110000110001",
                "0100001111000010",
                "0100000000000010",
                "0011000000001100",
                "0000111111110000",
                "0000000000000000"
            )

            RobotMood.SAD -> listOf(
                "0000000000000000",
                "0000111111110000",
                "0011000000001100",
                "0100000000000010",
                "0100110000110010",
                "1000110000110001",
                "1000010000100001",
                "1000000000000001",
                "1000000000000001",
                "1000001111000001",
                "1000110000110001",
                "0101000000001010",
                "0100000000000010",
                "0011000000001100",
                "0000111111110000",
                "0000000000000000"
            )

            RobotMood.ANGRY -> listOf(
                "0000000000000000",
                "0000111111110000",
                "0011000000001100",
                "0100000000000010",
                "0101100000011010",
                "1000110000110001",
                "1000110000110001",
                "1000000000000001",
                "1000000000000001",
                "1000011111100001",
                "1000100000010001",
                "0100000000000010",
                "0100000000000010",
                "0011000000001100",
                "0000111111110000",
                "0000000000000000"
            )

            RobotMood.SLEEP -> listOf(
                "0000000000011110",
                "0000111111000100",
                "0011000000001000",
                "0100000000011110",
                "0100000000000010",
                "1001110000111001",
                "1000000000000001",
                "1000000000000001",
                "1000000000000001",
                "1000000110000001",
                "1000001001000001",
                "0100000110000010",
                "0100000000000010",
                "0011000000001100",
                "0000111111110000",
                "0000000000000000"
            )

            RobotMood.SURPRISED -> listOf(
                "0000000000000000",
                "0000111111110000",
                "0011000000001100",
                "0100000000000010",
                "0100110000110010",
                "1001111001111001",
                "1001111001111001",
                "1000110000110001",
                "1000000000000001",
                "1000001111000001",
                "1000010000100001",
                "0100010000100010",
                "0100001111000010",
                "0011000000001100",
                "0000111111110000",
                "0000000000000000"
            )

            null -> listOf(
                "0000000000000000",
                "0000000000000000",
                "0011111111111100",
                "0100000000000010",
                "0100110000110010",
                "0101111001111010",
                "0101111001111010",
                "0100110000110010",
                "0100000000000010",
                "0100000110000010",
                "0100000000000010",
                "0011111111111100",
                "0000000000000000",
                "0000011111100000",
                "0000000000000000",
                "0000000000000000"
            )
        }
        return rows.joinToString("")
    }
}
