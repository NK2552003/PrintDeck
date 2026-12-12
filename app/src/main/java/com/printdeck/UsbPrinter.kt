package com.printdeck
import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.Build

/** Claims ONLY the USB Printer-class interface (0x07). The scanner interface is left alone. */
class UsbPrinter(private val ctx: Context) {
    private val mgr = ctx.getSystemService(Context.USB_SERVICE) as UsbManager
    private var conn: UsbDeviceConnection? = null
    private var iface: UsbInterface? = null
    private var out: UsbEndpoint? = null
    companion object { const val ACTION = "com.printdeck.USB_PERMISSION"; const val HP = 0x03F0 }

    fun findPrinters(): List<UsbDevice> = mgr.deviceList.values.filter { d ->
        (0 until d.interfaceCount).any { d.getInterface(it).interfaceClass == UsbConstants.USB_CLASS_PRINTER }
    }

    /** Diagnostic: every USB device Android can see, with interface classes. */
    fun describeAll(): String {
        val l = mgr.deviceList.values
        if (l.isEmpty()) return "Android sees NO USB devices at all (check OTG toggle, adapter, cable, printer power)."
        return l.joinToString("\n") { d ->
            "VID=%04X PID=%04X %s\n  interfaces: %s".format(d.vendorId, d.productId, d.productName ?: "?",
                (0 until d.interfaceCount).joinToString { val i = d.getInterface(it); "#${i.id}:class=${i.interfaceClass}/sub=${i.interfaceSubclass}" })
        }
    }

    fun requestPermission(d: UsbDevice, onResult: (Boolean) -> Unit) {
        if (mgr.hasPermission(d)) { onResult(true); return }
        val rx = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { ctx.unregisterReceiver(this); onResult(i.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) }
        }
        val f = if (Build.VERSION.SDK_INT >= 33) Context.RECEIVER_NOT_EXPORTED else 0
        if (Build.VERSION.SDK_INT >= 33) ctx.registerReceiver(rx, IntentFilter(ACTION), f) else ctx.registerReceiver(rx, IntentFilter(ACTION))
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ACTION).setPackage(ctx.packageName), PendingIntent.FLAG_MUTABLE)
        mgr.requestPermission(d, pi)
    }

    fun open(d: UsbDevice): Boolean {
        val i = (0 until d.interfaceCount).map { d.getInterface(it) }.firstOrNull { it.interfaceClass == UsbConstants.USB_CLASS_PRINTER } ?: return false
        val ep = (0 until i.endpointCount).map { i.getEndpoint(it) }.firstOrNull { it.direction == UsbConstants.USB_DIR_OUT && it.type == UsbConstants.USB_ENDPOINT_XFER_BULK } ?: return false
        val c = mgr.openDevice(d) ?: return false
        if (!c.claimInterface(i, true)) { c.close(); return false }
        conn = c; iface = i; out = ep; return true
    }

    /** IEEE 1284 Device ID (GET_DEVICE_ID). Log this on first connect to verify MFG/MDL/CMD. */
    fun deviceId(): String? {
        val c = conn ?: return null; val i = iface ?: return null
        val buf = ByteArray(1024)
        val n = c.controlTransfer(0xA1, 0, 0, (i.id shl 8) or i.alternateSetting, buf, buf.size, 2000)
        if (n < 2) return null
        val len = ((buf[0].toInt() and 0xFF) shl 8) or (buf[1].toInt() and 0xFF)
        return String(buf, 2, minOf(len - 2, n - 2).coerceAtLeast(0), Charsets.ISO_8859_1)
    }

    /** Port status byte (GET_PORT_STATUS): bit5 paper empty, bit4 selected, bit3 not-error. */
    fun portStatus(): Int? {
        val c = conn ?: return null; val i = iface ?: return null
        val b = ByteArray(1)
        return if (c.controlTransfer(0xA1, 1, 0, i.id, b, 1, 2000) == 1) b[0].toInt() and 0xFF else null
    }

    fun send(data: ByteArray, onProgress: (Int) -> Unit = {}): Boolean {
        val c = conn ?: return false; val ep = out ?: return false
        var off = 0; val chunk = 16384
        while (off < data.size) {
            val n = minOf(chunk, data.size - off)
            val r = c.bulkTransfer(ep, data, off, n, 15000)
            if (r < 0) return false
            off += r; onProgress(off * 100 / data.size)
        }
        return true
    }
    fun close() { iface?.let { conn?.releaseInterface(it) }; conn?.close(); conn = null }
}
