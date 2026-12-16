package com.asmr.player.domain

object AudioFormats {

    val audioExtensions = setOf(
        "wav", "mp3", "flac", "m4a", "m4b", "aac", "ogg", "opus",
        "aiff", "aif", "dsf", "ape", "wma", "alac", "amr",
    )

    val subtitleExtensions = setOf(
        "vtt", "lrc", "txt", "srt", "ass", "ssa",
        "sbv", "ttml", "dfxp", "sub",
    )

    val mediaExtensions = audioExtensions + subtitleExtensions

    val qualityScores = mapOf(
        "flac" to 60,
        "wav" to 40,
        "aiff" to 30,
        "aif" to 30,
        "dsf" to 30,
        "alac" to 30,
        "ape" to 25,
        "opus" to 20,
        "mp3" to 10,
        "m4a" to 10,
        "m4b" to 10,
        "aac" to 8,
        "ogg" to 5,
        "wma" to 5,
        "amr" to 3,
    )

    val trailingMediaExtension = Regex(
        "\\.(?:" + mediaExtensions.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) } + ")$",
        RegexOption.IGNORE_CASE,
    )

    fun normalizeText(value: String): String = buildString {
        value.forEach { char ->
            when {
                char.code in 0xFF01..0xFF5E -> append((char.code - 0xFEE0).toChar())
                char == '\u3000' -> append(' ')
                else -> append(char)
            }
        }
    }

    fun extensionOf(value: String): String {
        val path = value.substringBefore('?').substringBefore('#').substringAfterLast('/')
        return path.substringAfterLast('.', "").lowercase()
    }

    fun isAudio(name: String): Boolean = extensionOf(name) in audioExtensions

    fun stripAudioExtension(value: String): String {
        val trimmed = value.trim()
        val extension = extensionOf(trimmed)
        return if (extension in audioExtensions) trimmed.substringBeforeLast('.') else trimmed
    }
}
