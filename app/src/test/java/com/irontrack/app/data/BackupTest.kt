package com.irontrack.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.Instant
import java.time.LocalDate

class BackupTest {

    private val sample = listOf(
        BackupExercise(
            name = "Press banca",
            muscleGroup = "Pecho",
            createdAt = 1_700_000_000_000,
            days = 0b0000101,
            sessions = listOf(
                BackupSession(
                    LocalDate.of(2026, 11, 9),
                    "Agarre estrecho\nbien",
                    listOf(BackupSet(10, 60.0, true), BackupSet(8, 62.5, false)),
                ),
                BackupSession(LocalDate.of(2026, 11, 16), "", listOf(BackupSet(8, 65.0, true))),
            ),
        ),
        BackupExercise("Dominadas", "Espalda", 0, 0, emptyList(), type = "BODYWEIGHT", equipment = "OTHER"),
        BackupExercise(
            "Prensa", "Pierna anterior", 0, 0, emptyList(), type = "WEIGHT", equipment = "MACHINE",
            machineSettings = "Asiento 4\nRespaldo 2",
        ),
        BackupExercise(
            "Cinta", "Cardio", 0, 0b1,
            listOf(BackupSession(LocalDate.of(2026, 11, 10), "", listOf(BackupSet(1_800, 0.0, true, 4.2, 10.5, 2.0, 0)))),
            type = "CARDIO", equipment = "TREADMILL",
        ),
    )
    private val weights = listOf(BackupBodyWeight(LocalDate.of(2026, 11, 9), 75.4), BackupBodyWeight(LocalDate.of(2026, 11, 16), 74.9))

    @Test
    fun roundTripsAllData() {
        val data = BackupData(sample, weights)
        val json = Backup.toJson(data, Instant.parse("2026-11-16T19:00:00Z"))
        assertTrue(json.contains("\"format\": \"irontrack-backup\""))
        assertEquals(data, Backup.fromJson(json))
    }

    @Test
    fun fromHistoryOrdersSessionsAndSets() {
        val history = ExerciseWithHistory(
            Exercise(id = 1, name = "Remo", muscleGroup = "Espalda", createdAt = 5, days = 1),
            listOf(
                SessionWithSets(
                    ExerciseSession(id = 2, exerciseId = 1, epochDay = 20_010, note = "b"),
                    listOf(WorkSet(1, 2, 1, 5, 50.0, true), WorkSet(2, 2, 0, 6, 40.0, false)),
                ),
                SessionWithSets(ExerciseSession(id = 1, exerciseId = 1, epochDay = 20_000), emptyList()),
            ),
        )
        val ex = Backup.fromHistory(listOf(history)).single()
        assertEquals(listOf(20_000L, 20_010L), ex.sessions.map { it.day.toEpochDay() })
        assertEquals(listOf(BackupSet(6, 40.0, false), BackupSet(5, 50.0, true)), ex.sessions[1].sets)
    }

    @Test
    fun sanitizesUntrustedValues() {
        val json = """
            {"format":"irontrack-backup","version":1,"exercises":[
              {"name":"  Sentadilla\u0000  ","muscleGroup":"Piernas","createdAt":-5,"days":1023,"sessions":[
                {"date":"2026-11-09","note":"ok\u001b","sets":[{"reps":5000,"weight":-3},{"reps":5,"weight":"NaN"}]},
                {"date":"2026-11-09","sets":[]}
              ]},
              {"name":"   ","sessions":[]}
            ]}
        """.trimIndent()
        val ex = Backup.fromJson(json).exercises.single() // the blank-named exercise is skipped
        assertEquals("Sentadilla", ex.name)
        assertEquals(0L, ex.createdAt)
        assertEquals(0b111_1111, ex.days)
        assertEquals("WEIGHT", ex.type) // missing type = weight exercise
        assertEquals(1, ex.sessions.size) // duplicate day dropped
        assertEquals("ok", ex.sessions[0].note)
        assertEquals(listOf(BackupSet(999, 0.0, true), BackupSet(5, 0.0, true)), ex.sessions[0].sets)
    }

    @Test
    fun readsOlderBackupsAndSanitizesBodyWeights() {
        val json = """
            {"format":"irontrack-backup","version":1,"exercises":[{"name":"Plancha","type":"HACK","sessions":[]}],
             "bodyWeights":[{"date":"2026-11-09","kg":5},{"date":"2026-11-09","kg":80},{"date":"2026-11-10","kg":72.36}]}
        """.trimIndent()
        val data = Backup.fromJson(json)
        assertEquals("WEIGHT", data.exercises.single().type) // unknown type falls back to weight
        assertEquals("", data.exercises.single().equipment) // optional field missing
        // Clamped to the minimum, one entry per day, rounded to 0.1 kg.
        assertEquals(
            listOf(BackupBodyWeight(LocalDate.of(2026, 11, 9), 20.0), BackupBodyWeight(LocalDate.of(2026, 11, 10), 72.36)),
            data.bodyWeights,
        )
        // A backup made before body weights existed.
        val old = """{"format":"irontrack-backup","version":1,"exercises":[]}"""
        assertEquals(BackupData(emptyList()), Backup.fromJson(old))
    }

    @Test
    fun rejectsInvalidFiles() {
        listOf(
            "",
            "not json",
            """{"format":"other","version":1,"exercises":[]}""",
            """{"format":"irontrack-backup","version":99,"exercises":[]}""",
            """{"format":"irontrack-backup","version":1}""",
            """{"format":"irontrack-backup","version":1,"exercises":[{"name":"A","sessions":[{"date":"2026-13-45","sets":[]}]}]}""",
        ).forEach { text ->
            assertThrows(text, BackupException::class.java) { Backup.fromJson(text) }
        }
    }

    @Test
    fun rejectsTooManySets() {
        val sets = (0..Backup.MAX_SETS_PER_SESSION).joinToString(",") { """{"reps":1,"weight":1}""" }
        val json = """{"format":"irontrack-backup","version":1,"exercises":[{"name":"A","sessions":[{"date":"2026-11-09","sets":[$sets]}]}]}"""
        assertThrows(BackupException::class.java) { Backup.fromJson(json) }
    }

    @Test
    fun readCappedRefusesHugeFiles() {
        assertEquals("hola", Backup.readCapped(ByteArrayInputStream("hola".toByteArray())))
        val huge = ByteArrayInputStream(ByteArray(Backup.MAX_BYTES + 1))
        assertThrows(BackupException::class.java) { Backup.readCapped(huge) }
    }
}
