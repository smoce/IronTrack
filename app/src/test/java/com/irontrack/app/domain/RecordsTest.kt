package com.irontrack.app.domain

import com.irontrack.app.data.ExerciseSession
import com.irontrack.app.data.SessionWithSets
import com.irontrack.app.data.WorkSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecordsTest {

    private var nextId = 1L
    private val monday = LocalDate.of(2026, 11, 9)

    /** Each set is reps to kg; pass done = false for a set that was not performed. */
    private fun session(date: LocalDate, vararg sets: Pair<Int, Double>, done: Boolean = true): SessionWithSets {
        val id = nextId++
        return SessionWithSets(
            ExerciseSession(id = id, exerciseId = 1, epochDay = date.toEpochDay()),
            sets.mapIndexed { i, (reps, kg) -> WorkSet(sessionId = id, position = i, reps = reps, weight = kg, done = done) },
        )
    }

    @Test
    fun allKeepsTheFirstDayEachRecordWasReached() {
        val records = Records.all(
            listOf(
                session(monday, 10 to 60.0, 8 to 70.0),
                session(monday.plusDays(2), 3 to 70.0), // ties the weight: the record stays on Monday
                session(monday.plusDays(4), 12 to 50.0),
            ),
        ).associateBy { it.type }

        assertEquals(70.0, records.getValue(RecordType.MAX_WEIGHT).value, 0.0)
        assertEquals(monday, records.getValue(RecordType.MAX_WEIGHT).day)
        assertEquals(12.0, records.getValue(RecordType.REPS).value, 0.0)
        assertEquals(monday.plusDays(4), records.getValue(RecordType.REPS).day)
        assertEquals(10 * 60.0 + 8 * 70.0, records.getValue(RecordType.VOLUME).value, 0.001)
        assertEquals(Progress.epley(70.0, 8), records.getValue(RecordType.ONE_RM).value, 0.001)
    }

    @Test
    fun beatenOnComparesWithEarlierDaysOnly() {
        val sessions = listOf(
            session(monday, 8 to 60.0),
            session(monday.plusDays(2), 8 to 62.5),
            session(monday.plusDays(4), 8 to 70.0),
        )
        val beaten = Records.beatenOn(sessions, monday.plusDays(2)).map { it.type }
        assertEquals(listOf(RecordType.MAX_WEIGHT, RecordType.ONE_RM, RecordType.VOLUME), beaten)
        // Later days do not matter for the day being viewed.
        assertEquals(62.5, Records.beatenOn(sessions, monday.plusDays(2)).first().value, 0.0)
    }

    @Test
    fun noRecordsOnTheFirstDayOrWithoutHistory() {
        val first = session(monday, 8 to 60.0)
        assertTrue(Records.beatenOn(listOf(first), monday).isEmpty())
        assertTrue(Records.beatenOn(emptyList(), monday).isEmpty())
    }

    @Test
    fun pendingSetsDoNotCount() {
        val sessions = listOf(
            session(monday, 8 to 60.0),
            session(monday.plusDays(1), 8 to 100.0, done = false),
        )
        assertTrue(Records.beatenOn(sessions, monday.plusDays(1)).isEmpty())
        assertEquals(60.0, Records.all(sessions).first { it.type == RecordType.MAX_WEIGHT }.value, 0.0)
        assertEquals(1, Progress.weekly(sessions).single().totalSets)
    }
}
