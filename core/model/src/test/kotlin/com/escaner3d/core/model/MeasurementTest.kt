package com.escaner3d.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MeasurementTest {
    private val es = Locale.forLanguageTag("es-CO")

    @Test fun conversionDeUnidades() {
        assertEquals(2.54, LengthUnit.CENTIMETER.fromMillimeters(25.4), 1e-9)
        assertEquals(1.0, LengthUnit.INCH.fromMillimeters(25.4), 1e-9)
        assertEquals(1500.0, LengthUnit.METER.toMillimeters(1.5), 1e-9)
        assertEquals("128,4 mm", LengthUnit.MILLIMETER.format(128.4, es))
    }

    @Test fun escalaDesdePares() {
        val s = ScaleEstimate.fromPairs(ScaleMethod.CALIBRATION_BOARD, listOf(30.0 to 1.0, 30.0 to 1.0, 30.0 to 1.0))
        assertEquals(30.0, s.mmPerModelUnit, 1e-9)
        assertEquals(0.0, s.relativeSigma, 1e-12)
        assertEquals(3, s.samples)
    }

    @Test fun sinEscalaEsSoloVisual() {
        val m = Measurement.distance("A-B", 3.2, null, 0.3)
        assertEquals(MeasurementStatus.VISUAL, m.status)
        assertTrue(m.uncertaintyMm95.isNaN())
    }

    @Test fun medidaValidadaConIncertidumbre() {
        val s = ScaleEstimate(ScaleMethod.CALIBRATION_BOARD, mmPerModelUnit = 10.0, relativeSigma = 0.003, samples = 46)
        val m = Measurement.distance("Ancho", 12.84, s, 0.3)
        assertEquals(128.4, m.valueMm, 1e-9)
        // σ = √((128,4·0,003)² + 2·0,3²) ≈ 0,5730 → U95 ≈ 1,146 mm
        assertEquals(1.146, m.uncertaintyMm95, 0.001)
        assertEquals(MeasurementStatus.VALIDATED, m.status)
    }

    @Test fun medidaDeclaradaNoSeValida() {
        val s = ScaleEstimate(ScaleMethod.USER_DECLARED, 10.0, 0.0, 1)
        assertEquals(MeasurementStatus.DECLARED, Measurement.distance("x", 5.0, s, 0.2).status)
    }

    @Test fun medidaPequenaConPocaConfianza() {
        val s = ScaleEstimate(ScaleMethod.CALIBRATION_BOARD, 10.0, 0.003, 46)
        assertEquals(MeasurementStatus.LOW_CONFIDENCE, Measurement.distance("Ø", 0.81, s, 0.6).status)
    }

    @Test fun distanciaArCore() {
        val m = Measurement.arDistance("A-B", doubleArrayOf(0.0, 0.0, -0.5), doubleArrayOf(0.3, 0.4, -0.5), 0.5, 0.5)
        assertEquals(500.0, m.valueMm, 1e-6)
        // σp = 5 + 10·0,5 = 10 mm por punto → U95 = 2·√(10² + 10²) ≈ 28,28 mm
        assertEquals(28.284, m.uncertaintyMm95, 0.01)
        assertEquals(MeasurementStatus.ESTIMATED, m.status)
    }
}
