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

    /** Mask with only the 7 weekday bits. */
    private const val ALL_DAYS_MASK = 0b111_1111

    /** Removes control characters (newlines, tabs, NUL…), trims and caps the length. */
    fun name(raw: String): String =
        raw.filterNot(Char::isISOControl).trim().take(MAX_NAME_LENGTH)

    fun reps(raw: Int): Int = raw.coerceIn(0, MAX_REPS)

    /** Clamps to [0, MAX_WEIGHT_KG] and maps NaN/infinite values to 0. */
    fun weight(raw: Double): Double =
        if (raw.isNaN() || raw.isInfinite()) 0.0 else raw.coerceIn(0.0, MAX_WEIGHT_KG)

    fun days(raw: Int): Int = raw and ALL_DAYS_MASK
}
