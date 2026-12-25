package com.vknxworks.shutterctrl.ptp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.InputStream

/** The number of a photo on one card can be another photo on the next card. */
class SamePhotoTest {
    private class Camera(var size: Int, var name: String, var code: Int = Rc.OK, var date: String = "") : PtpTransport {
        val asked = ArrayList<Int>()
        override var onEvent: ((Int, IntArray) -> Unit)? = null
        override var onClosed: ((Throwable?) -> Unit)? = null
        override val cameraName = ""
        override val isOpen = true
        override fun transactTo(op: Int, params: IntArray, dataOut: ByteArray?, sink: (ByteArray, Int, Int) -> Unit, progress: ((Long, Long) -> Unit)?): PtpResult {
            asked += op
            val end = PtpStrings.encode("")
            val d = ObjectInfo.forSend(0x00010001, size.toLong(), name).let { it.copyOf(it.size - 3 * end.size) + PtpStrings.encode(date) + end + end }
            if (code == Rc.OK) sink(d, 0, d.size)
            return PtpResult(code, IntArray(0), null)
        }
        override fun transactStreamOut(op: Int, params: IntArray, total: Long, source: InputStream, progress: ((Long, Long) -> Unit)?) = throw AssertionError()
        override fun close() = Unit
    }

    private fun refused(c: Camera, info: ObjectInfo) = runCatching { c.mustStillHave(info) }.exceptionOrNull()

    @Test fun onlyTheSamePhotoIsTouched() {
        val c = Camera(1234, "IMG_0001.JPG")
        val seen = c.objectInfo(0x91900001.toInt())
        assertNull(refused(c, seen))
        c.size = 1235
        assertNotNull(refused(c, seen))
        c.size = 1234; c.name = "IMG_0002.JPG"
        assertNotNull(refused(c, seen))
        c.name = "IMG_0001.JPG"; c.code = 0x2009
        assertNotNull(refused(c, seen))
        assertEquals(setOf(Op.GET_OBJECT_INFO), c.asked.toSet())
    }

    @Test fun aVideoThatGrewIsDownloadedButNeverDeleted() {
        val seen = Camera(1000, "MVI_0001.MP4", date = "20260102T030405").objectInfo(7)
        fun now(size: Int, date: String = seen.captureDate, name: String = seen.fileName) = Camera(size, name, date = date)
        assertEquals(5000L, now(5000).asItIsNow(seen).size)
        assertNotNull(runCatching { now(5000).mustStillHave(seen) }.exceptionOrNull())
        assertEquals(1000L, now(1000).asItIsNow(seen).size)
        for (other in listOf(now(999), now(5000, "20260102T030406"), now(5000, name = "MVI_0002.MP4")))
            assertNotNull(runCatching { other.asItIsNow(seen) }.exceptionOrNull())
        // Without a time there is nothing to tell a grown file from another one.
        assertNotNull(runCatching { now(5000, "").asItIsNow(seen.copy(captureDate = "")) }.exceptionOrNull())
    }

    @Test fun theSamePhotoUnderAnotherNumberIsStillThatPhoto() {
        val a = Camera(1234, "IMG_0001.JPG").objectInfo(1)
        val b = Camera(1234, "IMG_0001.JPG").objectInfo(2)
        assertEquals(a.key, b.key)
    }

    @Test fun aFileIsWholeOnlyWhenItsSizeIsKnownAndArrived() {
        val over4 = 0xFFFFFFFFL
        assertEquals(Arrival.WHOLE, arrival(1000, 1000, 1000))
        assertEquals(Arrival.WHOLE, arrival(1000, 1000, -1))
        assertEquals(Arrival.SHORT, arrival(999, 1000, 1000))
        // The camera said beforehand that it would send less than it lists.
        assertEquals(Arrival.SHORT, arrival(999, 1000, 999))
        assertEquals(Arrival.SHORT, arrival(0, 1000, -1))
        // No size listed: by what the camera announced, when it did.
        assertEquals(Arrival.WHOLE, arrival(1000, 0, 1000))
        assertEquals(Arrival.SHORT, arrival(999, 0, 1000))
        assertEquals(Arrival.UNKNOWN, arrival(1000, 0, -1))
        // Over 4 GB.
        assertEquals(Arrival.WHOLE, arrival(5_000_000_000, over4, 5_000_000_000))
        assertEquals(Arrival.SHORT, arrival(4_999_999_999, over4, 5_000_000_000))
        assertEquals(Arrival.UNKNOWN, arrival(5_000_000_000, over4, over4))
        assertEquals(Arrival.UNKNOWN, arrival(5_000_000_000, over4, -1))
        assertEquals(Arrival.UNKNOWN, arrival(1001, 1000, 1000))
    }
}
