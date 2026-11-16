package com.irontrack.app.data

import androidx.room.withTransaction
import com.irontrack.app.domain.Validation
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class GymRepository(private val db: GymDatabase) {

    private val dao = db.dao()

    val exercises: Flow<List<ExerciseWithHistory>> = dao.observeExercisesWithHistory()

    fun exercise(id: Long): Flow<ExerciseWithHistory?> = dao.observeExercise(id)

    /** Returns the new id, or null if the sanitized name is empty. */
    suspend fun addExercise(name: String, muscleGroup: String, days: Int): Long? {
        val clean = Validation.name(name).ifEmpty { return null }
        return dao.insertExercise(
            Exercise(name = clean, muscleGroup = Validation.name(muscleGroup), days = Validation.days(days)),
        )
    }

    suspend fun editExercise(exercise: Exercise, name: String, muscleGroup: String, days: Int) {
        val clean = Validation.name(name).ifEmpty { return }
        dao.updateExercise(
            exercise.copy(name = clean, muscleGroup = Validation.name(muscleGroup), days = Validation.days(days)),
        )
    }

    /** Makes [exerciseIds] exactly the set of exercises assigned to [day]. */
    suspend fun setDayExercises(all: List<Exercise>, day: java.time.DayOfWeek, exerciseIds: Set<Long>) {
        val changed = all.mapNotNull { ex ->
            val newDays = com.irontrack.app.domain.WeekDays.with(ex.days, day, ex.id in exerciseIds)
            if (newDays != ex.days) ex.copy(days = newDays) else null
        }
        if (changed.isNotEmpty()) dao.updateExercises(changed)
    }

    suspend fun deleteExercise(exercise: Exercise) = dao.deleteExercise(exercise)

    /**
     * Adds a set on the given day, pre-filling reps/weight: first from the same set
     * of the previous session, otherwise from the last set of that day.
     */
    suspend fun addSet(exerciseId: Long, day: LocalDate) {
        db.withTransaction {
            val epochDay = day.toEpochDay()
            val sessionId = dao.findSession(exerciseId, epochDay)?.id
                ?: dao.insertSession(ExerciseSession(exerciseId = exerciseId, epochDay = epochDay))
            val current = dao.setsForSession(sessionId)
            val previous = dao.previousSessionSets(exerciseId, epochDay)
            val template = previous.getOrNull(current.size) ?: current.lastOrNull() ?: previous.lastOrNull()
            dao.insertSet(
                WorkSet(
                    sessionId = sessionId,
                    position = (current.maxOfOrNull { it.position } ?: -1) + 1,
                    reps = template?.reps ?: DEFAULT_REPS,
                    weight = template?.weight ?: DEFAULT_WEIGHT,
                ),
            )
        }
    }

    /** Saves the day's note, creating the session if needed and dropping it when it ends up empty. */
    suspend fun setNote(exerciseId: Long, day: LocalDate, note: String) {
        val clean = Validation.note(note)
        db.withTransaction {
            val epochDay = day.toEpochDay()
            val session = dao.findSession(exerciseId, epochDay)
            when {
                session == null && clean.isEmpty() -> Unit
                session == null -> dao.insertSession(ExerciseSession(exerciseId = exerciseId, epochDay = epochDay, note = clean))
                else -> {
                    dao.updateNote(session.id, clean)
                    deleteSessionIfEmpty(session.id)
                }
            }
        }
    }

    suspend fun updateSet(set: WorkSet) =
        dao.updateSet(set.copy(reps = Validation.reps(set.reps), weight = Validation.weight(set.weight)))

    /** Deletes a set; if its session is left with no sets and no note, deletes the session too. */
    suspend fun removeSet(set: WorkSet) {
        db.withTransaction {
            dao.deleteSet(set)
            deleteSessionIfEmpty(set.sessionId)
        }
    }

    private suspend fun deleteSessionIfEmpty(sessionId: Long) {
        val session = dao.sessionById(sessionId) ?: return
        if (session.note.isBlank() && dao.countSets(sessionId) == 0) dao.deleteSessionById(sessionId)
    }

    /** The whole database as a backup JSON document. */
    suspend fun exportJson(): String = Backup.toJson(Backup.fromHistory(dao.allExercisesWithHistory()))

    /** Replaces ALL data with the backup's contents, atomically. */
    suspend fun replaceAll(exercises: List<BackupExercise>) {
        db.withTransaction {
            dao.deleteAllExercises()
            exercises.forEach { ex ->
                val exerciseId = dao.insertExercise(
                    Exercise(name = ex.name, muscleGroup = ex.muscleGroup, createdAt = ex.createdAt, days = ex.days),
                )
                ex.sessions.forEach { s ->
                    val sessionId = dao.insertSession(
                        ExerciseSession(exerciseId = exerciseId, epochDay = s.day.toEpochDay(), note = s.note),
                    )
                    s.sets.forEachIndexed { i, set ->
                        dao.insertSet(
                            WorkSet(sessionId = sessionId, position = i, reps = set.reps, weight = set.weight, done = set.done),
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val DEFAULT_REPS = 10
        const val DEFAULT_WEIGHT = 20.0
    }
}
