package org.rise.app.ui.util

import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/** Generates a QR bitmap offline (zxing). Encodes only a public, non-identifying URL/code. */
object Qr {
    fun bitmap(content: String, size: Int = 512, dark: Int = 0xFF0E4F4A.toInt(), light: Int = 0xFFFFFFFF.toInt()): Bitmap {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bmp.setPixel(x, y, if (matrix[x, y]) dark else light)
            }
        }
        return bmp
    }
}
