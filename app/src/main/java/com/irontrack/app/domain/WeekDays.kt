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

    fun letter(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "L"
        DayOfWeek.TUESDAY -> "M"
        DayOfWeek.WEDNESDAY -> "X"
        DayOfWeek.THURSDAY -> "J"
        DayOfWeek.FRIDAY -> "V"
        DayOfWeek.SATURDAY -> "S"
        DayOfWeek.SUNDAY -> "D"
    }

    fun name(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "Lunes"
        DayOfWeek.TUESDAY -> "Martes"
        DayOfWeek.WEDNESDAY -> "Miércoles"
        DayOfWeek.THURSDAY -> "Jueves"
        DayOfWeek.FRIDAY -> "Viernes"
        DayOfWeek.SATURDAY -> "Sábado"
        DayOfWeek.SUNDAY -> "Domingo"
    }

    /** "L · X · V" (Spanish day letters), or null if no days are assigned. */
    fun label(mask: Int): String? =
        all.filter { contains(mask, it) }.takeIf { it.isNotEmpty() }?.joinToString(" · ") { letter(it) }
}
