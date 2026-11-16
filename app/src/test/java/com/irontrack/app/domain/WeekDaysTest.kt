package com.irontrack.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.WEDNESDAY

class WeekDaysTest {
    @Test
    fun maskOperations() {
        var mask = 0
        mask = WeekDays.toggle(mask, MONDAY)
        mask = WeekDays.with(mask, WEDNESDAY, true)
        mask = WeekDays.with(mask, FRIDAY, true)
        assertTrue(WeekDays.contains(mask, MONDAY))
        assertFalse(WeekDays.contains(mask, SUNDAY))
        assertEquals("L · X · V", WeekDays.label(mask))
        mask = WeekDays.with(mask, WEDNESDAY, false)
        mask = WeekDays.toggle(mask, MONDAY)
        assertEquals("V", WeekDays.label(mask))
        assertNull(WeekDays.label(0))
        assertEquals(0b1000000, WeekDays.bit(SUNDAY))
    }
}
