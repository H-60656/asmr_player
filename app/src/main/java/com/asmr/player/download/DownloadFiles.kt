package com.asmr.player.download

import android.content.Context
import com.asmr.player.domain.AudioFormats
import java.io.File

object DownloadFiles {

    private val illegal = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")

    fun directory(context: Context, workId: Long): File =
        File(File(context.filesDir, "downloads"), workId.toString()).apply { mkdirs() }

    fun sanitize(name: String): String {
        var base = name
        repeat(3) {
            val stripped = base.replace(AudioFormats.trailingMediaExtension, "")
            if (stripped == base) return@repeat
            base = stripped
        }
        return base.replace(illegal, "_").trim().take(72).ifBlank { "track" }
    }

    fun fileName(trackHash: String, title: String, extension: String): String {
        val prefix = trackHash.substringAfterLast('/').take(12).ifBlank { "audio" }
        return "${prefix}_${sanitize(title)}.$extension"
    }

    fun readHeader(file: File): ByteArray = runCatching {
        file.inputStream().use { stream ->
            val buffer = ByteArray(12)
            val read = stream.read(buffer)
            if (read <= 0) ByteArray(0) else buffer.copyOf(read)
        }
    }.getOrDefault(ByteArray(0))
}
