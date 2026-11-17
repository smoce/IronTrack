package com.irontrack.app.domain

import java.time.DayOfWeek

/** Helpers for the routine-days bitmask (bit 0 = Monday … bit 6 = Sunday). */
object WeekDays {
    val all: List<DayOfWeek> = DayOfWeek.entries

    fun bit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun contains(mask: Int, day: DayOfWeek): Boolean = mask and bit(day) != 0

    fun toggle(mask: Int, day: DayOfWeek): Int = mask xor bit(day)

    fun with(mask: Int, day: DayOfWeek, enabled: Boolean): Int =
        if (enabled) mask or bit(day) else mask and bit(day).inv()

    /** Spanish "L M X J V S D" or English "M T W T F S S". */
    fun letter(day: DayOfWeek): String = if (I18n.language == Language.EN) {
        "MTWTFSS"[day.value - 1].toString()
    } else {
        "LMXJVSD"[day.value - 1].toString()
    }

    fun name(day: DayOfWeek): String = if (I18n.language == Language.EN) {
        day.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
    } else {
        spanishName(day)
    }

    /** Day name inside a sentence: lowercase in Spanish ("el lunes"), capitalized in English. */
    fun nameInSentence(day: DayOfWeek): String =
        if (I18n.language == Language.EN) name(day) else name(day).lowercase(I18n.locale)

    private fun spanishName(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Lunes"
        DayOfWeek.TUESDAY -> "Martes"
        DayOfWeek.WEDNESDAY -> "Miércoles"
        DayOfWeek.THURSDAY -> "Jueves"
        DayOfWeek.FRIDAY -> "Viernes"
        DayOfWeek.SATURDAY -> "Sábado"
        DayOfWeek.SUNDAY -> "Domingo"
    }

    /** "L · X · V" (day letters in the app language), or null if no days are assigned. */
    fun label(mask: Int): String? =
        all.filter { contains(mask, it) }.takeIf { it.isNotEmpty() }?.joinToString(" · ") { letter(it) }
}
