package com.irontrack.app.data

import com.irontrack.app.domain.ExerciseType
import com.irontrack.app.domain.JsonGuard
import com.irontrack.app.domain.Validation
import com.irontrack.app.domain.tr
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
    /** ExerciseType name. Missing in older backups, which only had weight exercises. */
    val type: String = "WEIGHT",
    /** Equipment name or "". */
    val equipment: String = "",
    val machineSettings: String = "",
)

data class BackupSession(val day: LocalDate, val note: String, val sets: List<BackupSet>)

data class BackupSet(
    val reps: Int,
    val weight: Double,
    val done: Boolean,
    val distance: Double = 0.0,
    val speed: Double = 0.0,
    val incline: Double = 0.0,
    val level: Int = 0,
)

data class BackupBodyWeight(val day: LocalDate, val kg: Double)

/** Everything a backup file holds. */
data class BackupData(val exercises: List<BackupExercise>, val bodyWeights: List<BackupBodyWeight> = emptyList())

/** The backup file is not valid. The message is shown to the user. */
class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * JSON backup format:
 * ```
 * { "format": "irontrack-backup", "version": 1, "exportedAt": "2026-11-16T19:00:00Z",
 *   "exercises": [ { "name", "muscleGroup", "createdAt", "days", "type", "equipment", "machineSettings",
 *     "sessions": [ { "date": "2026-11-16", "note",
 *       "sets": [ { "reps", "weight", "done", "distance", "speed", "incline", "level" } ] } ] } ],
 *   "bodyWeights": [ { "date": "2026-11-16", "kg": 75.2 } ] }
 * ```
 * Exercises are listed in routine order. Fields added after the first version are optional
 * ("type", "bodyWeights", "equipment", "machineSettings" and the cardio set fields), so the version is still 1 and
 * older backups import fine. Importing treats the file as untrusted: sizes are capped and every value goes through [Validation].
 */
object Backup {
    const val FORMAT = "irontrack-backup"
    const val VERSION = 1
    const val MAX_BYTES = 10 * 1024 * 1024
    const val MAX_EXERCISES = 1_000
    const val MAX_SESSIONS_PER_EXERCISE = 20_000
    const val MAX_SETS_PER_SESSION = 100
    const val MAX_BODY_WEIGHTS = 20_000

    fun fromHistory(items: List<ExerciseWithHistory>): List<BackupExercise> = items.map { item ->
        BackupExercise(
            name = item.exercise.name,
            muscleGroup = item.exercise.muscleGroup,
            createdAt = item.exercise.createdAt,
            days = item.exercise.days,
            type = item.exercise.type,
            equipment = item.exercise.equipment,
            machineSettings = item.exercise.machineSettings,
            sessions = item.sessions
                .sortedBy { it.session.epochDay }
                .map { s ->
                    BackupSession(
                        day = LocalDate.ofEpochDay(s.session.epochDay),
                        note = s.session.note,
                        sets = s.sets.sortedBy { it.position }.map {
                            BackupSet(it.reps, it.weight, it.done, it.distance, it.speed, it.incline, it.level)
                        },
                    )
                },
        )
    }

    fun fromBodyWeights(entries: List<BodyWeight>): List<BackupBodyWeight> =
        entries.sortedBy { it.epochDay }.map { BackupBodyWeight(LocalDate.ofEpochDay(it.epochDay), it.kg) }

    fun toJson(data: BackupData, exportedAt: Instant = Instant.now()): String {
        val exercises = data.exercises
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
                    val o = JSONObject().put("reps", set.reps).put("weight", set.weight).put("done", set.done)
                    // Cardio fields only when used, to keep strength sets compact.
                    if (set.distance > 0) o.put("distance", set.distance)
                    if (set.speed > 0) o.put("speed", set.speed)
                    if (set.incline > 0) o.put("incline", set.incline)
                    if (set.level > 0) o.put("level", set.level)
                    sets.put(o)
                }
                sessions.put(JSONObject().put("date", s.day.toString()).put("note", s.note).put("sets", sets))
            }
            list.put(
                JSONObject()
                    .put("name", ex.name)
                    .put("muscleGroup", ex.muscleGroup)
                    .put("createdAt", ex.createdAt)
                    .put("days", ex.days)
                    .put("type", ex.type)
                    .put("equipment", ex.equipment)
                    .put("machineSettings", ex.machineSettings)
                    .put("sessions", sessions),
            )
        }
        val weights = JSONArray()
        data.bodyWeights.forEach { weights.put(JSONObject().put("date", it.day.toString()).put("kg", it.kg)) }
        return root.put("exercises", list).put("bodyWeights", weights).toString(2)
    }

    /** Reads a backup file as UTF-8, refusing files larger than [MAX_BYTES]. */
    fun readCapped(input: InputStream): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
            if (out.size() > MAX_BYTES) throw BackupException(tr("El archivo es demasiado grande."))
        }
        return out.toByteArray().decodeToString()
    }

    /** Parses and sanitizes a backup. Throws [BackupException] if the file is not a valid backup. */
    fun fromJson(text: String): BackupData {
        if (text.length > MAX_BYTES) throw BackupException(tr("El archivo es demasiado grande."))
        // Android's org.json recurses without limit: a deeply nested file would crash the app.
        if (!JsonGuard.isSafe(text)) throw BackupException(tr("El archivo está dañado o no es una copia de IronTrack."))
        try {
            val root = JSONObject(text)
            if (root.optString("format") != FORMAT) throw BackupException(tr("No es una copia de IronTrack."))
            val version = root.optInt("version", -1)
            if (version !in 1..VERSION) {
                throw BackupException(tr("Esta copia es de una versión más nueva de IronTrack. Actualiza la app."))
            }
            val list = root.getJSONArray("exercises")
            if (list.length() > MAX_EXERCISES) throw BackupException(tr("La copia tiene demasiados ejercicios."))
            val exercises = (0 until list.length()).mapNotNull { i -> parseExercise(list.getJSONObject(i)) }
            val weightsJson = root.optJSONArray("bodyWeights") ?: JSONArray()
            if (weightsJson.length() > MAX_BODY_WEIGHTS) throw BackupException(tr("La copia tiene demasiados registros de peso."))
            val bodyWeights = (0 until weightsJson.length())
                .mapNotNull { i ->
                    val o = weightsJson.getJSONObject(i)
                    Validation.bodyWeight(o.getDouble("kg"))?.let { BackupBodyWeight(LocalDate.parse(o.getString("date")), it) }
                }
                .distinctBy { it.day }
            return BackupData(exercises, bodyWeights)
        } catch (e: JSONException) {
            throw BackupException(tr("El archivo está dañado o no es una copia de IronTrack."), e)
        } catch (e: DateTimeParseException) {
            throw BackupException(tr("La copia contiene una fecha no válida."), e)
        } catch (e: StackOverflowError) {
            // Second line of defence behind JsonGuard: never crash on a hostile file.
            throw BackupException(tr("El archivo está dañado o no es una copia de IronTrack."), e)
        }
    }

    /** Returns null (skips the exercise) if its name is empty after sanitizing. */
    private fun parseExercise(o: JSONObject): BackupExercise? {
        val name = Validation.name(o.getString("name")).ifEmpty { return null }
        val sessionsJson = o.optJSONArray("sessions") ?: JSONArray()
        if (sessionsJson.length() > MAX_SESSIONS_PER_EXERCISE) {
            throw BackupException(tr("La copia tiene demasiadas sesiones en «%s».", name))
        }
        val type = Validation.type(o.optString("type"))
        val sessions = (0 until sessionsJson.length())
            .map { parseSession(sessionsJson.getJSONObject(it), name, ExerciseType.of(type)) }
            .distinctBy { it.day } // the database allows one session per exercise and day
        return BackupExercise(
            name = name,
            muscleGroup = Validation.name(o.optString("muscleGroup")),
            createdAt = o.optLong("createdAt", 0L).coerceAtLeast(0L),
            days = Validation.days(o.optInt("days", 0)),
            sessions = sessions,
            type = type,
            equipment = Validation.equipment(o.optString("equipment")),
            machineSettings = Validation.machineSettings(o.optString("machineSettings")),
        )
    }

    private fun parseSession(o: JSONObject, exerciseName: String, type: ExerciseType): BackupSession {
        val setsJson = o.optJSONArray("sets") ?: JSONArray()
        if (setsJson.length() > MAX_SETS_PER_SESSION) {
            throw BackupException(tr("La copia tiene demasiadas series en «%s».", exerciseName))
        }
        val sets = (0 until setsJson.length()).map { i ->
            val s = setsJson.getJSONObject(i)
            BackupSet(
                // Reps, or seconds for timed and cardio exercises (larger limit).
                reps = Validation.reps(s.getInt("reps"), type),
                weight = Validation.weight(s.getDouble("weight")),
                done = s.optBoolean("done", true),
                distance = Validation.cardio(s.optDouble("distance", 0.0), Validation.MAX_DISTANCE_KM),
                speed = Validation.cardio(s.optDouble("speed", 0.0), Validation.MAX_SPEED_KMH),
                incline = Validation.cardio(s.optDouble("incline", 0.0), Validation.MAX_INCLINE),
                level = Validation.level(s.optInt("level", 0)),
            )
        }
        return BackupSession(
            day = LocalDate.parse(o.getString("date")),
            note = Validation.note(o.optString("note")),
            sets = sets,
        )
    }
}
