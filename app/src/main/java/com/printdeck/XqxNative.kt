package com.printdeck
object XqxNative {
    init { System.loadLibrary("xqx") }
    /** pages: 1bpp MSB-first, 1=black, row stride = ((ceil(w/8)+15) and 15.inv()) bytes. paper: 1=Letter, 9=A4, 5=Legal. */
    external fun encodeJob(pages: Array<ByteArray>, w: Int, h: Int, paper: Int, dpi: Int,
                           econo: Boolean, density: Int, datetime: String): ByteArray?
}
