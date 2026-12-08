package com.escaner3d.core.model.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CaptureTest {
    private val w = 64
    private val h = 48

    private fun noise(seed: Int) = Random(seed).let { r -> ByteArray(w * h) { (60 + r.nextInt(140)).toByte() } }
    private fun flat(v: Int) = ByteArray(w * h) { v.toByte() }
    private fun blur(src: ByteArray): ByteArray {
        val out = src.copyOf()
        repeat(4) {
            val s = out.copyOf()
            for (y in 1 until h - 1) for (x in 1 until w - 1) {
                var t = 0
                for (dy in -1..1) for (dx in -1..1) t += s[(y + dy) * w + x + dx].toInt() and 0xFF
                out[y * w + x] = (t / 9).toByte()
            }
        }
        return out
    }

    @Test fun nitidaMayorQueBorrosa() {
        val sharp = noise(1)
        assertTrue(ImageQuality.laplacianVariance(sharp, w, h) > 10 * ImageQuality.laplacianVariance(blur(sharp), w, h))
    }

    @Test fun rechazaOscuraYBorrosa() {
        val r = QualityGate().evaluate(flat(20), w, h)
        assertTrue(QualityIssue.TOO_DARK in r.issues)
        assertTrue(QualityIssue.BLURRY in r.issues)
        assertFalse(r.accepted)
    }

    @Test fun detectaDuplicado() {
        val gate = QualityGate()
        val a = noise(2)
        val first = gate.evaluate(a, w, h)
        assertTrue(first.accepted)
        gate.accept(first)
        assertTrue(QualityIssue.DUPLICATE in gate.evaluate(a.copyOf(), w, h).issues)
        assertFalse(QualityIssue.DUPLICATE in gate.evaluate(noise(3), w, h).issues)
    }

    @Test fun coberturaCompleta() {
        val c = CoverageTracker(sectors = 12)
        assertEquals(0, c.percent())
        for (s in 0 until 12) { c.add(s * 30f + 5f, -10f); c.add(s * 30f + 5f, -35f) }
        assertEquals(80, c.percent())
        assertEquals("Sube el teléfono y toma algunas fotos desde arriba.", c.nextHint())
        for (s in 0 until 12) c.add(s * 30f + 5f, -70f)
        assertEquals(100, c.percent())
        assertNull(c.nextHint())
    }

    @Test fun sectoresConAzimutNegativo() {
        val c = CoverageTracker(sectors = 12)
        assertEquals(11, c.sectorFor(-10f))
        assertEquals(0, c.sectorFor(360f))
    }
}
