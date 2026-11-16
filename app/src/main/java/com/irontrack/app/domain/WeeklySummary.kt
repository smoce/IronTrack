package com.irontrack.app.domain

import com.irontrack.app.data.ExerciseWithHistory
import java.time.LocalDate

/** Done sets of one muscle group this week and last week. */
data class GroupWeek(val group: String, val setsThisWeek: Int, val setsLastWeek: Int)

/** Training this week (Monday to today) compared with the whole of last week. */
data class WeekSummary(
    val groups: List<GroupWeek>,
    val setsThisWeek: Int,
    val setsLastWeek: Int,
    /** reps × kg of weight exercises only (bodyweight and timed sets have no comparable volume). */
    val volumeThisWeek: Double,
    val volumeLastWeek: Double,
    val daysThisWeek: Int,
)

object WeeklySummary {

    /** Returns null when there are no done sets in either week. */
    fun compute(items: List<ExerciseWithHistory>, today: LocalDate): WeekSummary? {
        val thisWeek = Progress.weekStart(today)
        val lastWeek = thisWeek.minusWeeks(1)

        val groupSets = mutableMapOf<String, IntArray>() // [this week, last week]
        val volume = DoubleArray(2)
        val days = mutableSetOf<Long>()

        for (item in items) {
            val isWeight = ExerciseType.of(item.exercise.type) == ExerciseType.WEIGHT
            for (session in item.sessions) {
                val week = Progress.weekStart(LocalDate.ofEpochDay(session.session.epochDay))
                val slot = when (week) {
                    thisWeek -> 0
                    lastWeek -> 1
                    else -> continue
                }
                val sets = Progress.countedSets(session).ifEmpty { continue }
                groupSets.getOrPut(item.exercise.muscleGroup) { IntArray(2) }[slot] += sets.size
                if (isWeight) volume[slot] += sets.sumOf { it.weight * it.reps }
                if (slot == 0) days += session.session.epochDay
            }
        }
        if (groupSets.isEmpty()) return null

        val groups = groupSets.map { (group, counts) -> GroupWeek(group, counts[0], counts[1]) }
        return WeekSummary(
            groups = groups,
            setsThisWeek = groups.sumOf { it.setsThisWeek },
            setsLastWeek = groups.sumOf { it.setsLastWeek },
            volumeThisWeek = volume[0],
            volumeLastWeek = volume[1],
            daysThisWeek = days.size,
        )
    }
}
