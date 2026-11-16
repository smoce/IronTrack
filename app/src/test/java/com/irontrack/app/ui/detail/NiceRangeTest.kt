package com.irontrack.app.ui.detail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NiceRangeTest {
    @Test
    fun rangeUsesRoundStepsAndContainsData() {
        listOf(40.0 to 45.0, 40.0 to 40.0, 52.5 to 97.5, 1200.0 to 3450.0, 0.0 to 0.0).forEach { (lo, hi) ->
            val (min, max) = niceRange(lo, hi)
            val step = (max - min) / 3
            assertTrue("$lo..$hi -> $min..$max", min <= lo && max > hi)
            assertEquals(0.0, min % step, 1e-9)
        }
    }
}
