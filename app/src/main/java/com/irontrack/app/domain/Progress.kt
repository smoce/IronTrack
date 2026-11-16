package com.irontrack.app.domain

import com.irontrack.app.data.Exercise
import com.irontrack.app.data.ExerciseWithHistory
import com.irontrack.app.data.SessionWithSets
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs

/** Summary of one week (Monday to Sunday) of an exercise. */
data class WeekStats(
    val weekStart: LocalDate,
    val maxWeight: Double,
    val volume: Double,
    val bestOneRm: Double,
    val totalSets: Int,
    val totalReps: Int,
    val trainingDays: Int,
)

enum class Trend { UP, DOWN, SAME, NONE }

enum class Metric(val label: String, val unit: String) {
    MAX_WEIGHT("Peso máx.", "kg"),
    ONE_RM("1RM estimado", "kg"),
    VOLUME("Volumen", "kg"),
    REPS("Reps totales", "reps"),
    ;

    fun of(week: WeekStats): Double = when (this) {
        MAX_WEIGHT -> week.maxWeight
        ONE_RM -> week.bestOneRm
        VOLUME -> week.volume
        REPS -> week.totalReps.toDouble()
    }
}

enum class Reference(val label: String) {
    PREVIOUS("Semana anterior"),
    MONTH("Hace 4 semanas"),
    FIRST("Primera semana"),
}

data class ExerciseSummary(
    val exercise: Exercise,
    val lastWeek: WeekStats?,
    val previousWeek: WeekStats?,
    val lastDay: LocalDate?,
) {
    val trend: Trend get() = Progress.trend(lastWeek?.maxWeight, previousWeek?.maxWeight)
}

object Progress {

    fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Estimated 1RM using the Epley formula. */
    fun epley(weight: Double, reps: Int): Double = when {
        reps <= 0 -> 0.0
        reps == 1 -> weight
        else -> weight * (1 + reps / 30.0)
    }

    /** Sets that count for statistics: ticked as done and with at least one rep. */
    fun countedSets(session: SessionWithSets): List<com.irontrack.app.data.WorkSet> =
        session.sets.filter { it.done && it.reps > 0 }

    /** Groups sessions by week, in ascending chronological order. Only done sets count. */
    fun weekly(sessions: List<SessionWithSets>): List<WeekStats> =
        sessions
            .flatMap { s ->
                val day = LocalDate.ofEpochDay(s.session.epochDay)
                countedSets(s).map { day to it }
            }
            .groupBy { weekStart(it.first) }
            .map { (week, entries) ->
                val sets = entries.map { it.second }
                WeekStats(
                    weekStart = week,
                    maxWeight = sets.maxOf { it.weight },
                    volume = sets.sumOf { it.weight * it.reps },
                    bestOneRm = sets.maxOf { epley(it.weight, it.reps) },
                    totalSets = sets.size,
                    totalReps = sets.sumOf { it.reps },
                    trainingDays = entries.map { it.first }.distinct().size,
                )
            }
            .sortedBy { it.weekStart }

    /** Week to compare the latest recorded week against. */
    fun reference(weeks: List<WeekStats>, ref: Reference): WeekStats? {
        if (weeks.size < 2) return null
        val current = weeks.last()
        return when (ref) {
            Reference.PREVIOUS -> weeks[weeks.size - 2]
            Reference.MONTH -> weeks.dropLast(1)
                .lastOrNull { !it.weekStart.isAfter(current.weekStart.minusWeeks(4)) }
            Reference.FIRST -> weeks.first()
        }
    }

    fun trend(current: Double?, previous: Double?): Trend {
        if (current == null || previous == null) return Trend.NONE
        val diff = current - previous
        return when {
            abs(diff) < 0.001 -> Trend.SAME
            diff > 0 -> Trend.UP
            else -> Trend.DOWN
        }
    }

    fun percent(current: Double, previous: Double): Double? =
        if (previous == 0.0) null else (current - previous) / previous * 100

    fun summary(item: ExerciseWithHistory): ExerciseSummary {
        val weeks = weekly(item.sessions)
        val lastDay = item.sessions
            .filter { s -> s.sets.any { it.done } }
            .maxOfOrNull { it.session.epochDay }
            ?.let(LocalDate::ofEpochDay)
        return ExerciseSummary(
            exercise = item.exercise,
            lastWeek = weeks.lastOrNull(),
            previousWeek = weeks.getOrNull(weeks.size - 2),
            lastDay = lastDay,
        )
    }
}
