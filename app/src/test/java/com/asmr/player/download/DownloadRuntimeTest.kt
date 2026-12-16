package com.asmr.player.download

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadRuntimeTest {

    @Test
    fun clearRemovesPausedAndCancelledState() {
        DownloadRuntime.pause("track")
        DownloadRuntime.cancel("track")
        assertTrue(DownloadRuntime.isPaused("track"))
        assertTrue(DownloadRuntime.isCancelled("track"))

        DownloadRuntime.clear("track")

        assertFalse(DownloadRuntime.isPaused("track"))
        assertFalse(DownloadRuntime.isCancelled("track"))
    }
}
