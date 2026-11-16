package com.irontrack.app.domain

import com.irontrack.app.data.Exercise
import com.irontrack.app.data.ExerciseSession
import com.irontrack.app.data.ExerciseWithHistory
import com.irontrack.app.data.SessionWithSets
import com.irontrack.app.data.WorkSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Exercise types (weight, bodyweight, time) and the weekly summary. */
class ExerciseTypesTest {

    private var nextId = 1L
    private val monday = LocalDate.of(2026, 11, 9)

    private fun session(date: LocalDate, vararg sets: Pair<Int, Double>, done: Boolean = true): SessionWithSets {
        val id = nextId++
        return SessionWithSets(
            ExerciseSession(id = id, exerciseId = 1, epochDay = date.toEpochDay()),
            sets.mapIndexed { i, (reps, kg) -> WorkSet(sessionId = id, position = i, reps = reps, weight = kg, done = done) },
        )
    }

    private fun exercise(group: String, type: ExerciseType, vararg sessions: SessionWithSets) =
        ExerciseWithHistory(Exercise(id = nextId++, name = group, muscleGroup = group, type = type.name), sessions.toList())

    @Test
    fun parsesStoredTypesSafely() {
        assertEquals(ExerciseType.TIME, ExerciseType.of("TIME"))
        assertEquals(ExerciseType.WEIGHT, ExerciseType.of(null))
        assertEquals(ExerciseType.WEIGHT, ExerciseType.of("garbage"))
    }

    @Test
    fun formatsSetsPerType() {
        assertEquals("8 × 62,5 kg", ExerciseType.WEIGHT.formatSet(8, 62.5))
        assertEquals("12 reps", ExerciseType.BODYWEIGHT.formatSet(12, 0.0))
        assertEquals("6 reps (+10 kg)", ExerciseType.BODYWEIGHT.formatSet(6, 10.0))
        assertEquals("45 s", ExerciseType.TIME.formatSet(45, 0.0))
        assertEquals("1:05 min", ExerciseType.TIME.formatSet(65, 0.0))
    }

    @Test
    fun metricsAndLabelsDependOnType() {
        assertEquals(Metric.MAX_WEIGHT, ExerciseType.WEIGHT.primaryMetric)
        assertEquals(Metric.BEST_SET, ExerciseType.TIME.primaryMetric)
        assertEquals("Mejor tiempo", Metric.BEST_SET.label(ExerciseType.TIME))
        assertEquals("Lastre máx.", Metric.MAX_WEIGHT.label(ExerciseType.BODYWEIGHT))
        assertEquals("1:30 min", Metric.BEST_SET.format(90.0, ExerciseType.TIME))
        assertEquals("12 reps", Metric.BEST_SET.format(12.0, ExerciseType.BODYWEIGHT))
    }

    @Test
    fun weeklyStatsTrackTheBestSet() {
        val week = Progress.weekly(listOf(session(monday, 30 to 0.0, 60 to 0.0, 45 to 0.0))).single()
        assertEquals(60, week.bestSetReps)
        assertEquals(135, week.totalReps)
    }

    @Test
    fun timedRecordsAreTheLongestSet() {
        val sessions = listOf(session(monday, 30 to 0.0), session(monday.plusDays(2), 45 to 0.0))
        val records = Records.all(sessions, ExerciseType.TIME)
        assertEquals(listOf(RecordType.REPS), records.map { it.type })
        assertEquals(45.0, records.single().value, 0.0)
        assertEquals("Mejor tiempo", RecordType.REPS.label(ExerciseType.TIME))
        assertEquals(listOf(RecordType.REPS), Records.beatenOn(sessions, monday.plusDays(2), ExerciseType.TIME).map { it.type })
    }

    @Test
    fun bodyweightRecordsSkipZeroAddedWeight() {
        val sessions = listOf(session(monday, 10 to 0.0), session(monday.plusDays(2), 12 to 0.0))
        // Added weight is always 0, so there is no "Lastre máximo" record.
        assertEquals(listOf(RecordType.REPS), Records.all(sessions, ExerciseType.BODYWEIGHT).map { it.type })
    }

    @Test
    fun weeklySummaryComparesDoneSetsByGroup() {
        val today = monday.plusDays(9) // Wednesday of the following week
        val thisWeek = monday.plusDays(7)
        val summary = WeeklySummary.compute(
            listOf(
                exercise(
                    "Pecho", ExerciseType.WEIGHT,
                    session(monday, 10 to 50.0, 8 to 60.0), // last week: 2 sets, 980 kg
                    session(thisWeek, 10 to 50.0), // this week: 1 set, 500 kg
                    session(thisWeek.plusDays(1), 10 to 50.0, done = false), // pending: ignored
                ),
                exercise("Core", ExerciseType.TIME, session(thisWeek.plusDays(2), 60 to 0.0, 45 to 0.0)),
                exercise("Piernas", ExerciseType.WEIGHT, session(monday.minusWeeks(3), 5 to 100.0)), // too old
            ),
            today,
        )!!
        val byGroup = summary.groups.associateBy { it.group }
        assertEquals(setOf("Pecho", "Core"), byGroup.keys)
        assertEquals(GroupWeek("Pecho", 1, 2), byGroup["Pecho"])
        assertEquals(GroupWeek("Core", 2, 0), byGroup["Core"])
        assertEquals(3, summary.setsThisWeek)
        assertEquals(2, summary.setsLastWeek)
        assertEquals(500.0, summary.volumeThisWeek, 0.0) // timed sets add no volume
        assertEquals(980.0, summary.volumeLastWeek, 0.0)
        assertEquals(2, summary.daysThisWeek)
    }

    @Test
    fun weeklySummaryIsNullWithoutRecentTraining() {
        assertNull(WeeklySummary.compute(emptyList(), monday))
        val old = exercise("Pecho", ExerciseType.WEIGHT, session(monday.minusWeeks(5), 10 to 50.0))
        assertNull(WeeklySummary.compute(listOf(old), monday))
        assertTrue(Fmt.duration(59) == "59 s" && Fmt.duration(600) == "10:00 min")
    }
}
