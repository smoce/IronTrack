package com.irontrack.app.domain

import java.time.LocalDate

/**
 * Numbered routine days ("Día 1", "Día 2"…), stored as a bitmask: bit 0 = day 1 … bit 6 = day 7.
 * Days are not tied to the calendar, so the user can train them on any weekday.
 */
object RoutineDays {
    const val MAX = 7

    /** Days shown when the routine is empty, so there is room to start one. */
    private const val MIN_SHOWN = 3

    fun bit(day: Int): Int = 1 shl (day - 1)

    fun contains(mask: Int, day: Int): Boolean = mask and bit(day) != 0

    fun toggle(mask: Int, day: Int): Int = mask xor bit(day)

    fun with(mask: Int, day: Int, enabled: Boolean): Int =
        if (enabled) mask or bit(day) else mask and bit(day).inv()

    /** Days present in [mask], in order. */
    fun of(mask: Int): List<Int> = (1..MAX).filter { contains(mask, it) }

    /** "Día 2" / "Day 2". */
    fun name(day: Int): String = tr("Día %s", day)

    /** Day name inside a sentence: "el día 2" in Spanish, "Day 2" in English. */
    fun nameInSentence(day: Int): String =
        if (I18n.language == Language.EN) name(day) else name(day).lowercase(I18n.locale)

    /** "D1 · D3", or null if no days are assigned. */
    fun label(mask: Int): String? = of(mask).takeIf { it.isNotEmpty() }?.joinToString(" · ") { "D$it" }

    /** How many day tabs to show: every used day plus one empty day to grow the routine into. */
    fun shownCount(masks: Collection<Int>): Int {
        val highest = masks.flatMap(::of).maxOrNull() ?: 0
        return (highest + 1).coerceIn(MIN_SHOWN, MAX)
    }

    /**
     * The routine day to train on [today]: the day already being trained today if any of its
     * exercises has a session today, else the day after the last one trained (wrapping around),
     * else day 1. [exercises] pairs each exercise's day mask with its last training date.
     */
    fun current(exercises: List<Pair<Int, LocalDate?>>, today: LocalDate): Int {
        val used = exercises.flatMap { of(it.first) }.distinct().sorted()
        if (used.isEmpty()) return 1
        fun busiestDayOn(date: LocalDate): Int? = exercises
            .filter { it.second == date }
            .flatMap { of(it.first) }
            .groupingBy { it }.eachCount()
            .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenByDescending { it.key })
            ?.key
        busiestDayOn(today)?.let { return it }
        val lastDate = exercises.mapNotNull { it.second }.filter { it < today }.maxOrNull() ?: return used.first()
        val last = busiestDayOn(lastDate) ?: return used.first()
        return used.firstOrNull { it > last } ?: used.first()
    }
}
