package com.escaner3d.core.model.capture

/**
 * Métricas de calidad sobre el canal de luminancia (Y) de una imagen reducida.
 * Trabaja con un arreglo de bytes de ancho × alto, valores 0..255.
 */
object ImageQuality {

    /** Varianza del laplaciano 3×3: valores bajos indican imagen borrosa. */
    fun laplacianVariance(luma: ByteArray, width: Int, height: Int, rowStride: Int = width): Double {
        require(width >= 3 && height >= 3)
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        for (y in 1 until height - 1) {
            val row = y * rowStride
            for (x in 1 until width - 1) {
                val c = luma[row + x].toInt() and 0xFF
                val l = (luma[row + x - 1].toInt() and 0xFF) + (luma[row + x + 1].toInt() and 0xFF) +
                    (luma[row - rowStride + x].toInt() and 0xFF) + (luma[row + rowStride + x].toInt() and 0xFF) - 4 * c
                sum += l
                sumSq += l.toDouble() * l
                n++
            }
        }
        val mean = sum / n
        return sumSq / n - mean * mean
    }

    /** Brillo medio 0..255. */
    fun meanLuma(luma: ByteArray, width: Int, height: Int, rowStride: Int = width): Double {
        var sum = 0L
        for (y in 0 until height) {
            val row = y * rowStride
            for (x in 0 until width) sum += luma[row + x].toInt() and 0xFF
        }
        return sum.toDouble() / (width * height)
    }

    /**
     * Hash de diferencias (dHash) de 64 bits: reduce a 9×8 por promedio de bloques y compara
     * cada píxel con el de su derecha. Dos fotos casi iguales tienen una distancia de Hamming baja.
     */
    fun dHash(luma: ByteArray, width: Int, height: Int, rowStride: Int = width): Long {
        val gw = 9
        val gh = 8
        val grid = IntArray(gw * gh)
        for (gy in 0 until gh) for (gx in 0 until gw) {
            val x0 = gx * width / gw
            val x1 = maxOf(x0 + 1, (gx + 1) * width / gw)
            val y0 = gy * height / gh
            val y1 = maxOf(y0 + 1, (gy + 1) * height / gh)
            var s = 0L
            for (y in y0 until y1) for (x in x0 until x1) s += luma[y * rowStride + x].toInt() and 0xFF
            grid[gy * gw + gx] = (s / ((x1 - x0) * (y1 - y0))).toInt()
        }
        var hash = 0L
        var bit = 0
        for (gy in 0 until gh) for (gx in 0 until gw - 1) {
            if (grid[gy * gw + gx] > grid[gy * gw + gx + 1]) hash = hash or (1L shl bit)
            bit++
        }
        return hash
    }

    fun hamming(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)
}

enum class QualityIssue(val message: String) {
    BLURRY("Foto borrosa: sostén el teléfono firme o acércate."),
    TOO_DARK("Poca luz: busca más iluminación o enciende una lámpara."),
    TOO_BRIGHT("Demasiada luz: evita reflejos y luz directa."),
    DUPLICATE("Muy parecida a una foto anterior: muévete un poco más."),
}

/** Umbrales iniciales; se ajustarán con las pruebas reales en varios teléfonos. */
data class QualityThresholds(
    val minSharpness: Double = 60.0,
    val minLuma: Double = 50.0,
    val maxLuma: Double = 215.0,
    val maxDuplicateHamming: Int = 4,
)

data class QualityReport(val sharpness: Double, val luma: Double, val hash: Long, val issues: List<QualityIssue>) {
    val accepted: Boolean get() = issues.isEmpty()
}

class QualityGate(private val t: QualityThresholds = QualityThresholds()) {
    private val acceptedHashes = mutableListOf<Long>()

    fun evaluate(luma: ByteArray, width: Int, height: Int, rowStride: Int = width, checkDuplicate: Boolean = true): QualityReport {
        val sharp = ImageQuality.laplacianVariance(luma, width, height, rowStride)
        val mean = ImageQuality.meanLuma(luma, width, height, rowStride)
        val hash = ImageQuality.dHash(luma, width, height, rowStride)
        val issues = buildList {
            if (sharp < t.minSharpness) add(QualityIssue.BLURRY)
            if (mean < t.minLuma) add(QualityIssue.TOO_DARK)
            if (mean > t.maxLuma) add(QualityIssue.TOO_BRIGHT)
            if (checkDuplicate && acceptedHashes.any { ImageQuality.hamming(it, hash) <= t.maxDuplicateHamming }) add(QualityIssue.DUPLICATE)
        }
        return QualityReport(sharp, mean, hash, issues)
    }

    fun accept(report: QualityReport) { acceptedHashes += report.hash }

    fun reset() = acceptedHashes.clear()
}
