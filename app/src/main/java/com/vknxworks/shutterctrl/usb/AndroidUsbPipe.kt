package com.vknxworks.shutterctrl.usb

import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import com.vknxworks.shutterctrl.ptp.PtpUsb
import com.vknxworks.shutterctrl.ptp.UsbOpenException
import com.vknxworks.shutterctrl.ptp.UsbPipe

/**
 * The camera's PTP interface through Android's USB host API: bulk-in, bulk-out and interrupt-in endpoints,
 * and the class requests on endpoint 0.
 *
 * Closing waits for transfers that are still running on other threads before the connection is released,
 * so a transfer never runs on a closed connection.
 */
class AndroidUsbPipe private constructor(
    private val manager: UsbManager,
    private val device: UsbDevice,
    private val conn: UsbDeviceConnection,
    private val iface: UsbInterface,
    private val epIn: UsbEndpoint,
    private val epOut: UsbEndpoint,
    private val epEvent: UsbEndpoint?,
) : UsbPipe {

    override val maxPacketSize: Int = minOf(epIn.maxPacketSize, epOut.maxPacketSize).coerceAtLeast(8)
    override val interruptPacketSize: Int = epEvent?.maxPacketSize ?: 0

    private val lock = Any()
    private var users = 0
    private var closing = false
    private var released = false
    @Volatile private var gone = false

    override val isAttached: Boolean get() = !gone && !closing

    /** Runs one transfer unless the pipe is closing; the last transfer out releases the connection. */
    private inline fun use(block: () -> Int): Int {
        synchronized(lock) {
            if (closing) return -1
            users++
        }
        try {
            val n = block()
            // -1 is a timeout or an error; tell them apart by whether the camera is still attached.
            if (n < 0 && !manager.deviceList.containsKey(device.deviceName)) gone = true
            return n
        } finally {
            synchronized(lock) {
                users--
                if (closing && users == 0) release()
            }
        }
    }

    override fun bulkOut(b: ByteArray, off: Int, len: Int, timeoutMs: Int): Int = use { timed(timeoutMs) { conn.bulkTransfer(epOut, b, off, len, timeoutMs) } }

    override fun bulkIn(b: ByteArray, off: Int, len: Int, timeoutMs: Int): Int = use { timed(timeoutMs) { conn.bulkTransfer(epIn, b, off, len, timeoutMs) } }

    /**
     * Android's bulkTransfer returns -1 for a timeout and for every other error alike. A -1 that came back in
     * less than half the timeout wasn't a timeout: report it as [PtpUsb.TRANSFER_ERROR] (a stall, or the
     * kernel refusing the transfer), so the client can clear the halt or use smaller transfers.
     */
    private inline fun timed(timeoutMs: Int, block: () -> Int): Int {
        val t0 = System.nanoTime()
        val n = block()
        if (n >= 0 || timeoutMs < 100) return n
        val ms = (System.nanoTime() - t0) / 1_000_000
        return if (ms < timeoutMs / 2) PtpUsb.TRANSFER_ERROR else n
    }

    override fun clearHaltIn(): Boolean =
        use {
            conn.controlTransfer(
                REQUEST_TYPE_STANDARD_ENDPOINT_OUT, REQUEST_CLEAR_FEATURE, FEATURE_ENDPOINT_HALT,
                epIn.address, null, 0, CONTROL_TIMEOUT_MS,
            )
        } >= 0

    override fun describe(): String = describeDevice(device) +
        "; claimed interface ${iface.id} (alt ${iface.alternateSetting}); bulk-in 0x%02X %d bytes, bulk-out 0x%02X %d bytes, interrupt %s".format(
            epIn.address, epIn.maxPacketSize, epOut.address, epOut.maxPacketSize,
            epEvent?.let { "0x%02X %d bytes".format(it.address, it.maxPacketSize) } ?: "none",
        )

    override fun interruptIn(b: ByteArray, len: Int, timeoutMs: Int): Int {
        val ep = epEvent ?: return -1
        return use { conn.bulkTransfer(ep, b, 0, len, timeoutMs) }
    }

    override fun cancelRequest(transactionId: Int): Boolean {
        val data = PtpUsb.cancelRequestData(transactionId)
        return use { conn.controlTransfer(PtpUsb.REQUEST_TYPE_OUT, PtpUsb.REQ_CANCEL, 0, iface.id, data, data.size, CONTROL_TIMEOUT_MS) } >= 0
    }

    override fun deviceStatus(): PtpUsb.DeviceStatus? {
        val b = ByteArray(64)
        val n = use { conn.controlTransfer(PtpUsb.REQUEST_TYPE_IN, PtpUsb.REQ_GET_DEVICE_STATUS, 0, iface.id, b, b.size, CONTROL_TIMEOUT_MS) }
        return PtpUsb.parseDeviceStatus(b, n)
    }

    override fun deviceReset(): Boolean =
        use { conn.controlTransfer(PtpUsb.REQUEST_TYPE_OUT, PtpUsb.REQ_DEVICE_RESET, 0, iface.id, null, 0, CONTROL_TIMEOUT_MS) } >= 0

    override fun close() {
        synchronized(lock) {
            if (closing) return
            closing = true
            if (users == 0) release()
        }
    }

    private fun release() {
        if (released) return
        released = true
        runCatching { conn.releaseInterface(iface) }
        runCatching { conn.close() }
    }

    companion object {
        private const val CONTROL_TIMEOUT_MS = 2_000

        // USB 2.0 spec 9.4.1/9.4.5: CLEAR_FEATURE(ENDPOINT_HALT) to an endpoint, what libusb_clear_halt sends.
        private const val REQUEST_TYPE_STANDARD_ENDPOINT_OUT = 0x02
        private const val REQUEST_CLEAR_FEATURE = 0x01
        private const val FEATURE_ENDPOINT_HALT = 0x00

        /** The USB ids and interfaces of [device], for error reports. */
        fun describeDevice(device: UsbDevice): String {
            val ifaces = (0 until device.interfaceCount).joinToString(", ") {
                val i = device.getInterface(it)
                "#${i.id}/${i.alternateSetting} class ${i.interfaceClass}/${i.interfaceSubclass}/${i.interfaceProtocol}"
            }
            val name = runCatching { device.productName }.getOrNull()?.trim().orEmpty()
            val version = runCatching { device.version }.getOrNull().orEmpty()
            return "USB %04X:%04X \"%s\" (USB device version %s), %d configuration(s), interfaces: %s".format(
                device.vendorId, device.productId, name, version, device.configurationCount, ifaces,
            )
        }

        /** The camera's PTP interface: Still Image class 6, subclass 1, protocol 1 (or any class 6 interface). */
        fun ptpInterface(device: UsbDevice): UsbInterface? {
            val all = (0 until device.interfaceCount).map { device.getInterface(it) }
            return all.firstOrNull {
                it.interfaceClass == PtpUsb.CLASS_STILL_IMAGE && it.interfaceSubclass == PtpUsb.SUBCLASS_STILL_IMAGE &&
                    it.interfaceProtocol == PtpUsb.PROTOCOL_PTP
            } ?: all.firstOrNull { it.interfaceClass == PtpUsb.CLASS_STILL_IMAGE }
        }

        /** Opens the camera's PTP interface. Needs the user's USB permission for [device]. */
        fun open(manager: UsbManager, device: UsbDevice): AndroidUsbPipe {
            if (!manager.hasPermission(device)) throw UsbOpenException("UsbManager.hasPermission is false for this device")
            val iface = ptpInterface(device) ?: throw UsbOpenException("No still-image (class 6) interface")
            var epIn: UsbEndpoint? = null
            var epOut: UsbEndpoint? = null
            var epEvent: UsbEndpoint? = null
            for (i in 0 until iface.endpointCount) {
                val ep = iface.getEndpoint(i)
                when {
                    ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK && ep.direction == UsbConstants.USB_DIR_IN -> if (epIn == null) epIn = ep
                    ep.type == UsbConstants.USB_ENDPOINT_XFER_BULK && ep.direction == UsbConstants.USB_DIR_OUT -> if (epOut == null) epOut = ep
                    ep.type == UsbConstants.USB_ENDPOINT_XFER_INT && ep.direction == UsbConstants.USB_DIR_IN -> if (epEvent == null) epEvent = ep
                }
            }
            if (epIn == null || epOut == null) throw UsbOpenException("Interface ${iface.id} has no bulk-in and bulk-out endpoints")
            val conn = try {
                manager.openDevice(device)
            } catch (e: Exception) {
                throw UsbOpenException("UsbManager.openDevice threw ${e.javaClass.simpleName}: ${e.message.orEmpty()}")
            } ?: throw UsbOpenException("UsbManager.openDevice returned null (the device is gone or can't be opened)")
            // force = true: take the interface from the system's own MTP/PTP handler (e.g. the Files app).
            if (!conn.claimInterface(iface, true)) {
                conn.close()
                throw UsbOpenException("claimInterface(interface ${iface.id}, force) returned false (another app or the system holds it)")
            }
            return AndroidUsbPipe(manager, device, conn, iface, epIn, epOut, epEvent)
        }
    }
}
