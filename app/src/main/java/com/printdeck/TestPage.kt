package com.printdeck
import android.graphics.*
/** Renders an A4/Letter page at 600 dpi straight to 1bpp (threshold) in the layout the encoder expects. */
object PageRaster {
    const val DPI = 600
    fun a4() = 4960 to 7016
    fun letter() = 5100 to 6600
    fun stride(w: Int) = (((w + 7) / 8) + 15) and 15.inv()

    fun toMono(bmp: Bitmap): ByteArray {
        val w = bmp.width; val h = bmp.height; val s = stride(w)
        val out = ByteArray(s * h); val row = IntArray(w)
        for (y in 0 until h) {
            bmp.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                val c = row[x]
                val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                if (Color.alpha(c) > 127 && lum < 128) out[y * s + (x shr 3)] = (out[y * s + (x shr 3)].toInt() or (0x80 shr (x and 7))).toByte()
            }
        }
        return out
    }
    fun testPage(size: Pair<Int, Int> = a4()): ByteArray {
        val bmp = Bitmap.createBitmap(size.first, size.second, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.drawColor(Color.WHITE)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 160f; style = Paint.Style.FILL }
        c.drawText("PrintDeck test page", 300f, 500f, p)
        p.textSize = 90f; c.drawText("HP LaserJet M1005 MFP  |  600 dpi", 300f, 700f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 8f
        c.drawRect(150f, 150f, size.first - 150f, size.second - 150f, p)
        for (i in 0..10) c.drawLine(300f, 1000f + i * 60f, 300f + i * 400f, 1000f + i * 60f, p)
        return toMono(bmp).also { bmp.recycle() }
    }
}
