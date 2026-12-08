package com.escaner3d.feature.capture

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.camera.core.ImageProxy
import java.io.File

/** Imagen de luminancia reducida para medir calidad sin costo alto. */
class LumaFrame(val data: ByteArray, val width: Int, val height: Int)

internal const val ANALYSIS_WIDTH = 320

/** Submuestrea el plano Y de un cuadro YUV de CameraX a ~320 px de ancho. */
fun ImageProxy.toLumaFrame(): LumaFrame {
    val plane = planes[0]
    val buf = plane.buffer
    val step = maxOf(1, width / ANALYSIS_WIDTH)
    val w = width / step
    val h = height / step
    val out = ByteArray(w * h)
    val rowStride = plane.rowStride
    val pixStride = plane.pixelStride
    for (y in 0 until h) {
        val base = y * step * rowStride
        for (x in 0 until w) out[y * w + x] = buf.get(base + x * step * pixStride)
    }
    return LumaFrame(out, w, h)
}

/** Decodifica una foto guardada a ~320 px y la convierte a luminancia. */
fun lumaFromFile(file: File): LumaFrame? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= ANALYSIS_WIDTH) sample *= 2
    val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
    return bitmapToLuma(bmp).also { bmp.recycle() }
}

private fun bitmapToLuma(bmp: Bitmap): LumaFrame {
    val w = bmp.width
    val h = bmp.height
    val px = IntArray(w * h)
    bmp.getPixels(px, 0, w, 0, 0, w, h)
    val out = ByteArray(w * h)
    for (i in px.indices) {
        val c = px[i]
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        out[i] = ((77 * r + 150 * g + 29 * b) shr 8).toByte()
    }
    return LumaFrame(out, w, h)
}
