package com.asmr.player.util

import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AtomicWritesTest {

    private val dir = Files.createTempDirectory("atomic-writes").toFile()

    @After
    fun cleanup() {
        dir.deleteRecursively()
    }

    @Test
    fun replacesExistingFileWithoutLeavingTemp() {
        val target = File(dir, "meta.json")
        target.writeText("old")

        AtomicWrites.text(target, "new")

        assertEquals("new", target.readText())
        assertFalse(File(dir, ".meta.json.tmp").exists())
    }

    @Test
    fun writesBytesToNewFile() {
        val target = File(dir, "cover.img")
        AtomicWrites.bytes(target, byteArrayOf(1, 2, 3))

        assertArrayEquals(byteArrayOf(1, 2, 3), target.readBytes())
    }
}
