package com.asmr.player.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFormatsTest {

    @Test
    fun recognizesExtendedAudioExtensions() {
        assertTrue(AudioFormats.isAudio("a.aac"))
        assertTrue(AudioFormats.isAudio("a.aiff"))
        assertTrue(AudioFormats.isAudio("a.dsf"))
        assertFalse(AudioFormats.isAudio("a.vtt"))
    }

    @Test
    fun recognizesExtendedSubtitleExtensions() {
        listOf("a.sbv", "a.ttml", "a.dfxp", "a.sub").forEach {
            assertTrue(it, AudioFormats.extensionOf(it) in AudioFormats.subtitleExtensions)
        }
        assertFalse("a.idx" in AudioFormats.subtitleExtensions)
    }

    @Test
    fun normalizesFullWidthText() {
        assertEquals("SE01A", AudioFormats.normalizeText("ＳＥ０１Ａ"))
        assertEquals("Track 01", AudioFormats.normalizeText("Ｔｒａｃｋ　０１"))
    }

    @Test
    fun readsExtensionFromQueryUrl() {
        assertEquals("flac", AudioFormats.extensionOf("https://cdn/a.FLAC?sign=x"))
        assertEquals("mp3", AudioFormats.extensionOf("/tmp/a.mp3#fragment"))
    }
}
