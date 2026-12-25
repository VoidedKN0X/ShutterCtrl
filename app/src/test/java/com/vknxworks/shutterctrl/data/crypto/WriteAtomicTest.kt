package com.vknxworks.shutterctrl.data.crypto

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

/** A save that can't be put in its place never costs the last good file. */
class WriteAtomicTest {
    private lateinit var dir: File

    @Before fun setUp() { dir = Files.createTempDirectory("atomic").toFile() }
    @After fun tearDown() { dir.deleteRecursively() }

    @Test fun aRenameThatFailsLeavesTheFileThatWasThere() {
        val target = File(dir, "a.json").apply { writeText("the last good one") }
        val tmp = object : File(dir, "a.json.tmp") {
            override fun renameTo(dest: File) = false
        }
        assertTrue(runCatching { SealedFile.writeAtomic(target, tmp, "newer".toByteArray()) }.exceptionOrNull() is IOException)
        assertArrayEquals("the last good one".toByteArray(), target.readBytes())
        // The newest copy isn't lost either.
        assertArrayEquals("newer".toByteArray(), tmp.readBytes())
    }

    @Test fun itReplacesTheFileInOneStep() {
        val target = File(dir, "a.json").apply { writeText("old") }
        val tmp = File(dir, "a.json.tmp")
        SealedFile.writeAtomic(target, tmp, "new".toByteArray())
        assertArrayEquals("new".toByteArray(), target.readBytes())
        assertTrue(!tmp.exists())
    }
}
