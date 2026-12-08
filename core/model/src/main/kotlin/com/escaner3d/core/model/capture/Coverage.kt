package com.escaner3d.core.model.capture

import kotlin.math.floor

/** Altura de la toma según la inclinación del teléfono. */
enum class HeightBand(val label: String) { LOW("Baja"), MID("Media"), HIGH("Alta") }

/**
 * Cobertura alrededor del objeto a partir de la orientación del teléfono.
 *
 * Al rodear el objeto, el rumbo (azimut) de la cámara recorre 360°. Se divide en [sectors] sectores
 * y en tres bandas de altura según la inclinación (pitch). Es una estimación sin ARCore: no sabe
 * dónde está el objeto, solo hacia dónde apuntó la cámara, por eso se presenta como guía.
 */
class CoverageTracker(val sectors: Int = 12, private val minPerCell: Int = 1) {
    private val counts = Array(HeightBand.entries.size) { IntArray(sectors) }

    /** pitchDeg: 0 = cámara horizontal, negativo = apuntando hacia abajo. */
    fun bandFor(pitchDeg: Float): HeightBand = when {
        pitchDeg > -20f -> HeightBand.LOW
        pitchDeg > -50f -> HeightBand.MID
        else -> HeightBand.HIGH
    }

    fun sectorFor(azimuthDeg: Float): Int {
        val a = ((azimuthDeg % 360f) + 360f) % 360f
        return floor(a / (360f / sectors)).toInt().coerceIn(0, sectors - 1)
    }

    fun add(azimuthDeg: Float, pitchDeg: Float) {
        counts[bandFor(pitchDeg).ordinal][sectorFor(azimuthDeg)]++
    }

    fun photosIn(band: HeightBand): Int = counts[band.ordinal].sum()

    fun covered(band: HeightBand, sector: Int): Boolean = counts[band.ordinal][sector] >= minPerCell

    /** Fracción cubierta considerando las bandas baja y media completas y la alta a la mitad de peso. */
    fun percent(): Int {
        val low = counts[HeightBand.LOW.ordinal].count { it >= minPerCell }
        val mid = counts[HeightBand.MID.ordinal].count { it >= minPerCell }
        val high = counts[HeightBand.HIGH.ordinal].count { it >= minPerCell }
        val score = low + mid + 0.5 * high
        val max = sectors * 2.5
        return (100 * score / max).toInt().coerceIn(0, 100)
    }

    /** Siguiente recomendación en lenguaje simple, o null si la cobertura es suficiente. */
    fun nextHint(): String? {
        for (band in listOf(HeightBand.LOW, HeightBand.MID)) {
            val missing = (0 until sectors).count { !covered(band, it) }
            if (missing > 0) {
                val h = if (band == HeightBand.LOW) "a la altura del objeto" else "un poco más arriba (45°)"
                return "Faltan $missing de $sectors posiciones $h. Sigue rodeando el objeto."
            }
        }
        val highMissing = (0 until sectors).count { !covered(HeightBand.HIGH, it) }
        if (highMissing > sectors / 2) return "Sube el teléfono y toma algunas fotos desde arriba."
        return null
    }

    fun reset() = counts.forEach { it.fill(0) }
}
