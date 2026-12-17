package com.irontrack.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RoutineDaysTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun maskOperations() {
        var mask = 0
        mask = RoutineDays.toggle(mask, 1)
        mask = RoutineDays.with(mask, 3, true)
        mask = RoutineDays.with(mask, 5, true)
        assertTrue(RoutineDays.contains(mask, 1))
        assertFalse(RoutineDays.contains(mask, 7))
        assertEquals("D1 · D3 · D5", RoutineDays.label(mask))
        assertEquals(listOf(1, 3, 5), RoutineDays.of(mask))
        mask = RoutineDays.with(mask, 3, false)
        mask = RoutineDays.toggle(mask, 1)
        assertEquals("D5", RoutineDays.label(mask))
        assertNull(RoutineDays.label(0))
        assertEquals(0b1000000, RoutineDays.bit(7))
    }

    @Test
    fun compactionClosesRestDayGaps() {
        // Monday, Wednesday and Friday from the weekday era: days 1, 3 and 5.
        val masks = listOf(RoutineDays.bit(1), RoutineDays.bit(3) or RoutineDays.bit(5), RoutineDays.bit(5), 0)
        val compaction = RoutineDays.compaction(masks)
        assertEquals(mapOf(1 to 1, 3 to 2, 5 to 3), compaction)
        assertEquals(listOf(2, 3), RoutineDays.of(RoutineDays.remap(masks[1], compaction)))
        assertEquals(0, RoutineDays.remap(0, compaction))
        // Already consecutive days are left as they are.
        assertEquals(mapOf(1 to 1, 2 to 2), RoutineDays.compaction(listOf(0b11)))
        assertEquals(emptyMap<Int, Int>(), RoutineDays.compaction(emptyList()))
    }

    @Test
    fun currentDayFollowsTheLastOneTrained() {
        val d1 = RoutineDays.bit(1)
        val d2 = RoutineDays.bit(2)
        val d3 = RoutineDays.bit(3)
        // No routine or no history: day 1 (or the first used day).
        assertEquals(1, RoutineDays.current(emptyList(), today))
        assertEquals(2, RoutineDays.current(listOf(d2 to null, d3 to null), today))
        // Trained day 1 two days ago: day 2 is next.
        val history = listOf(d1 to today.minusDays(2), d1 to today.minusDays(2), d2 to today.minusDays(5), d3 to null)
        assertEquals(2, RoutineDays.current(history, today))
        // After the last day it wraps around to the first.
        assertEquals(1, RoutineDays.current(listOf(d1 to today.minusDays(9), d3 to today.minusDays(1)), today))
        // Already training today: stays on today's day.
        assertEquals(1, RoutineDays.current(listOf(d1 to today, d2 to today.minusDays(3)), today))
        // An exercise shared by several days counts for each; the day most trained wins.
        val shared = listOf((d1 or d2) to today.minusDays(1), d2 to today.minusDays(1), d3 to null)
        assertEquals(3, RoutineDays.current(shared, today))
        // Days beyond the training days set by the user are skipped.
        assertEquals(1, RoutineDays.current(shared, today, dayCount = 2))
    }
}
