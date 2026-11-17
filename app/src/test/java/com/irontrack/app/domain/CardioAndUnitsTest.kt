package com.irontrack.app.domain

import com.irontrack.app.data.ExerciseSession
import com.irontrack.app.data.SessionWithSets
import com.irontrack.app.data.WorkSet
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Cardio exercises, equipment, kg/lb display and the "what's new" rules. */
class CardioAndUnitsTest {

    private val monday = LocalDate.of(2026, 11, 9)

    @After
    fun resetUnit() {
        Units.weight = WeightUnit.KG
    }

    private fun cardio(date: LocalDate, id: Long, vararg sets: WorkSet) =
        SessionWithSets(ExerciseSession(id = id, exerciseId = 1, epochDay = date.toEpochDay()), sets.map { it.copy(sessionId = id) })

    private fun run(minutes: Int, km: Double, speed: Double = 0.0, incline: Double = 0.0, level: Int = 0) =
        WorkSet(sessionId = 0, position = 0, reps = minutes * 60, weight = 0.0, done = true, distance = km, speed = speed, incline = incline, level = level)

    @Test
    fun cardioSetsShowOnlyTheFieldsUsed() {
        assertEquals("20:00 min · 10,5 km/h · 2 % · 3,5 km", ExerciseType.CARDIO.formatSet(run(20, 3.5, speed = 10.5, incline = 2.0)))
        assertEquals("1 h 05 min · nivel 8", ExerciseType.CARDIO.formatSet(run(65, 0.0, level = 8)))
    }

    @Test
    fun cardioProgressAndRecordsUseTimeAndDistance() {
        val sessions = listOf(
            cardio(monday, 1, run(20, 3.0)),
            cardio(monday.plusDays(2), 2, run(15, 2.5), run(10, 1.8)),
        )
        val week = Progress.weekly(sessions).single()
        assertEquals(45 * 60, week.totalReps)
        assertEquals(7.3, Metric.DISTANCE.of(week), 0.001)
        assertEquals(listOf(Metric.REPS, Metric.DISTANCE), ExerciseType.CARDIO.metrics)
        assertEquals("Tiempo total", Metric.REPS.label(ExerciseType.CARDIO))

        val records = Records.all(sessions, ExerciseType.CARDIO).associateBy { it.type }
        assertEquals(25.0 * 60, records.getValue(RecordType.SESSION_TIME).value, 0.0)
        assertEquals(4.3, records.getValue(RecordType.DISTANCE).value, 0.001)
        assertEquals(
            setOf(RecordType.SESSION_TIME, RecordType.DISTANCE),
            Records.beatenOn(sessions, monday.plusDays(2), ExerciseType.CARDIO).map { it.type }.toSet(),
        )
    }

    @Test
    fun equipmentGroupsAndFields() {
        assertTrue(Equipment.MACHINE.hasMachineSettings && Equipment.CABLE.hasMachineSettings)
        assertFalse(Equipment.BARBELL.hasMachineSettings)
        assertEquals(listOf(CardioField.SPEED, CardioField.INCLINE, CardioField.DISTANCE), Equipment.TREADMILL.cardioFields)
        assertTrue(Equipment.cardioMachines.all { it.cardio } && Equipment.strength.none { it.cardio })
        assertNull(Equipment.of(""))
    }

    @Test
    fun weightsFollowTheChosenUnit() {
        assertEquals("62,5 kg", Fmt.weight(62.5))
        assertEquals("8 × 20 kg", ExerciseType.WEIGHT.formatSet(8, 20.0))
        Units.weight = WeightUnit.LB
        assertEquals("100 lb", Fmt.weight(Units.fromDisplay(100.0)))
        assertEquals("8 × 44,09 lb", ExerciseType.WEIGHT.formatSet(8, 20.0))
        assertEquals("+5,51 lb", Fmt.signedValue(2.5, "kg"))
        assertEquals("155 lb", Fmt.bodyWeight(Units.fromDisplay(155.0)))
        // Reps and times are not affected.
        assertEquals("1:30 min", Fmt.value(90.0, "s"))
        assertEquals("12 reps", Fmt.value(12.0, "reps"))
    }

    @Test
    fun whatsNewShowsOnceAfterAnUpdateOnly() {
        assertTrue(WhatsNew.shouldShow(lastSeen = 7, current = 8, freshInstall = false, hasNotes = true))
        assertTrue(WhatsNew.shouldShow(lastSeen = 0, current = 8, freshInstall = false, hasNotes = true)) // updated from a version without it
        assertFalse(WhatsNew.shouldShow(lastSeen = 8, current = 8, freshInstall = false, hasNotes = true)) // already seen
        assertFalse(WhatsNew.shouldShow(lastSeen = 0, current = 8, freshInstall = true, hasNotes = true)) // new install
        assertFalse(WhatsNew.shouldShow(lastSeen = 7, current = 8, freshInstall = false, hasNotes = false)) // local build
        assertEquals("- Cardio\n- Ajustes", WhatsNew.clean("- Cardio\r\n\n\u0007- Ajustes\n"))
        assertNull(WhatsNew.clean("  \n "))
    }
}
