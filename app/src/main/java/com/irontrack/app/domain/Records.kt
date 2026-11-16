package com.irontrack.app.domain

import com.irontrack.app.data.SessionWithSets
import java.time.LocalDate

enum class RecordType(val label: String, val unit: String) {
    MAX_WEIGHT("Peso máximo", "kg"),
    ONE_RM("1RM estimado", "kg"),
    VOLUME("Volumen en una sesión", "kg"),
    REPS("Reps en una serie", "reps"),
}

/** Best value of one record type and the day it was first reached. */
data class RecordEntry(val type: RecordType, val value: Double, val day: LocalDate)

/** Personal records of an exercise. Only sets ticked as done count (see Progress.countedSets). */
object Records {

    /** All-time records, in [RecordType] order. Types with no data are left out. */
    fun all(sessions: List<SessionWithSets>): List<RecordEntry> {
        val byDay = sessions.sortedBy { it.session.epochDay }
        return RecordType.entries.mapNotNull { type ->
            var best: RecordEntry? = null
            for (s in byDay) {
                val value = dayValue(s, type) ?: continue
                // Strictly greater: a tie keeps the day the record was first reached.
                if (best == null || value > best.value + EPSILON) {
                    best = RecordEntry(type, value, LocalDate.ofEpochDay(s.session.epochDay))
                }
            }
            best
        }
    }

    /**
     * Records beaten on [day]: the day's value is higher than every earlier day's. Nothing counts
     * as a record on the first day of history, since there is nothing to beat yet.
     */
    fun beatenOn(sessions: List<SessionWithSets>, day: LocalDate): List<RecordEntry> {
        val epoch = day.toEpochDay()
        val today = sessions.firstOrNull { it.session.epochDay == epoch } ?: return emptyList()
        val before = sessions.filter { it.session.epochDay < epoch }
        return RecordType.entries.mapNotNull { type ->
            val value = dayValue(today, type) ?: return@mapNotNull null
            val previousBest = before.mapNotNull { dayValue(it, type) }.maxOrNull() ?: return@mapNotNull null
            if (value > previousBest + EPSILON) RecordEntry(type, value, day) else null
        }
    }

    /** The day's value for a record type, or null if the day has no counted sets. */
    fun dayValue(session: SessionWithSets, type: RecordType): Double? {
        val sets = Progress.countedSets(session).ifEmpty { return null }
        return when (type) {
            RecordType.MAX_WEIGHT -> sets.maxOf { it.weight }
            RecordType.ONE_RM -> sets.maxOf { Progress.epley(it.weight, it.reps) }
            RecordType.VOLUME -> sets.sumOf { it.weight * it.reps }
            RecordType.REPS -> sets.maxOf { it.reps }.toDouble()
        }
    }

    private const val EPSILON = 0.001
}
