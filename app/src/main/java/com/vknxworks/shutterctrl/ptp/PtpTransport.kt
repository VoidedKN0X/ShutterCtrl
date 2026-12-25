package com.vknxworks.shutterctrl.ptp

import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.InputStream

/** The outcome of one PTP transaction: the response code and parameters, and the data the camera sent (if any). */
class PtpResult(val code: Int, val params: IntArray, val data: ByteArray?)

/**
 * One way of reaching the camera: PTP/IP over TCP ([PtpIpClient]) or PTP over a USB cable ([PtpUsbClient]).
 * Operations, datasets and events are the same on both; only the framing differs. Blocking; call from a
 * background thread. One transaction at a time.
 */
interface PtpTransport : Closeable {
    /** Called on the transport's event thread for every PTP event (code, params). Canon EOS uses GetEvent polling instead. */
    var onEvent: ((Int, IntArray) -> Unit)?

    /** Called once when the connection fails or closes (null when [close] was called on purpose). */
    var onClosed: ((Throwable?) -> Unit)?

    /** The name the camera gave itself during set-up, or "" when the transport has none. */
    val cameraName: String

    val isOpen: Boolean

    /**
     * A transaction whose incoming data goes to [sink] in pieces (downloads), with [progress] getting
     * (bytes so far, total or -1).
     */
    fun transactTo(
        op: Int,
        params: IntArray,
        dataOut: ByteArray?,
        sink: (ByteArray, Int, Int) -> Unit,
        progress: ((Long, Long) -> Unit)?,
    ): PtpResult

    /**
     * A transaction that sends [total] bytes read from [source] (SendObject of a large file) without
     * holding the file in memory. [progress] gets (bytes sent, total).
     */
    fun transactStreamOut(op: Int, params: IntArray, total: Long, source: InputStream, progress: ((Long, Long) -> Unit)?): PtpResult

    /**
     * A transaction with optional data out; incoming data is collected in memory, up to [MAX_IN_MEMORY]
     * (datasets, events, thumbnails and live view frames are far smaller; files are streamed with [transactTo]).
     */
    fun transact(op: Int, params: IntArray = IntArray(0), dataOut: ByteArray? = null): PtpResult {
        val buf = ByteArrayOutputStream()
        var got = false
        val r = transactTo(op, params, dataOut, { b, off, len ->
            got = true
            if (len > MAX_IN_MEMORY - buf.size()) throw PtpException("The camera sent more data than expected")
            buf.write(b, off, len)
        }, null)
        return PtpResult(r.code, r.params, if (got) buf.toByteArray() else null)
    }

    companion object {
        /** Largest answer kept in memory by [transact]. */
        const val MAX_IN_MEMORY = 32 * 1024 * 1024
    }
}

fun PtpTransport.ok(op: Int, params: IntArray = IntArray(0), data: ByteArray? = null): PtpResult {
    val r = transact(op, params, data)
    if (r.code != Rc.OK) throw PtpException("${"0x%04X".format(op)} → ${Rc.name(r.code)}", r.code)
    return r
}

fun PtpTransport.objectInfo(handle: Int): ObjectInfo =
    ObjectInfo.parse(handle, ok(Op.GET_OBJECT_INFO, intArrayOf(handle)).data ?: throw PtpException("No object info"))

/** Whether a whole file arrived. */
enum class Arrival { WHOLE, SHORT, UNKNOWN }

/**
 * Compares the [got] bytes with the [size] the camera lists, or else with what it [announced] when it started sending. PTP has
 * 32 bits for a size, so a file over 4 GB (0xFFFFFFFF) has none, and 0 or less means the camera doesn't say. More bytes than
 * expected are kept but not trusted either.
 */
fun arrival(got: Long, size: Long, announced: Long): Arrival {
    val expected = size.takeIf { it in 1 until 0xFFFFFFFFL } ?: announced.takeIf { it > 0 && it != 0xFFFFFFFFL } ?: return Arrival.UNKNOWN
    return if (got == expected) Arrival.WHOLE else if (got < expected) Arrival.SHORT else Arrival.UNKNOWN
}

/** Throws when the camera has another file under [info]'s number by now: another card, or another camera. */
fun PtpTransport.mustStillHave(info: ObjectInfo) {
    if (objectInfo(info.handle).key != info.key) throw NotOnCardException(info.fileName)
}

/**
 * [info] as the camera lists it now, for a download. A file that was still being written when the camera reported it, such
 * as a video, has grown since: the same name and time under the same number, and more bytes. Anything else is refused as in
 * [mustStillHave], and deleting stays with that one.
 */
fun PtpTransport.asItIsNow(info: ObjectInfo): ObjectInfo {
    val now = objectInfo(info.handle)
    val grown = now.fileName == info.fileName && info.captureDate.isNotBlank() && now.captureDate == info.captureDate && now.size > info.size
    if (now.key != info.key && !grown) throw NotOnCardException(info.fileName)
    return now
}

/** The camera has another file under this number by now. */
class NotOnCardException(val fileName: String) : PtpException("$fileName isn't on this card")

/** Fewer bytes came than the file has. */
class CutShortException(val fileName: String, bytes: Long) : PtpException("$fileName ended after $bytes bytes")
