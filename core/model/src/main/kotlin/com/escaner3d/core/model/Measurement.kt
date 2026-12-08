package com.escaner3d.core.model

import kotlin.math.sqrt

/** Cómo se obtuvo la escala real del modelo. */
enum class ScaleMethod(val label: String, val verifiable: Boolean) {
    NONE("Sin escala", false),
    CALIBRATION_BOARD("Tablero de calibración", true),
    RULER_TWO_POINTS("Regla, dos puntos", true),
    USER_DECLARED("Medida declarada por el usuario", false),
    ARCORE("Sensores del teléfono (ARCore)", false),
}

/**
 * Estado de una medida. Una medida solo es [VALIDATED] si la escala viene de una referencia física
 * verificable y su incertidumbre relativa está bajo el umbral.
 */
enum class MeasurementStatus(val label: String) {
    VISUAL("Solo visual"),
    DECLARED("Escala declarada"),
    ESTIMATED("Estimada con AR"),
    VALIDATED("Medida validada"),
    LOW_CONFIDENCE("Baja confianza"),
}

/** Escala estimada: milímetros por unidad del modelo y su desviación estándar relativa. */
data class ScaleEstimate(
    val method: ScaleMethod,
    val mmPerModelUnit: Double,
    val relativeSigma: Double,
    val samples: Int,
) {
    init {
        require(mmPerModelUnit > 0) { "La escala debe ser positiva" }
        require(relativeSigma >= 0) { "La desviación no puede ser negativa" }
    }

    companion object {
        /**
         * Estima la escala a partir de pares (distancia real en mm, distancia en el modelo).
         * Cada par aporta un cociente; la escala es la media y la incertidumbre su desviación relativa.
         */
        fun fromPairs(method: ScaleMethod, pairs: List<Pair<Double, Double>>): ScaleEstimate {
            require(pairs.isNotEmpty()) { "Se necesita al menos un par de referencia" }
            val ratios = pairs.map { (realMm, model) ->
                require(realMm > 0 && model > 0) { "Distancias inválidas" }
                realMm / model
            }
            val mean = ratios.average()
            val sigma = if (ratios.size < 2) 0.0 else {
                sqrt(ratios.sumOf { (it - mean) * (it - mean) } / (ratios.size - 1))
            }
            return ScaleEstimate(method, mean, sigma / mean, ratios.size)
        }
    }
}

/**
 * Una distancia medida con su incertidumbre expandida al 95 % (k = 2).
 *
 * σd = √((d·σs/s)² + 2·σp²), donde σs/s es la desviación relativa de la escala y σp la
 * incertidumbre de posición de cada punto, ambas en mm.
 */
data class Measurement(
    val label: String,
    val valueMm: Double,
    val uncertaintyMm95: Double,
    val status: MeasurementStatus,
) {
    companion object {
        const val MAX_RELATIVE_UNCERTAINTY_VALIDATED = 0.02

        fun distance(label: String, modelDistance: Double, scale: ScaleEstimate?, pointSigmaMm: Double): Measurement {
            if (scale == null || scale.method == ScaleMethod.NONE) {
                return Measurement(label, modelDistance, Double.NaN, MeasurementStatus.VISUAL)
            }
            val d = modelDistance * scale.mmPerModelUnit
            val sigma = sqrt((d * scale.relativeSigma).let { it * it } + 2 * pointSigmaMm * pointSigmaMm)
            val u95 = 2 * sigma
            val status = when {
                !scale.method.verifiable -> MeasurementStatus.DECLARED
                d > 0 && u95 / d > MAX_RELATIVE_UNCERTAINTY_VALIDATED -> MeasurementStatus.LOW_CONFIDENCE
                else -> MeasurementStatus.VALIDATED
            }
            return Measurement(label, d, u95, status)
        }

        /** Incertidumbre de posición de un punto de ARCore: 5 mm + 1 % de su distancia a la cámara (estimación conservadora, por validar). */
        fun arPointSigmaMm(distanceToCameraM: Double): Double = 5.0 + 10.0 * distanceToCameraM

        /**
         * Distancia entre dos puntos en coordenadas del mundo de ARCore (metros).
         * La escala viene de los sensores, sin referencia física, por eso el estado es [MeasurementStatus.ESTIMATED].
         */
        fun arDistance(label: String, a: DoubleArray, b: DoubleArray, camDistA: Double, camDistB: Double): Measurement {
            val dx = a[0] - b[0]
            val dy = a[1] - b[1]
            val dz = a[2] - b[2]
            val dMm = sqrt(dx * dx + dy * dy + dz * dz) * 1000.0
            val sa = arPointSigmaMm(camDistA)
            val sb = arPointSigmaMm(camDistB)
            return Measurement(label, dMm, 2 * sqrt(sa * sa + sb * sb), MeasurementStatus.ESTIMATED)
        }
    }
}
