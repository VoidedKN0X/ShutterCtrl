package com.vknxworks.shutterctrl.ptp

import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * The USB transport: PTP containers over the camera's bulk-out and bulk-in endpoints, events on its
 * interrupt endpoint. Blocking; call from a background thread. One transaction at a time.
 *
 * Bulk-in is read as a stream of transfers, so a container split over several transfers, several
 * containers in one transfer, and zero-length packets after a container that fills its last packet are
 * all handled the same way.
 */
class PtpUsbClient(
    private val pipe: UsbPipe,
    override val cameraName: String = "",
    /** One bulk transfer's timeout. */
    private val transferTimeoutMs: Int = 5_000,
    /** How long the camera may stay silent while we wait for data or a response. */
    private val answerTimeoutMs: Long = 60_000,
) : PtpTransport {

    override var onEvent: ((Int, IntArray) -> Unit)? = null
    override var onClosed: ((Throwable?) -> Unit)? = null

    private val closeLock = Any()
    @Volatile private var closed = false
    override val isOpen get() = !closed

    private var lastTid = 0
    private var sessionOpen = false

    /** What happened while connecting (and any USB trouble later), for the error report. At most [LOG_LINES] lines. */
    private val log = java.util.concurrent.CopyOnWriteArrayList<String>()
    val setupLog: List<String> get() = log.toList()

    /** What the client is doing right now, for error messages ("0x1002 OpenSession: waiting for the response"). */
    @Volatile private var phase = "starting"

    /** Bulk-in errors in a row (not timeouts); see [readTransfer]. */
    private var inErrors = 0

    /** While an OpenSession try runs ([openSession]): when it gives up waiting. 0 otherwise. */
    private var startDeadlineNs = 0L

    /** An OpenSession try got no usable answer: try again instead of closing the connection. */
    private class StartNoAnswer(message: String) : Exception(message)

    /** Transfer size: large, and a whole number of packets so only the last transfer of a container is short. */
    private val chunk = (CHUNK / pipe.maxPacketSize.coerceAtLeast(1)).coerceAtLeast(1) * pipe.maxPacketSize.coerceAtLeast(1)
    private val inBuf = ByteArray(chunk)
    /** Bytes asked for per bulk-in transfer: [chunk], or [PtpUsb.SMALL_TRANSFER] after repeated USB errors. */
    private var inLen = chunk
    private var inPos = 0
    private var inEnd = 0
    private val outBuf = ByteArray(chunk)
    private var eventThread: Thread? = null

    /** Something on the phone's side failed mid-transaction (the file, the storage): cancel, keep the session. */
    private class LocalFailure(cause: Throwable) : Exception(cause)

    private fun note(line: String) {
        if (log.size < LOG_LINES) log.add(line)
    }

    /**
     * Asks the camera's status (Get Device Status, for the report only), reads whatever an earlier session
     * left unread on the bulk-in endpoint, then starts listening for events.
     *
     * No Device Reset here: libgphoto2 found that an EOS R50 with an interrupted session recovers by
     * itself unless it gets a class reset, and only resets when OpenSession goes unanswered ([openSession]).
     */
    fun start() {
        phase = "Get Device Status"
        val status = runCatching { pipe.deviceStatus() }.getOrNull()
        note(
            if (status == null) "Get Device Status (0x67): no answer"
            else "Get Device Status (0x67): ${Rc.describe(status.code)}" +
                if (status.params.isEmpty()) "" else " " + status.params.joinToString(" ") { "0x%08X".format(it) },
        )
        phase = "reading left-over data"
        val left = drainPending()
        note("Left over on bulk-in from an earlier session: $left bytes")
        if (pipe.interruptPacketSize > 0) {
            eventThread = Thread({ eventLoop() }, "ptpusb-events").apply { isDaemon = true; start() }
        }
    }

    /**
     * libgphoto2's ptp_usb_drain_pending: a Canon EOS R50 or M50 doesn't answer OpenSession while the data
     * or response of an interrupted session is still unread. Reads single packets with a short timeout
     * (pending data arrives at once) until nothing comes or a whole response container ends it.
     */
    private fun drainPending(): Long {
        val size = pipe.maxPacketSize.coerceAtLeast(1)
        var total = 0L
        val until = System.nanoTime() + DRAIN_LIMIT_MS * 1_000_000L
        var n = pipe.bulkIn(inBuf, 0, size, PENDING_TIMEOUT_MS)
        while (!closed && System.nanoTime() < until) {
            // A zero-length packet may end the data before the response.
            if (n == 0) n = pipe.bulkIn(inBuf, 0, size, PENDING_TIMEOUT_MS)
            if (n <= 0) break
            total += n
            if (PtpUsb.isWholeResponse(inBuf, n)) break
            n = pipe.bulkIn(inBuf, 0, size, PENDING_TIMEOUT_MS)
        }
        inPos = 0
        inEnd = 0
        return total
    }

    /**
     * OpenSession over USB with libgphoto2's retries ([UsbStart]): each try waits [START_TIMEOUT_MS] for the
     * answer; no answer means a class Device Reset and another try. Returns the last response (the caller
     * checks its code), or throws when the camera never answered. Transaction id 0, as the standard says.
     */
    @Synchronized
    fun openSession(sessionId: Int = 1): PtpResult {
        var sid = sessionId
        var tries = 0
        while (true) {
            if (closed) throw PtpException("Not connected")
            tries++
            var result: PtpResult? = null
            val outcome: UsbStart.Outcome = try {
                val r = openSessionTry(sid)
                result = r
                note("OpenSession($sid) try $tries: ${Rc.describe(r.code)}")
                UsbStart.Outcome.Response(r.code)
            } catch (e: StartNoAnswer) {
                note("OpenSession($sid) try $tries: ${e.message}")
                UsbStart.Outcome.NoAnswer
            }
            when (val next = UsbStart.next(outcome, tries, sid)) {
                UsbStart.Next.Done -> {
                    sessionOpen = true
                    lastTid = 0
                    return result ?: PtpResult(Rc.OK, IntArray(0), null)
                }
                is UsbStart.Next.Retry -> {
                    if (next.resetFirst) {
                        val ok = runCatching { pipe.deviceReset() }.getOrDefault(false)
                        note("Device Reset (0x66): ${if (ok) "sent" else "refused or failed"}")
                        inPos = 0
                        inEnd = 0
                    }
                    sid = next.sessionId
                }
                UsbStart.Next.GiveUp -> {
                    if (result != null) return result
                    throw PtpException("0x1002 OpenSession: no answer after $tries tries")
                }
            }
        }
    }

    private fun openSessionTry(sid: Int): PtpResult {
        startDeadlineNs = System.nanoTime() + START_TIMEOUT_MS * 1_000_000L
        try {
            phase = "0x1002 OpenSession: sending the command"
            send(PtpUsb.command(Op.OPEN_SESSION, 0, intArrayOf(sid)))
            phase = "0x1002 OpenSession: waiting for the response"
            return receive(0, { _, _, _ -> }, null)
        } catch (e: StartNoAnswer) {
            inPos = 0
            inEnd = 0
            throw e
        } catch (e: UsbDetachedException) {
            throw e
        } catch (e: LocalFailure) {
            throw StartNoAnswer("broken answer")
        } catch (e: PtpException) {
            if (closed) throw e
            // A container that doesn't parse: start over with an empty buffer.
            inPos = 0
            inEnd = 0
            throw StartNoAnswer("broken answer: ${e.message}")
        } finally {
            startDeadlineNs = 0L
        }
    }

    private fun eventLoop() {
        val size = pipe.interruptPacketSize
        val b = ByteArray(size)
        val assembler = UsbEventAssembler()
        while (!closed) {
            val n = pipe.interruptIn(b, size, 500)
            if (closed) return
            if (n > 0) {
                for (e in assembler.feed(b, n)) runCatching { onEvent?.invoke(e.code, e.params) }
            } else if (!pipe.isAttached) {
                fail(UsbDetachedException())
                return
            }
        }
    }

    // ---------- Transactions ----------

    @Synchronized
    override fun transactTo(
        op: Int,
        params: IntArray,
        dataOut: ByteArray?,
        sink: (ByteArray, Int, Int) -> Unit,
        progress: ((Long, Long) -> Unit)?,
    ): PtpResult = transaction(op) { tid ->
        phase = "${Rc.name(op)}: sending the command"
        send(PtpUsb.command(op, tid, params))
        if (dataOut != null) {
            phase = "${Rc.name(op)}: sending data"
            sendData(op, tid, dataOut.size.toLong(), ByteArrayInputStream(dataOut), null)
        }
        phase = "${Rc.name(op)}: waiting for data or the response"
        receive(tid, sink, progress)
    }

    @Synchronized
    override fun transactStreamOut(op: Int, params: IntArray, total: Long, source: InputStream, progress: ((Long, Long) -> Unit)?): PtpResult =
        transaction(op) { tid ->
            phase = "${Rc.name(op)}: sending the command"
            send(PtpUsb.command(op, tid, params))
            phase = "${Rc.name(op)}: sending data"
            sendData(op, tid, total, source, progress)
            phase = "${Rc.name(op)}: waiting for the response"
            receive(tid, { _, _, _ -> }, null)
        }

    private inline fun transaction(op: Int, block: (Int) -> PtpResult): PtpResult {
        if (closed) throw PtpException("Not connected")
        phase = "${Rc.name(op)}: starting"
        // GetDeviceInfo before a session and OpenSession itself use transaction id 0, as the standard says.
        val tid = if (!sessionOpen && (op == Op.OPEN_SESSION || op == Op.GET_DEVICE_INFO)) 0 else ++lastTid
        try {
            val r = block(tid)
            if (op == Op.OPEN_SESSION && (r.code == Rc.OK || r.code == Rc.SESSION_ALREADY_OPEN)) {
                sessionOpen = true
                lastTid = 0
            }
            if (op == Op.CLOSE_SESSION) {
                sessionOpen = false
                lastTid = 0
            }
            return r
        } catch (e: LocalFailure) {
            cancel(tid)
            throw e.cause ?: e
        } catch (e: Exception) {
            // The stream is out of step (or gone): this connection can't be trusted any more.
            if (!closed) fail(e)
            throw if (e is PtpException) e else PtpException("$phase: ${e.javaClass.simpleName} ${e.message.orEmpty()}".trim())
        }
    }

    // ---------- Out ----------

    private fun send(container: ByteArray) {
        writeFully(container, 0, container.size)
        if (PtpUsb.needsZeroLengthPacket(container.size.toLong(), pipe.maxPacketSize)) zeroLengthPacket()
    }

    /** Data phase out: header and data in whole-packet transfers, then a zero-length packet if needed. */
    private fun sendData(op: Int, tid: Int, size: Long, source: InputStream, progress: ((Long, Long) -> Unit)?) {
        val buf = outBuf
        PtpUsb.dataHeader(op, tid, size).copyInto(buf)
        var filled = PtpUsb.HEADER_SIZE
        var sent = 0L
        while (true) {
            val want = minOf((buf.size - filled).toLong(), size - sent).toInt()
            var n = 0
            try {
                while (n < want) {
                    val r = source.read(buf, filled + n, want - n)
                    if (r < 0) break
                    n += r
                }
            } catch (e: java.io.IOException) {
                throw LocalFailure(e)
            }
            if (n < want) throw LocalFailure(PtpException("The file ended early"))
            filled += n
            sent += n
            writeFully(buf, 0, filled)
            progress?.invoke(sent, size)
            if (sent >= size) break
            filled = 0
        }
        if (PtpUsb.needsZeroLengthPacket(PtpUsb.HEADER_SIZE + size, pipe.maxPacketSize)) zeroLengthPacket()
    }

    private fun writeFully(b: ByteArray, off: Int, len: Int) {
        var o = off
        var left = len
        while (left > 0) {
            if (closed) throw PtpException("Not connected")
            val n = pipe.bulkOut(b, o, left, OUT_TIMEOUT_MS)
            if (n <= 0) gone("bulk-out of $left bytes returned ${transferResult(n)}")
            o += n
            left -= n
        }
    }

    private fun zeroLengthPacket() {
        val n = pipe.bulkOut(outBuf, 0, 0, OUT_TIMEOUT_MS)
        if (n < 0) gone("zero-length bulk-out returned ${transferResult(n)}")
    }

    // ---------- In ----------

    private fun receive(tid: Int, sink: (ByteArray, Int, Int) -> Unit, progress: ((Long, Long) -> Unit)?): PtpResult {
        while (true) {
            val h = PtpUsb.parseHeader(readSmall(PtpUsb.HEADER_SIZE))
            when (h.type) {
                PtpUsb.TYPE_DATA -> readData(h, sink, progress)
                PtpUsb.TYPE_RESPONSE -> {
                    val p = readSmall(h.length.toInt() - PtpUsb.HEADER_SIZE)
                    // A late response to an earlier, cancelled transaction: skip it.
                    if (h.transactionId != tid) continue
                    return PtpResult(h.code, PtpUsb.params(p, 0, p.size), null)
                }
                else -> readSmall(h.length.toInt() - PtpUsb.HEADER_SIZE) // an event or command on bulk-in: not ours
            }
        }
    }

    private fun readData(h: PtpUsb.Header, sink: (ByteArray, Int, Int) -> Unit, progress: ((Long, Long) -> Unit)?) {
        val total = h.payloadLength
        var received = 0L
        if (total >= 0) {
            while (received < total) {
                if (inPos == inEnd) fill()
                val k = minOf((inEnd - inPos).toLong(), total - received).toInt()
                deliver(sink, k)
                received += k
                progress?.invoke(received, total)
            }
        } else {
            // Over 4 GiB: the data ends with the first transfer that isn't full.
            while (true) {
                val k = inEnd - inPos
                if (k > 0) {
                    deliver(sink, k)
                    received += k
                    progress?.invoke(received, -1)
                }
                if (lastShort) break
                if (!readTransfer()) break
            }
        }
    }

    private fun deliver(sink: (ByteArray, Int, Int) -> Unit, k: Int) {
        try {
            sink(inBuf, inPos, k)
        } catch (t: Throwable) {
            throw LocalFailure(t)
        }
        inPos += k
    }

    private fun readSmall(n: Int): ByteArray {
        val out = ByteArray(n)
        var o = 0
        while (o < n) {
            if (inPos == inEnd) fill()
            val k = minOf(n - o, inEnd - inPos)
            inBuf.copyInto(out, o, inPos, inPos + k)
            inPos += k
            o += k
        }
        return out
    }

    /** The last transfer ended with a short packet (not a full buffer). */
    private var lastShort = true

    /** Reads transfers until one has bytes (zero-length packets are skipped). */
    private fun fill() {
        while (!readTransfer()) {
            // zero-length packet: the end of an earlier container, keep reading
        }
    }

    /**
     * One bulk-in transfer into the buffer; false when it was a zero-length packet.
     *
     * A transfer that fails at once ([PtpUsb.TRANSFER_ERROR], not a timeout) gets libgphoto2's remedy first:
     * clear the halt on the bulk-in endpoint and read again. If it fails again the transfers get smaller
     * ([PtpUsb.SMALL_TRANSFER]); a third error in a row ends the connection with the details.
     */
    private fun readTransfer(): Boolean {
        val start = startDeadlineNs
        val deadline = if (start != 0L) start else System.nanoTime() + answerTimeoutMs * 1_000_000
        val perCall = if (start != 0L) minOf(transferTimeoutMs, START_TIMEOUT_MS) else transferTimeoutMs
        var timeouts = 0
        while (true) {
            if (closed) throw PtpException("Not connected")
            val n = pipe.bulkIn(inBuf, 0, inLen, perCall)
            if (n >= 0) {
                inErrors = 0
                inPos = 0
                inEnd = n
                lastShort = n < inLen
                return n > 0
            }
            if (!pipe.isAttached) gone("bulk-in returned ${transferResult(n)}")
            if (n == PtpUsb.TRANSFER_ERROR) {
                inErrors++
                if (inErrors == 1) {
                    val ok = runCatching { pipe.clearHaltIn() }.getOrDefault(false)
                    note("$phase: bulk-in USB error; clear halt ${if (ok) "sent" else "failed"}, reading again")
                    continue
                }
                val mps = pipe.maxPacketSize.coerceAtLeast(1)
                val small = (PtpUsb.SMALL_TRANSFER / mps).coerceAtLeast(1) * mps
                if (inErrors == 2 && inLen > small) {
                    note("$phase: bulk-in USB error again; reading $small bytes per transfer instead of $inLen")
                    inLen = small
                    continue
                }
                val msg = "$phase: bulk-in failed with a USB error $inErrors times in a row (transfer size $inLen)"
                note(msg)
                if (start != 0L) throw StartNoAnswer("bulk-in failed with a USB error")
                val e = PtpException(msg)
                fail(e)
                throw e
            }
            timeouts++
            if (System.nanoTime() > deadline) {
                if (start != 0L) throw StartNoAnswer("no answer within $START_TIMEOUT_MS ms")
                val msg = "$phase: no answer (bulk-in timed out $timeouts times, $perCall ms each)"
                note(msg)
                val e = PtpException(msg)
                fail(e)
                throw e
            }
        }
    }

    private fun transferResult(n: Int): String = when (n) {
        PtpUsb.TRANSFER_ERROR -> "a USB error"
        -1 -> "a timeout"
        else -> n.toString()
    }

    /**
     * Cancel (class request 0x64), then throw away what the camera still sends for that transaction until
     * Get Device Status says it's ready again. The session stays open.
     */
    private fun cancel(tid: Int) {
        if (closed) return
        runCatching { pipe.cancelRequest(tid) }
        val until = System.nanoTime() + 5_000_000_000L
        while (!closed && System.nanoTime() < until) {
            val status = runCatching { pipe.deviceStatus() }.getOrNull()
            val n = pipe.bulkIn(inBuf, 0, inLen, 200)
            if (n < 0 && (status == null || status.code == Rc.OK)) break
            if (!pipe.isAttached) break
        }
        inPos = 0
        inEnd = 0
    }

    // ---------- Closing ----------

    private fun gone(what: String): Nothing {
        if (closed) throw PtpException("Not connected")
        // During an OpenSession try a failed transfer is one more reason to retry, unless the cable is out.
        if (pipe.isAttached && startDeadlineNs != 0L) throw StartNoAnswer(what)
        note("$phase: $what")
        val e = if (!pipe.isAttached) UsbDetachedException() else PtpException("The connection to the camera was lost ($phase: $what)")
        fail(e)
        throw e
    }

    /** The cable was pulled: end the connection now (in-flight calls fail with [UsbDetachedException]). */
    fun detached() = fail(UsbDetachedException())

    private fun fail(t: Throwable) {
        synchronized(closeLock) {
            if (closed) return
            closed = true
        }
        runCatching { pipe.close() }
        onClosed?.invoke(t)
    }

    override fun close() {
        synchronized(closeLock) {
            if (closed) return
            closed = true
        }
        runCatching { pipe.close() }
        onClosed?.invoke(null)
    }

    companion object {
        /** 256 KiB per transfer: a whole number of packets at every USB speed. */
        const val CHUNK = 256 * 1024
        private const val OUT_TIMEOUT_MS = 30_000

        /** libgphoto2's USB_CANON_START_TIMEOUT: Canon cameras "occasionally need 2 retries" of OpenSession. */
        const val START_TIMEOUT_MS = 1_500

        /** libgphoto2's USB_CANON_PENDING_TIMEOUT: data left by an earlier session arrives at once. */
        const val PENDING_TIMEOUT_MS = 10

        /** Upper bound for reading left-over data (a whole interrupted download could be waiting). */
        private const val DRAIN_LIMIT_MS = 10_000L

        private const val LOG_LINES = 60
    }
}
