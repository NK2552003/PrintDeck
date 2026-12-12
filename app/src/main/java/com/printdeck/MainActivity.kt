package com.printdeck
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*
import kotlin.concurrent.thread

/** Phase 1: find the printer, show its Device ID, print a test page. Minimal UI on purpose. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        val log = TextView(this).apply { textSize = 13f; setPadding(32, 32, 32, 32) }
        val btn = Button(this).apply { text = "Connect + print test page (A4)" }
        setContentView(ScrollView(this).apply { addView(LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL; addView(btn); addView(log) }) })
        fun say(t: String) = runOnUiThread { log.append(t + "\n") }
        val usb = UsbPrinter(this)
        btn.setOnClickListener {
            val d = usb.findPrinters().firstOrNull() ?: return@setOnClickListener say("No USB printer found.\nUSB devices seen by Android:\n" + usb.describeAll())
            say("Found ${d.productName} VID=%04X PID=%04X".format(d.vendorId, d.productId))
            usb.requestPermission(d) { ok ->
                if (!ok) return@requestPermission say("USB permission denied.")
                thread {
                    if (!usb.open(d)) return@thread say("Could not claim printer interface.")
                    say("Device ID: ${usb.deviceId()}")
                    say("Port status: ${usb.portStatus()?.let { "0x%02X".format(it) }}")
                    val (w, h) = PageRaster.a4()
                    val dt = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).format(Date())
                    val job = XqxNative.encodeJob(arrayOf(PageRaster.testPage()), w, h, 9, 600, false, 3, dt)
                        ?: return@thread say("Encode failed.")
                    say("Job ${job.size} bytes, sending...")
                    say(if (usb.send(job) { p -> if (p % 25 == 0) say("  $p%") }) "Sent. Printer should start." else "USB write failed.")
                    usb.close()
                }
            }
        }
    }
}
