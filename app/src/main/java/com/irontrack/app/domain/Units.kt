package com.irontrack.app.domain

/** Unit used to show and type weights. Everything is stored in kilograms. */
enum class WeightUnit(private val es: String, val symbol: String, val perKg: Double, val step: Double) {
    KG("Kilogramos (kg)", "kg", 1.0, 2.5),
    LB("Libras (lb)", "lb", 2.20462262185, 5.0),
    ;

    val label: String get() = tr(es)

    companion object {
        fun of(raw: String?): WeightUnit = entries.firstOrNull { it.name == raw } ?: KG
    }
}

/**
 * The weight unit currently chosen in Settings. Formatting code reads it, so the whole UI is
 * recomposed when it changes (see MainActivity). Defaults to kilograms (and in unit tests).
 */
object Units {
    @Volatile
    var weight: WeightUnit = WeightUnit.KG

    val symbol: String get() = weight.symbol

    /** Kilograms → value in the chosen unit. */
    fun toDisplay(kg: Double): Double = kg * weight.perKg

    /** Value typed in the chosen unit → kilograms. */
    fun fromDisplay(value: Double): Double = value / weight.perKg
}
