package com.asmr.player.download

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackNamesTest {

    @Test
    fun stripsStackedMediaExtensions() {
        assertEquals("foo", TrackNames.stripExtensions("foo.flac.vtt"))
        assertEquals("foo", TrackNames.stripExtensions("foo.aiff.lrc"))
    }

    @Test
    fun stripsUppercaseHashPrefix() {
        assertEquals("标题", TrackNames.stripHashPrefix("ABCDEF123456_标题.flac"))
        assertEquals("标题", TrackNames.normalize("ABCDEF123456_标题.FLAC"))
    }

    @Test
    fun keepsNormalUnderscoreTitle() {
        assertEquals("a_x1n", TrackNames.stripHashPrefix("a_x1n.flac"))
    }
}
