package com.example.data

/**
 * Fixes common Google STT mishears for Bangla/English robot commands
 * before the text reaches local Qwen / keyword routing.
 */
object SpeechTranscriptNormalizer {

    private val phraseReplacements: List<Pair<Regex, String>> = listOf(
        // English mood / draw mishears
        Regex("\\bbe happy\\b", RegexOption.IGNORE_CASE) to "be happy",
        Regex("\\bbee happy\\b", RegexOption.IGNORE_CASE) to "be happy",
        Regex("\\bmake me happy\\b", RegexOption.IGNORE_CASE) to "happy",
        Regex("\\bi am happy\\b", RegexOption.IGNORE_CASE) to "happy",
        Regex("\\bi'm happy\\b", RegexOption.IGNORE_CASE) to "happy",
        Regex("\\bi am sad\\b", RegexOption.IGNORE_CASE) to "sad",
        Regex("\\bi'm sad\\b", RegexOption.IGNORE_CASE) to "sad",
        Regex("\\bgo to sleep\\b", RegexOption.IGNORE_CASE) to "sleep",
        Regex("\\bgood night\\b", RegexOption.IGNORE_CASE) to "good night",
        Regex("\\bdraw (a |an |the )?(cute )?cat\\b", RegexOption.IGNORE_CASE) to "draw a cat",
        Regex("\\bdraw (a |an |the )?(cute )?dog\\b", RegexOption.IGNORE_CASE) to "draw a dog",
        Regex("\\bdraw (a |an |the )?heart\\b", RegexOption.IGNORE_CASE) to "draw a heart",
        Regex("\\bdraw (a |an |the )?star\\b", RegexOption.IGNORE_CASE) to "draw a star",
        Regex("\\bdraw (a |an |the )?car\\b", RegexOption.IGNORE_CASE) to "draw a car",
        Regex("\\bdraw (a |an |the )?fish\\b", RegexOption.IGNORE_CASE) to "draw a fish",
        Regex("\\bdraw (a |an |the )?bird\\b", RegexOption.IGNORE_CASE) to "draw a bird",
        Regex("\\bdraw (a |an |the )?house\\b", RegexOption.IGNORE_CASE) to "draw a house",
        Regex("\\bdraw (a |an |the )?sun\\b", RegexOption.IGNORE_CASE) to "draw a sun",
        Regex("\\bdraw (a |an |the )?moon\\b", RegexOption.IGNORE_CASE) to "draw a moon",
        Regex("\\bdraw (a |an |the )?tree\\b", RegexOption.IGNORE_CASE) to "draw a tree",
        Regex("\\bdraw (a |an |the )?flower\\b", RegexOption.IGNORE_CASE) to "draw a flower",
        Regex("\\bdraw (a |an |the )?robot\\b", RegexOption.IGNORE_CASE) to "draw a robot",
        Regex("\\bshow (a |an |the )?cat\\b", RegexOption.IGNORE_CASE) to "draw a cat",
        Regex("\\bkit+y\\b", RegexOption.IGNORE_CASE) to "kitty",
        Regex("\\bcatch\\b", RegexOption.IGNORE_CASE) to "cat",
        Regex("\\bcart\\b", RegexOption.IGNORE_CASE) to "car",
        Regex("\\bhart\\b", RegexOption.IGNORE_CASE) to "heart",
        Regex("\\bhard\\b", RegexOption.IGNORE_CASE) to "heart",
        Regex("\\bangry face\\b", RegexOption.IGNORE_CASE) to "angry",
        Regex("\\bsad face\\b", RegexOption.IGNORE_CASE) to "sad",
        Regex("\\bhappy face\\b", RegexOption.IGNORE_CASE) to "happy",
        Regex("\\bsurprise[d]? face\\b", RegexOption.IGNORE_CASE) to "surprised",

        // Bangla STT variants / phonetic English
        Regex("কুশি") to "খুশি",
        Regex("খুসি") to "খুশি",
        Regex("খুশী") to "খুশি",
        Regex("দুক্খ") to "দুঃখ",
        Regex("দুখি") to "দুঃখ",
        Regex("রাগা") to "রাগ",
        Regex("ঘুম পাচ্ছে") to "ঘুম",
        Regex("ঘুমাও") to "ঘুম",
        Regex("অবাক হয়েছি") to "অবাক",
        Regex("অবাক হয়েছি") to "অবাক",
        Regex("বিরাল") to "বিড়াল",
        Regex("বিড়ালটা") to "বিড়াল",
        Regex("বিড়ালটা") to "বিড়াল",
        Regex("গাড়ি আঁক") to "গাড়ি আঁকো",
        Regex("গাড়ি আঁক") to "গাড়ি আঁকো",
        Regex("আকো") to "আঁকো",
        Regex("দেখা") to "দেখাও",
        Regex("\\bkhushi\\b", RegexOption.IGNORE_CASE) to "খুশি",
        Regex("\\bdukho\\b", RegexOption.IGNORE_CASE) to "দুঃখ",
        Regex("\\brag\\b", RegexOption.IGNORE_CASE) to "রাগ",
        Regex("\\bghum\\b", RegexOption.IGNORE_CASE) to "ঘুম",
        Regex("\\bobak\\b", RegexOption.IGNORE_CASE) to "অবাক",
        Regex("\\bbiral\\b", RegexOption.IGNORE_CASE) to "বিড়াল",
        Regex("\\bgari\\b", RegexOption.IGNORE_CASE) to "গাড়ি"
    )

    private val tokenReplacements: Map<String, String> = mapOf(
        // English singles often mangled by STT
        "happi" to "happy",
        "hapy" to "happy",
        "heppe" to "happy",
        "slep" to "sleep",
        "sleeping" to "sleep",
        "angery" to "angry",
        "angr" to "angry",
        "surprize" to "surprised",
        "suprise" to "surprised",
        "surpriseded" to "surprised",
        "doge" to "dog",
        "dawg" to "dog",
        "kat" to "cat",
        "catt" to "cat",
        "hearh" to "heart",
        "starr" to "star",
        "moonlight" to "moon",
        "sunny" to "sun",
        "floweres" to "flower",
        "flowers" to "flower",
        "hause" to "house",
        "homes" to "house"
    )

    fun normalize(raw: String): String {
        var text = raw.trim().replace(Regex("\\s+"), " ")
        if (text.isEmpty()) return text

        for ((pattern, replacement) in phraseReplacements) {
            text = pattern.replace(text, replacement)
        }

        text = text.split(' ').joinToString(" ") { token ->
            val key = token.lowercase()
            tokenReplacements[key] ?: token
        }

        return text.trim().replace(Regex("\\s+"), " ")
    }
}
