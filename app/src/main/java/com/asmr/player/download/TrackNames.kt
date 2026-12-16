package com.asmr.player.download

import com.asmr.player.domain.AudioFormats

object TrackNames {

    fun stripExtensions(raw: String): String {
        var name = raw.substringAfterLast('/').trim()
        while (AudioFormats.extensionOf(name) in AudioFormats.mediaExtensions) {
            name = name.substringBeforeLast('.')
        }
        return name
    }

    fun stripHashPrefix(raw: String): String {
        val name = stripExtensions(raw)
        val prefix = name.substringBefore('_')
        val isHash = prefix.length == 12 && prefix.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
        return if (isHash) name.substringAfter('_', name) else name
    }

    fun normalize(raw: String): String = stripHashPrefix(raw).lowercase()
}
