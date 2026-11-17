package com.irontrack.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ValidationTest {
    @Test
    fun namesAreSanitized() {
        assertEquals("Press banca", Validation.name("  Press\u0000 banca\n\t "))
        assertEquals(Validation.MAX_NAME_LENGTH, Validation.name("x".repeat(500)).length)
        assertEquals("", Validation.name("\n\r\t"))
    }

    @Test
    fun numbersAreClamped() {
        assertEquals(0, Validation.reps(-5))
        assertEquals(Validation.MAX_REPS, Validation.reps(1_000_000))
        assertEquals(0.0, Validation.weight(-1.0), 0.0)
        assertEquals(0.0, Validation.weight(Double.NaN), 0.0)
        assertEquals(0.0, Validation.weight(Double.POSITIVE_INFINITY), 0.0)
        assertEquals(Validation.MAX_WEIGHT_KG, Validation.weight(99_999.0), 0.0)
        assertEquals(62.5, Validation.weight(62.5), 0.0)
    }

    @Test
    fun daysKeepOnlyWeekdayBits() {
        assertEquals(0b101, Validation.days(0b101))
        assertEquals(0b111_1111, Validation.days(-1))
    }

    @Test
    fun bodyWeightIsRoundedAndClamped() {
        assertEquals(72.36, Validation.bodyWeight(72.364)!!, 0.0)
        assertEquals(Validation.MIN_BODY_WEIGHT_KG, Validation.bodyWeight(3.0)!!, 0.0)
        assertEquals(Validation.MAX_BODY_WEIGHT_KG, Validation.bodyWeight(9_999.0)!!, 0.0)
        assertEquals(null, Validation.bodyWeight(Double.NaN))
        assertEquals("TIME", Validation.type("TIME"))
        assertEquals("WEIGHT", Validation.type("'; DROP TABLE"))
    }

    @Test
    fun setValuesDependOnTheExerciseType() {
        assertEquals(Validation.MAX_REPS, Validation.reps(5_000, ExerciseType.WEIGHT))
        assertEquals(5_000, Validation.reps(5_000, ExerciseType.CARDIO))
        assertEquals(Validation.MAX_SECONDS, Validation.reps(99_999, ExerciseType.TIME))
        assertEquals(0.0, Validation.cardio(Double.NaN, Validation.MAX_SPEED_KMH), 0.0)
        assertEquals(Validation.MAX_INCLINE, Validation.cardio(99.0, Validation.MAX_INCLINE), 0.0)
        assertEquals(Validation.MAX_LEVEL, Validation.level(1_000))
        assertEquals("MACHINE", Validation.equipment("MACHINE"))
        assertEquals("", Validation.equipment("rocket"))
        assertEquals("Asiento 4\nRespaldo 2", Validation.machineSettings(" Asiento 4\r\nRespaldo 2\u0007 "))
        assertEquals(Validation.MAX_MACHINE_SETTINGS_LENGTH, Validation.machineSettings("x".repeat(1_000)).length)
    }

    @Test
    fun notesKeepLineBreaksButNoOtherControlCharacters() {
        assertEquals("línea 1\nlínea 2", Validation.note("  línea 1\r\nlínea 2\u0000\t "))
        assertEquals(Validation.MAX_NOTE_LENGTH, Validation.note("x".repeat(2_000)).length)
    }
}
