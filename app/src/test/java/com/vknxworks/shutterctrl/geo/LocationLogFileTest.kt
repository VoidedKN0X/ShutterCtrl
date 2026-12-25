package com.vknxworks.shutterctrl.geo

import com.vknxworks.shutterctrl.data.crypto.DataKeyStore
import com.vknxworks.shutterctrl.data.crypto.KeyWrapper
import com.vknxworks.shutterctrl.data.crypto.SealedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** The location log on disk: always sealed, and an ordinary one from before is read. */
class LocationLogFileTest {
    private val text = "1700000000000,50.9,3.1,12.0,5.0\n1700000030000,50.91,3.11,,"

    private fun tempDir(): File = Files.createTempDirectory("shutterctrl-log-test").toFile()

    /** Stands in for the Android Keystore: a wrap only its own [secret] can undo. */
    private class FakeWrapper(var secret: Byte = 7, var broken: Boolean = false, var busy: Boolean = false) : KeyWrapper {
        override fun isBusy(error: Throwable) = error is java.io.IOException

        override fun wrap(plain: ByteArray): ByteArray {
            if (busy) throw java.io.IOException("busy")
            if (broken) throw IllegalStateException("keystore unavailable")
            return byteArrayOf(secret) + plain.map { (it + secret).toByte() }
        }

        override fun unwrap(wrapped: ByteArray): ByteArray {
            if (busy) throw java.io.IOException("busy")
            if (broken) throw IllegalStateException("keystore unavailable")
            if (wrapped[0] != secret) throw IllegalStateException("wrong key")
            return wrapped.drop(1).map { (it - secret).toByte() }.toByteArray()
        }
    }

    @Test
    fun theLogIsWrittenSealedAndReadBack() {
        val dir = tempDir()
        val log = LocationLogFile(dir, DataKeyStore(dir, FakeWrapper()))
        assertNull(log.read())
        log.write(text)
        val file = File(dir, LocationLogFile.NAME)
        assertTrue(SealedFile.isSealed(file))
        assertFalse(File(dir, LocationLogFile.NAME + ".tmp").exists())
        assertEquals(text, log.read())
        // A new start (the key comes from its file again).
        assertEquals(text, LocationLogFile(dir, DataKeyStore(dir, FakeWrapper())).read())
        log.delete()
        assertFalse(file.exists())
    }

    @Test
    fun anOrdinaryLogFromBeforeIsReadAndThenSealed() {
        val dir = tempDir()
        val file = File(dir, LocationLogFile.NAME).apply { writeText(text) }
        val log = LocationLogFile(dir, DataKeyStore(dir, FakeWrapper()))
        assertEquals(text, log.read())
        assertTrue(SealedFile.isSealed(file))
        assertEquals(text, log.read())
    }

    @Test
    fun withoutAKeyNothingIsWritten() {
        val dir = tempDir()
        val log = LocationLogFile(dir, DataKeyStore(dir, FakeWrapper(broken = true)))
        assertFalse(log.write(text))
        assertTrue(dir.list()!!.isEmpty())
    }

    @Test
    fun aSealedLogWhoseKeyIsLostIsSetAsideAndTheKeyFileIsKept() {
        val dir = tempDir()
        LocationLogFile(dir, DataKeyStore(dir, FakeWrapper())).write(text)
        val keyFile = File(dir, DataKeyStore.FILE).readBytes()
        // The Keystore key is gone (a different one answers).
        val log = LocationLogFile(dir, DataKeyStore(dir, FakeWrapper(secret = 9)))
        assertNull(log.read())
        assertFalse(File(dir, LocationLogFile.NAME).exists())
        assertTrue(log.write(text))
        assertTrue(SealedFile.isSealed(File(dir, LocationLogFile.NAME)))
        assertTrue(dir.listFiles()!!.any { ".unreadable" in it.name && it.readBytes().contentEquals(keyFile) })
        assertEquals(text, LocationLogFile(dir, DataKeyStore(dir, FakeWrapper(secret = 9))).read())
    }

    private fun asides(dir: File) = dir.listFiles()!!.filter { it.name.startsWith(LocationLogFile.NAME + ".unreadable") }

    @Test
    fun positionsSetAsideComeBackWithinADay() {
        val dir = tempDir()
        val phone = FakeWrapper()
        LocationLogFile(dir, DataKeyStore(dir, phone)).write("1700000000000,50.9,3.1,,")
        val lost = LocationLogFile(dir, DataKeyStore(dir, FakeWrapper(secret = 9)))
        assertNull(lost.read())
        assertTrue(lost.write("1700000090000,1.0,1.0,,"))
        assertEquals(1, asides(dir).size)
        // Both keys answer.
        val both = object : KeyWrapper {
            override fun wrap(plain: ByteArray) = phone.wrap(plain)
            override fun unwrap(wrapped: ByteArray) = FakeWrapper(secret = wrapped[0]).unwrap(wrapped)
        }
        val log = LocationLogFile(dir, DataKeyStore(dir, both))
        val all = log.read()!!
        assertEquals(setOf("1700000000000,50.9,3.1,,", "1700000090000,1.0,1.0,,"), all.lines().toSet())
        assertEquals("kept until they are saved", 1, asides(dir).size)
        assertTrue(log.write(all))
        assertTrue(asides(dir).isEmpty())
        assertEquals(all, LocationLogFile(dir, DataKeyStore(dir, both)).read())
    }

    @Test
    fun positionsSetAsideGoAfterADayAndWhenTheLogIsForgotten() {
        val dir = tempDir()
        LocationLogFile(dir, DataKeyStore(dir, FakeWrapper())).write(text)
        val keys = DataKeyStore(dir, FakeWrapper(secret = 9))
        LocationLogFile(dir, keys).read()
        assertEquals(1, asides(dir).size)
        LocationLogFile(dir, keys, now = { System.currentTimeMillis() + 25 * 60 * 60_000L }).read()
        assertTrue(asides(dir).isEmpty())
        File(dir, LocationLogFile.NAME + ".unreadable-1").writeText("x")
        LocationLogFile(dir, keys).delete()
        assertTrue(asides(dir).isEmpty())
    }

    @Test
    fun forgettingTakesTheLogAndItsKeyAndANewLogWorksAtOnce() {
        val dir = tempDir()
        LocationLogFile(dir, DataKeyStore(dir, FakeWrapper())).write(text)
        // One set aside, with its key, and a new log beside it.
        val keys = DataKeyStore(dir, FakeWrapper(secret = 9))
        val log = LocationLogFile(dir, keys)
        assertNull(log.read())
        assertTrue(log.write(text))
        assertTrue(dir.list()!!.size > 4)
        assertTrue(log.forget())
        assertEquals(emptyList<String>(), dir.list()!!.toList())
        // The same run goes on: what is written now opens after a restart.
        assertTrue(log.write("1700000090000,1.0,1.0,,"))
        assertEquals("1700000090000,1.0,1.0,,", LocationLogFile(dir, DataKeyStore(dir, FakeWrapper(secret = 9))).read())
    }

    @Test
    fun aLogThatCannotBeDeletedKeepsItsKeyAndIsSaid() {
        val dir = tempDir()
        val log = LocationLogFile(dir, DataKeyStore(dir, FakeWrapper()))
        // A folder with something in it can't be deleted as a file.
        val stuck = File(dir, LocationLogFile.NAME + ".unreadable-1").apply { mkdirs(); File(this, "x").writeText("x") }
        assertTrue(log.write(text))
        assertFalse(log.delete())
        assertFalse(log.forget())
        assertTrue(File(dir, DataKeyStore.FILE).exists())
        stuck.deleteRecursively()
        assertTrue(log.forget())
        assertEquals(emptyList<String>(), dir.list()!!.toList())
    }

    @Test
    fun whileThePhoneIsBusyTheLogWaits() {
        val dir = tempDir()
        LocationLogFile(dir, DataKeyStore(dir, FakeWrapper())).write(text)
        val file = File(dir, LocationLogFile.NAME)
        val before = file.readBytes()
        val phone = FakeWrapper(busy = true)
        val keys = DataKeyStore(dir, phone)
        val log = LocationLogFile(dir, keys)
        assertNull(log.read())
        assertTrue(log.waiting)
        assertFalse(log.write("1700000090000,1.0,1.0,,"))
        assertTrue(before.contentEquals(file.readBytes()))
        phone.busy = false
        keys.reset()
        assertEquals(text, log.read())
        assertTrue(log.write(text))
    }

    @Test
    fun mergeAddsTheSavedFixesToTheOnesAlreadyThere() {
        val t = LocationTrack()
        val now = 1700000060000L
        t.add(Fix(1700000015000L, 51.0, 4.0), now)
        t.merge(text, now)
        assertEquals(3, t.size)
        assertEquals(50.9, t.match(1700000000000L)!!.lat, 0.0)
        assertEquals(51.0, t.match(1700000015000L)!!.lat, 0.0)
        assertEquals(3.11, t.match(1700000030000L)!!.lon, 0.0)
        t.merge("", now)
        assertEquals(3, t.size)
    }
}
