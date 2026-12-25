package com.vknxworks.shutterctrl.data.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Encryption at rest: the sealed file format, the loss-proof move from an ordinary file, and the data key's rules. */
class SealedFileTest {
    private val key = ByteArray(32) { (it * 7 + 1).toByte() }
    private val log = "1700000000000,50.9,3.1,12.0,5.0".toByteArray()

    private fun tempDir(): File = Files.createTempDirectory("shutterctrl-test").toFile()

    /** Stands in for the Android Keystore: a wrap only its own [secret] can undo. */
    private class FakeWrapper(var secret: Byte = 7, var broken: Boolean = false) : KeyWrapper {
        override fun wrap(plain: ByteArray): ByteArray {
            if (broken) throw IllegalStateException("keystore unavailable")
            return byteArrayOf(secret) + plain.map { (it + secret).toByte() }
        }

        override fun unwrap(wrapped: ByteArray): ByteArray {
            if (broken) throw IllegalStateException("keystore unavailable")
            if (wrapped[0] != secret) throw IllegalStateException("wrong key")
            return wrapped.drop(1).map { (it - secret).toByte() }.toByteArray()
        }
    }

    @Test
    fun sealedBytesOpenAgainAndAreRecognised() {
        val sealed = SealedFile.seal(key, log)
        assertTrue(SealedFile.isSealed(sealed))
        assertFalse(SealedFile.isSealed(log))
        assertFalse(SealedFile.isSealed(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())))
        assertArrayEquals(log, SealedFile.open(key, sealed))
        assertArrayEquals(ByteArray(0), SealedFile.open(key, SealedFile.seal(key, ByteArray(0))))
    }

    @Test
    fun wrongKeyOrDamageIsRefused() {
        val sealed = SealedFile.seal(key, log)
        assertTrue(runCatching { SealedFile.open(ByteArray(32), sealed) }.exceptionOrNull() is SealedDataException)
        val damaged = sealed.copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }
        assertTrue(runCatching { SealedFile.open(key, damaged) }.exceptionOrNull() is SealedDataException)
        assertTrue(runCatching { SealedFile.open(key, log) }.exceptionOrNull() is SealedDataException)
    }

    @Test
    fun sealInPlaceReplacesTheOrdinaryFileWithACheckedCopy() {
        val dir = tempDir()
        val file = File(dir, "location-log.csv").apply { writeBytes(log) }
        val tmp = File(dir, "location-log.csv.tmp")
        assertTrue(SealedFile.sealInPlace(key, file, tmp))
        assertTrue(SealedFile.isSealed(file))
        assertFalse(tmp.exists())
        assertArrayEquals(log, SealedFile.open(key, file.readBytes()))
        // Already sealed: nothing to do.
        val before = file.readBytes()
        assertTrue(SealedFile.sealInPlace(key, file, tmp))
        assertArrayEquals(before, file.readBytes())
    }

    @Test
    fun aFailedSealLeavesTheOrdinaryFileAsItWas() {
        val dir = tempDir()
        val file = File(dir, "other.csv").apply { writeBytes(log) }
        // The temporary file can't be written (it's a folder with something in it).
        val blocked = File(dir, "other.csv.seal.tmp").apply { mkdirs(); File(this, "x").writeText("x") }
        assertFalse(SealedFile.sealInPlace(key, file, blocked))
        assertArrayEquals(log, file.readBytes())
        // A key of the wrong size can't seal anything.
        val tmp = File(dir, "t")
        assertFalse(SealedFile.sealInPlace(ByteArray(5), file, tmp))
        assertArrayEquals(log, file.readBytes())
        assertFalse(tmp.exists())
        // A file that isn't there.
        assertFalse(SealedFile.sealInPlace(key, File(dir, "missing"), tmp))
        assertFalse(File(dir, "missing").exists())
    }

    @Test
    fun dataKeyIsMadeOnceAndReadBack() {
        val dir = tempDir()
        val wrapper = FakeWrapper()
        val store = DataKeyStore(dir, wrapper)
        assertNull(store.get(create = false))
        val made = store.get(create = true)
        assertNotNull(made)
        assertArrayEquals(made, DataKeyStore(dir, wrapper).get(create = false))
    }

    @Test
    fun aKeyFileThatCantBeUnwrappedIsNeverReplaced() {
        val dir = tempDir()
        val made = DataKeyStore(dir, FakeWrapper()).get(create = true)
        val onDisk = File(dir, DataKeyStore.FILE).readBytes()
        // The Keystore key is gone (a different one answers): no key, and the key file stays.
        assertNull(DataKeyStore(dir, FakeWrapper(secret = 9)).get(create = true))
        assertArrayEquals(onDisk, File(dir, DataKeyStore.FILE).readBytes())
        assertArrayEquals(made, DataKeyStore(dir, FakeWrapper()).get(create = false))
    }

    @Test
    fun withoutAWorkingKeystoreThereIsNoKeyAndNoKeyFile() {
        val dir = tempDir()
        val wrapper = FakeWrapper(broken = true)
        val store = DataKeyStore(dir, wrapper)
        assertNull(store.get(create = true))
        assertFalse(File(dir, DataKeyStore.FILE).exists())
        // Not asked again in the same run until reset.
        wrapper.broken = false
        assertNull(store.get(create = true))
        store.reset()
        assertNotNull(store.get(create = true))
    }

    @Test
    fun startingAgainKeepsTheOldKeyFileAndMakesANewKey() {
        val dir = tempDir()
        val first = DataKeyStore(dir, FakeWrapper()).get(create = true)!!
        val store = DataKeyStore(dir, FakeWrapper(secret = 9))
        val new = store.startNew()!!
        assertFalse(first.contentEquals(new))
        assertTrue(dir.list()!!.any { it.startsWith(DataKeyStore.FILE + ".unreadable-") })
        assertArrayEquals(new, DataKeyStore(dir, FakeWrapper(secret = 9)).get(create = false))
    }
}
