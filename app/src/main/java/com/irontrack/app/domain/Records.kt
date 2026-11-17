package com.irontrack.app.domain

import com.irontrack.app.data.SessionWithSets
import java.time.LocalDate

enum class RecordType {
    MAX_WEIGHT,
    ONE_RM,
    VOLUME,
    /** Most reps in one set, or longest time for timed exercises. */
    REPS,
    /** Cardio: total time of one session. */
    SESSION_TIME,
    /** Cardio: total distance of one session. */
    DISTANCE,
    ;

    fun label(type: ExerciseType): String = when (this) {
        MAX_WEIGHT -> if (type == ExerciseType.BODYWEIGHT) tr("Lastre máximo") else tr("Peso máximo")
        ONE_RM -> tr("1RM estimado")
        VOLUME -> tr("Volumen en una sesión")
        REPS -> if (type.isTimed) tr("Mejor tiempo") else tr("Reps en una serie")
        SESSION_TIME -> tr("Sesión más larga")
        DISTANCE -> tr("Distancia en una sesión")
    }

    fun unit(type: ExerciseType): String = when (this) {
        MAX_WEIGHT, ONE_RM, VOLUME -> "kg"
        REPS -> if (type.isTimed) "s" else "reps"
        SESSION_TIME -> "s"
        DISTANCE -> "km"
    }

    fun format(value: Double, type: ExerciseType): String = Fmt.value(value, unit(type))
}

/** Best value of one record type and the day it was first reached. */
data class RecordEntry(val type: RecordType, val value: Double, val day: LocalDate)

/** Personal records of an exercise. Only sets ticked as done count (see Progress.countedSets). */
object Records {

    /** All-time records for the exercise type, in order. Types with no data (or only zeros) are left out. */
    fun all(sessions: List<SessionWithSets>, exerciseType: ExerciseType = ExerciseType.WEIGHT): List<RecordEntry> {
        val byDay = sessions.sortedBy { it.session.epochDay }
        return exerciseType.records.mapNotNull { type ->
            var best: RecordEntry? = null
            for (s in byDay) {
                val value = dayValue(s, type)?.takeIf { it > 0 } ?: continue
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
    fun beatenOn(
        sessions: List<SessionWithSets>,
        day: LocalDate,
        exerciseType: ExerciseType = ExerciseType.WEIGHT,
    ): List<RecordEntry> {
        val epoch = day.toEpochDay()
        val today = sessions.firstOrNull { it.session.epochDay == epoch } ?: return emptyList()
        val before = sessions.filter { it.session.epochDay < epoch }
        return exerciseType.records.mapNotNull { type ->
            val value = dayValue(today, type)?.takeIf { it > 0 } ?: return@mapNotNull null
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
            RecordType.SESSION_TIME -> sets.sumOf { it.reps }.toDouble()
            RecordType.DISTANCE -> sets.sumOf { it.distance }
        }
    }

    private const val EPSILON = 0.001
}
