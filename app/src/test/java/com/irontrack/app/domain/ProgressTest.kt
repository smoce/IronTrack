package com.irontrack.app.domain

import com.irontrack.app.data.ExerciseSession
import com.irontrack.app.data.SessionWithSets
import com.irontrack.app.data.WorkSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ProgressTest {

    private var nextId = 1L

    private fun session(date: LocalDate, vararg sets: Pair<Int, Double>): SessionWithSets {
        val id = nextId++
        return SessionWithSets(
            ExerciseSession(id = id, exerciseId = 1, epochDay = date.toEpochDay()),
            sets.mapIndexed { i, (reps, kg) -> WorkSet(sessionId = id, position = i, reps = reps, weight = kg, done = true) },
        )
    }

    @Test
    fun groupsSessionsByIsoWeek() {
        val monday = LocalDate.of(2026, 11, 9)
        val weeks = Progress.weekly(
            listOf(
                session(monday, 10 to 60.0, 8 to 65.0),
                session(monday.plusDays(3), 6 to 70.0),
                session(monday.plusDays(7), 8 to 72.5),
            ),
        )
        assertEquals(2, weeks.size)
        assertEquals(monday, weeks[0].weekStart)
        assertEquals(70.0, weeks[0].maxWeight, 0.0)
        assertEquals(10 * 60.0 + 8 * 65.0 + 6 * 70.0, weeks[0].volume, 0.001)
        assertEquals(2, weeks[0].trainingDays)
        assertEquals(72.5, weeks[1].maxWeight, 0.0)
        assertEquals(Trend.UP, Progress.trend(weeks[1].maxWeight, weeks[0].maxWeight))
    }

    @Test
    fun ignoresSetsWithZeroReps() {
        val weeks = Progress.weekly(listOf(session(LocalDate.of(2026, 11, 10), 0 to 100.0, 5 to 50.0)))
        assertEquals(50.0, weeks.single().maxWeight, 0.0)
    }

    @Test
    fun referenceWeeks() {
        val start = LocalDate.of(2026, 9, 7)
        val weeks = Progress.weekly((0..5L).map { session(start.plusWeeks(it), 5 to 50.0 + it) })
        assertEquals(start.plusWeeks(4), Progress.reference(weeks, Reference.PREVIOUS)!!.weekStart)
        assertEquals(start.plusWeeks(1), Progress.reference(weeks, Reference.MONTH)!!.weekStart)
        assertEquals(start, Progress.reference(weeks, Reference.FIRST)!!.weekStart)
        assertNull(Progress.reference(weeks.take(1), Reference.PREVIOUS))
    }

    @Test
    fun epleyFormula() {
        assertEquals(100.0, Progress.epley(100.0, 1), 0.0)
        assertEquals(100.0 * (1 + 10 / 30.0), Progress.epley(100.0, 10), 0.0001)
    }
}
