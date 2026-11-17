package com.irontrack.app.domain

/** Optional per-session settings of a cardio machine, stored in WorkSet's extra columns. */
enum class CardioField(private val es: String, val step: Double, val max: Double, val decimals: Boolean) {
    SPEED("KM/H", 0.5, Validation.MAX_SPEED_KMH, true),
    INCLINE("%", 0.5, Validation.MAX_INCLINE, true),
    LEVEL("NIVEL", 1.0, Validation.MAX_LEVEL.toDouble(), false),
    DISTANCE("KM", 0.1, Validation.MAX_DISTANCE_KM, true),
    ;

    val label: String get() = tr(es)
}

/**
 * What an exercise is done with. Strength exercises use the first group (barbell, dumbbells,
 * machine, cable); cardio exercises use a cardio machine, which decides the set fields shown.
 * Stored by name in Exercise.equipment ("" = not specified).
 */
enum class Equipment(private val es: String, val cardio: Boolean, val cardioFields: List<CardioField> = emptyList()) {
    BARBELL("Barra", false),
    DUMBBELL("Mancuernas", false),
    MACHINE("Máquina", false),
    CABLE("Polea", false),
    OTHER("Otro", false),

    TREADMILL("Cinta", true, listOf(CardioField.SPEED, CardioField.INCLINE, CardioField.DISTANCE)),
    ELLIPTICAL("Elíptica", true, listOf(CardioField.LEVEL, CardioField.INCLINE, CardioField.DISTANCE)),
    ROWER("Remo", true, listOf(CardioField.LEVEL, CardioField.DISTANCE)),
    BIKE("Bicicleta", true, listOf(CardioField.LEVEL, CardioField.DISTANCE)),
    STAIRS("Escaladora", true, listOf(CardioField.LEVEL)),
    OTHER_CARDIO("Otra", true, listOf(CardioField.LEVEL, CardioField.SPEED, CardioField.INCLINE, CardioField.DISTANCE)),
    ;

    val label: String get() = tr(es)

    /** Machines and cables have adjustable parts (seat height, pulley position…) worth noting down. */
    val hasMachineSettings: Boolean get() = this == MACHINE || this == CABLE

    companion object {
        val strength: List<Equipment> = entries.filterNot { it.cardio }
        val cardioMachines: List<Equipment> = entries.filter { it.cardio }

        /** Parses a stored name; "" or unknown values mean "not specified". */
        fun of(raw: String?): Equipment? = entries.firstOrNull { it.name == raw }
    }
}
