package com.irontrack.app.data

import com.irontrack.app.domain.Validation
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** An exercise with its full history, without database ids. This is what a backup file holds. */
data class BackupExercise(
    val name: String,
    val muscleGroup: String,
    val createdAt: Long,
    val days: Int,
    val sessions: List<BackupSession>,
)

data class BackupSession(val day: LocalDate, val note: String, val sets: List<BackupSet>)

data class BackupSet(val reps: Int, val weight: Double, val done: Boolean)

/** The backup file is not valid. The message is shown to the user. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * JSON backup format:
 * ```
 * { "format": "irontrack-backup", "version": 1, "exportedAt": "2026-11-16T19:00:00Z",
 *   "exercises": [ { "name", "muscleGroup", "createdAt", "days",
 *     "sessions": [ { "date": "2026-11-16", "note", "sets": [ { "reps", "weight", "done" } ] } ] } ] }
 * ```
 * Importing treats the file as untrusted: sizes are capped and every value goes through [Validation].
 */
object Backup {
    const val FORMAT = "irontrack-backup"
    const val VERSION = 1
    const val MAX_BYTES = 10 * 1024 * 1024
    const val MAX_EXERCISES = 1_000
    const val MAX_SESSIONS_PER_EXERCISE = 20_000
    const val MAX_SETS_PER_SESSION = 100

    fun fromHistory(items: List<ExerciseWithHistory>): List<BackupExercise> = items.map { item ->
        BackupExercise(
            name = item.exercise.name,
            muscleGroup = item.exercise.muscleGroup,
            createdAt = item.exercise.createdAt,
            days = item.exercise.days,
            sessions = item.sessions
                .sortedBy { it.session.epochDay }
                .map { s ->
                    BackupSession(
                        day = LocalDate.ofEpochDay(s.session.epochDay),
                        note = s.session.note,
                        sets = s.sets.sortedBy { it.position }.map { BackupSet(it.reps, it.weight, it.done) },
                    )
                },
        )
    }

    fun toJson(exercises: List<BackupExercise>, exportedAt: Instant = Instant.now()): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("exportedAt", exportedAt.toString())
        val list = JSONArray()
        exercises.forEach { ex ->
            val sessions = JSONArray()
            ex.sessions.forEach { s ->
                val sets = JSONArray()
                s.sets.forEach { set ->
                    sets.put(JSONObject().put("reps", set.reps).put("weight", set.weight).put("done", set.done))
                }
                sessions.put(JSONObject().put("date", s.day.toString()).put("note", s.note).put("sets", sets))
            }
            list.put(
                JSONObject()
                    .put("name", ex.name)
                    .put("muscleGroup", ex.muscleGroup)
                    .put("createdAt", ex.createdAt)
                    .put("days", ex.days)
                    .put("sessions", sessions),
            )
        }
        return root.put("exercises", list).toString(2)
    }

    /** Reads a backup file as UTF-8, refusing files larger than [MAX_BYTES]. */
    fun readCapped(input: InputStream): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
            if (out.size() > MAX_BYTES) throw BackupException("El archivo es demasiado grande.")
        }
        return out.toByteArray().decodeToString()
    }

    /** Parses and sanitizes a backup. Throws [BackupException] if the file is not a valid backup. */
    fun fromJson(text: String): List<BackupExercise> {
        if (text.length > MAX_BYTES) throw BackupException("El archivo es demasiado grande.")
        try {
            val root = JSONObject(text)
            if (root.optString("format") != FORMAT) throw BackupException("No es una copia de IronTrack.")
            val version = root.optInt("version", -1)
            if (version !in 1..VERSION) {
                throw BackupException("Esta copia es de una versión más nueva de IronTrack. Actualiza la app.")
            }
            val list = root.getJSONArray("exercises")
            if (list.length() > MAX_EXERCISES) throw BackupException("La copia tiene demasiados ejercicios.")
            return (0 until list.length()).mapNotNull { i -> parseExercise(list.getJSONObject(i)) }
        } catch (e: JSONException) {
            throw BackupException("El archivo está dañado o no es una copia de IronTrack.", e)
        } catch (e: DateTimeParseException) {
            throw BackupException("La copia contiene una fecha no válida.", e)
        }
    }

    /** Returns null (skips the exercise) if its name is empty after sanitizing. */
    private fun parseExercise(o: JSONObject): BackupExercise? {
        val name = Validation.name(o.getString("name")).ifEmpty { return null }
        val sessionsJson = o.optJSONArray("sessions") ?: JSONArray()
        if (sessionsJson.length() > MAX_SESSIONS_PER_EXERCISE) {
            throw BackupException("La copia tiene demasiadas sesiones en «$name».")
        }
        val sessions = (0 until sessionsJson.length())
            .map { parseSession(sessionsJson.getJSONObject(it), name) }
            .distinctBy { it.day } // the database allows one session per exercise and day
        return BackupExercise(
            name = name,
            muscleGroup = Validation.name(o.optString("muscleGroup")),
            createdAt = o.optLong("createdAt", 0L).coerceAtLeast(0L),
            days = Validation.days(o.optInt("days", 0)),
            sessions = sessions,
        )
    }

    private fun parseSession(o: JSONObject, exerciseName: String): BackupSession {
        val setsJson = o.optJSONArray("sets") ?: JSONArray()
        if (setsJson.length() > MAX_SETS_PER_SESSION) {
            throw BackupException("La copia tiene demasiadas series en «$exerciseName».")
        }
        val sets = (0 until setsJson.length()).map { i ->
            val s = setsJson.getJSONObject(i)
            BackupSet(
                reps = Validation.reps(s.getInt("reps")),
                weight = Validation.weight(s.getDouble("weight")),
                done = s.optBoolean("done", true),
            )
        }
        return BackupSession(
            day = LocalDate.parse(o.getString("date")),
            note = Validation.note(o.optString("note")),
            sets = sets,
        )
    }
}
