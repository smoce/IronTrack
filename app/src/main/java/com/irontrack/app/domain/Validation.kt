package com.irontrack.app.domain

/**
 * Input limits and sanitizing applied before anything is stored.
 * The UI enforces the same limits, but the repository re-applies them so the
 * database never holds out-of-range or malformed values.
 */
object Validation {
    const val MAX_NAME_LENGTH = 50
    const val MAX_REPS = 999
    const val MAX_WEIGHT_KG = 1000.0
    const val MAX_NOTE_LENGTH = 500
    const val MIN_BODY_WEIGHT_KG = 20.0
    const val MAX_BODY_WEIGHT_KG = 400.0
    const val MAX_MACHINE_SETTINGS_LENGTH = 300

    /** Timed sets (plank, cardio): up to 6 hours. */
    const val MAX_SECONDS = 6 * 3600
    const val MAX_DISTANCE_KM = 500.0
    const val MAX_SPEED_KMH = 50.0
    const val MAX_INCLINE = 40.0
    const val MAX_LEVEL = 50

    /** Mask with only the 7 routine-day bits. */
    private const val ALL_DAYS_MASK = 0b111_1111

    /**
     * Invisible characters that reorder or hide text (bidirectional overrides/isolates, marks,
     * BOM). They can make a name read differently from what it contains, so they are removed.
     * Zero-width joiners stay: emoji sequences need them.
     */
    private fun isHiddenControl(c: Char): Boolean =
        c in '\u202A'..'\u202E' || c in '\u2066'..'\u2069' || c == '\u200E' || c == '\u200F' ||
            c == '\u061C' || c == '\uFEFF'

    /** Removes control characters (newlines, tabs, NUL, bidi overrides…), trims and caps the length. */
    fun name(raw: String): String =
        raw.filterNot { it.isISOControl() || isHiddenControl(it) }.trim().take(MAX_NAME_LENGTH)

    /** Like [name] but keeps line breaks: removes other control characters, trims and caps the length. */
    fun note(raw: String): String =
        raw.replace("\r\n", "\n").filter { it == '\n' || !(it.isISOControl() || isHiddenControl(it)) }
            .trim().take(MAX_NOTE_LENGTH)

    fun reps(raw: Int): Int = raw.coerceIn(0, MAX_REPS)

    /** The set's reps field: reps, or seconds for timed exercise types. */
    fun reps(raw: Int, type: ExerciseType): Int = raw.coerceIn(0, type.maxReps)

    /** Clamps a cardio value to [0, max]; NaN/infinite become 0. */
    fun cardio(raw: Double, max: Double): Double =
        if (raw.isNaN() || raw.isInfinite()) 0.0 else raw.coerceIn(0.0, max)

    fun level(raw: Int): Int = raw.coerceIn(0, MAX_LEVEL)

    /** Free text about a machine's setup: same rules as notes, shorter. */
    fun machineSettings(raw: String): String = note(raw).take(MAX_MACHINE_SETTINGS_LENGTH)

    /** A known Equipment name, or "" (not specified). */
    fun equipment(raw: String?): String = Equipment.of(raw)?.name ?: ""

    /** Clamps to [0, MAX_WEIGHT_KG] and maps NaN/infinite values to 0. */
    fun weight(raw: Double): Double =
        if (raw.isNaN() || raw.isInfinite()) 0.0 else raw.coerceIn(0.0, MAX_WEIGHT_KG)

    fun days(raw: Int): Int = raw and ALL_DAYS_MASK

    /**
     * Body weight rounded to 0.01 kg (fine enough that a value typed in pounds reads back the same)
     * and clamped to a human range; null for NaN/infinite.
     */
    fun bodyWeight(raw: Double): Double? =
        if (raw.isNaN() || raw.isInfinite()) null
        else (Math.round(raw.coerceIn(MIN_BODY_WEIGHT_KG, MAX_BODY_WEIGHT_KG) * 100) / 100.0)

    fun type(raw: String?): String = ExerciseType.of(raw).name
}
