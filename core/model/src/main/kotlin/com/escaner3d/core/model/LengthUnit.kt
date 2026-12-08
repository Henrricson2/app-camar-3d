package com.escaner3d.core.model

import java.util.Locale

/** Unidades de longitud soportadas. Internamente todas las medidas se guardan en milímetros. */
enum class LengthUnit(val symbol: String, val mmPerUnit: Double, val decimals: Int) {
    MILLIMETER("mm", 1.0, 1),
    CENTIMETER("cm", 10.0, 2),
    METER("m", 1000.0, 4),
    INCH("in", 25.4, 3);

    fun fromMillimeters(mm: Double): Double = mm / mmPerUnit

    fun toMillimeters(value: Double): Double = value * mmPerUnit

    /** Formato con coma decimal (es-CO) y el número de decimales propio de la unidad. */
    fun format(mm: Double, locale: Locale = Locale.forLanguageTag("es-CO")): String =
        String.format(locale, "%.${decimals}f %s", fromMillimeters(mm), symbol)
}
