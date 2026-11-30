package com.example

import com.example.data.OfflineKeywordFallback
import com.example.data.OledMoodBitmaps
import com.example.data.QwenPromptConfig
import com.example.data.SpeechTranscriptNormalizer
import com.example.data.SpriteLibrary
import com.example.model.RobotMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QwenJsonParserTest {

    @Test
    fun moodBitmapsAreAlways256Bits() {
        RobotMood.entries.forEach { mood ->
            val grid = OledMoodBitmaps.gridForMood(mood)
            assertEquals(256, grid.length)
            assertTrue(grid.all { it == '0' || it == '1' })
        }
        assertEquals(256, OledMoodBitmaps.gridForMood(null).length)
    }

    @Test
    fun allSpritesAreExactly256Bits() {
        SpriteLibrary.ALL.forEach { sprite ->
            assertEquals(sprite.id, 256, sprite.grid.length)
            assertTrue(sprite.grid.all { it == '0' || it == '1' })
        }
    }

    @Test
    fun chatMlPromptIncludesSpriteIdsAndExamples() {
        val prompt = QwenPromptConfig.buildChatMlPrompt("Draw a cute cat")
        assertTrue(prompt.contains("128x64 OLED desk robot"))
        assertTrue(prompt.contains("Draw a cute cat"))
        assertTrue(prompt.contains("\"sprite\":\"cat\""))
        assertTrue(prompt.contains("cat, dog, fish"))
        assertTrue(prompt.endsWith("<|im_start|>assistant\n"))
    }

    @Test
    fun spriteLibraryResolvesIdsAndAliases() {
        assertEquals(256, SpriteLibrary.gridForId("moon")!!.length)
        assertEquals("cat", SpriteLibrary.resolveFromText("draw a cute kitty")!!.id)
        assertEquals("moon", SpriteLibrary.resolveFromText("চাঁদ দেখাও")!!.id)
        assertNull(SpriteLibrary.gridForId("dragon"))
    }

    @Test
    fun offlineKeywordFallbackHandlesBengaliAndEnglish() {
        val bengaliMood = OfflineKeywordFallback.resolveJson("আমি খুব অবাক হয়েছি")
        assertTrue(bengaliMood.contains("\"type\":\"mood\""))
        assertTrue(bengaliMood.contains("\"surprised\""))

        val drawCat = OfflineKeywordFallback.resolveJson("Draw a cute cat")
        assertTrue(drawCat.contains("\"type\":\"draw\""))
        assertTrue(drawCat.contains("\"sprite\":\"cat\""))

        val drawMoon = OfflineKeywordFallback.resolveJson("চাঁদ দেখাও")
        assertTrue(drawMoon.contains("\"sprite\":\"moon\""))

        val greeting = OfflineKeywordFallback.resolveJson("হ্যালো বন্ধু")
        assertTrue(greeting.contains("\"type\":\"text\""))
        assertTrue(greeting.contains("Hello Friend"))
    }

    @Test
    fun speechNormalizerFixesCommonMishears() {
        assertEquals("খুশি", SpeechTranscriptNormalizer.normalize("কুশি"))
        assertTrue(SpeechTranscriptNormalizer.normalize("bee happy").contains("happy"))
        assertEquals("draw a cat", SpeechTranscriptNormalizer.normalize("draw a cute cat"))
        assertTrue(
            SpeechTranscriptNormalizer.normalize("Draw a kitty").lowercase().contains("kitty") ||
                SpeechTranscriptNormalizer.normalize("Draw a kitty").lowercase().contains("cat")
        )
    }

    @Test
    fun highConfidenceSkipsWeakTextFallback() {
        assertNotNull(OfflineKeywordFallback.resolveHighConfidenceJson("draw a dog"))
        assertNotNull(OfflineKeywordFallback.resolveHighConfidenceJson("খুশি হও"))
        // Random free-form should fall through to GGUF
        assertNull(
            OfflineKeywordFallback.resolveHighConfidenceJson("explain quantum physics briefly")
        )
    }
}
