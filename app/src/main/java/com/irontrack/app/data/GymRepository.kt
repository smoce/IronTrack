package com.irontrack.app.data

import androidx.room.withTransaction
import com.irontrack.app.domain.Equipment
import com.irontrack.app.domain.ExerciseType
import com.irontrack.app.domain.Validation
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class GymRepository(private val db: GymDatabase) {

    private val dao = db.dao()

    val exercises: Flow<List<ExerciseWithHistory>> = dao.observeExercisesWithHistory()

    fun exercise(id: Long): Flow<ExerciseWithHistory?> = dao.observeExercise(id)

    val bodyWeights: Flow<List<BodyWeight>> = dao.observeBodyWeights()

    /** Returns the new id, or null if the sanitized name is empty. */
    suspend fun addExercise(name: String, muscleGroup: String, days: Int, type: ExerciseType, equipment: Equipment?): Long? {
        val clean = Validation.name(name).ifEmpty { return null }
        return db.withTransaction {
            dao.insertExercise(
                Exercise(
                    name = clean,
                    muscleGroup = Validation.name(muscleGroup),
                    days = Validation.days(days),
                    type = type.name,
                    equipment = equipment?.name.orEmpty(),
                    position = dao.nextPosition(),
                ),
            )
        }
    }

    suspend fun editExercise(
        exercise: Exercise,
        name: String,
        muscleGroup: String,
        days: Int,
        type: ExerciseType,
        equipment: Equipment?,
    ) {
        val clean = Validation.name(name).ifEmpty { return }
        dao.updateExercise(
            exercise.copy(
                name = clean,
                muscleGroup = Validation.name(muscleGroup),
                days = Validation.days(days),
                type = type.name,
                equipment = equipment?.name.orEmpty(),
            ),
        )
    }

    suspend fun setMachineSettings(exerciseId: Long, text: String) =
        dao.setMachineSettings(exerciseId, Validation.machineSettings(text))

    /**
     * Puts [orderedIds] (e.g. one day's exercises) in that order. They reuse the positions they
     * already had, so the order of exercises that are not in the list does not change.
     */
    suspend fun reorder(all: List<Exercise>, orderedIds: List<Long>) {
        val byId = all.associateBy { it.id }
        val moving = orderedIds.mapNotNull { byId[it] }
        val slots = moving.map { it.position }.sorted()
        db.withTransaction {
            moving.forEachIndexed { i, ex -> if (ex.position != slots[i]) dao.setPosition(ex.id, slots[i]) }
        }
    }

    /**
     * Renumbers the routine days so they have no gaps (weekdays Monday, Wednesday and Friday,
     * carried over as days 1, 3 and 5, become days 1, 2 and 3). Returns how many days are used.
     */
    suspend fun compactRoutineDays(): Int = db.withTransaction {
        val all = dao.exercisesOnce()
        val compaction = com.irontrack.app.domain.RoutineDays.compaction(all.map { it.days })
        val changed = all.mapNotNull { ex ->
            val days = com.irontrack.app.domain.RoutineDays.remap(ex.days, compaction)
            if (days != ex.days) ex.copy(days = days) else null
        }
        if (changed.isNotEmpty()) dao.updateExercises(changed)
        compaction.size
    }

    /** Makes [exerciseIds] exactly the set of exercises assigned to [day]. */
    suspend fun setDayExercises(all: List<Exercise>, day: Int, exerciseIds: Set<Long>) {
        val changed = all.mapNotNull { ex ->
            val newDays = com.irontrack.app.domain.RoutineDays.with(ex.days, day, ex.id in exerciseIds)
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
            val type = ExerciseType.of(dao.exerciseById(exerciseId)?.type)
            dao.insertSet(
                WorkSet(
                    sessionId = sessionId,
                    position = (current.maxOfOrNull { it.position } ?: -1) + 1,
                    reps = template?.reps ?: type.defaultReps,
                    weight = template?.weight ?: type.defaultWeight,
                    distance = template?.distance ?: 0.0,
                    speed = template?.speed ?: 0.0,
                    incline = template?.incline ?: 0.0,
                    level = template?.level ?: 0,
                ),
            )
        }
    }

    /**
     * Appends every set of the previous session to [day], as pending (not done) sets, so a
     * routine can be repeated with one tap. Returns how many sets were copied.
     */
    suspend fun copyPreviousSession(exerciseId: Long, day: LocalDate): Int = db.withTransaction {
        val epochDay = day.toEpochDay()
        val previous = dao.previousSessionSets(exerciseId, epochDay)
        if (previous.isEmpty()) return@withTransaction 0
        val sessionId = dao.findSession(exerciseId, epochDay)?.id
            ?: dao.insertSession(ExerciseSession(exerciseId = exerciseId, epochDay = epochDay))
        var position = (dao.setsForSession(sessionId).maxOfOrNull { it.position } ?: -1) + 1
        previous.forEach { set ->
            dao.insertSet(set.copy(id = 0, sessionId = sessionId, position = position++, done = false))
        }
        previous.size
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

    suspend fun updateSet(set: WorkSet) {
        val type = ExerciseType.of(dao.typeForSession(set.sessionId))
        dao.updateSet(
            set.copy(
                reps = Validation.reps(set.reps, type),
                weight = Validation.weight(set.weight),
                distance = Validation.cardio(set.distance, Validation.MAX_DISTANCE_KM),
                speed = Validation.cardio(set.speed, Validation.MAX_SPEED_KMH),
                incline = Validation.cardio(set.incline, Validation.MAX_INCLINE),
                level = Validation.level(set.level),
            ),
        )
    }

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

    /** Saves the body weight of [day] (one entry per day). Out-of-range values are clamped. */
    suspend fun setBodyWeight(day: LocalDate, kg: Double) {
        val clean = Validation.bodyWeight(kg) ?: return
        dao.setBodyWeight(day.toEpochDay(), clean)
    }

    suspend fun deleteBodyWeight(day: LocalDate) = dao.deleteBodyWeight(day.toEpochDay())

    /** The whole database as a backup JSON document. */
    suspend fun exportJson(): String = Backup.toJson(
        BackupData(Backup.fromHistory(dao.allExercisesWithHistory()), Backup.fromBodyWeights(dao.allBodyWeights())),
    )

    /** Replaces ALL data with the backup's contents, atomically. */
    suspend fun replaceAll(data: BackupData) {
        db.withTransaction {
            dao.deleteAllExercises()
            dao.deleteAllBodyWeights()
            data.bodyWeights.forEach { dao.setBodyWeight(it.day.toEpochDay(), it.kg) }
            data.exercises.forEachIndexed { index, ex ->
                val exerciseId = dao.insertExercise(
                    Exercise(
                        name = ex.name,
                        muscleGroup = ex.muscleGroup,
                        createdAt = ex.createdAt,
                        days = ex.days,
                        type = ex.type,
                        equipment = ex.equipment,
                        position = index, // the backup lists exercises in routine order
                        machineSettings = ex.machineSettings,
                    ),
                )
                ex.sessions.forEach { s ->
                    val sessionId = dao.insertSession(
                        ExerciseSession(exerciseId = exerciseId, epochDay = s.day.toEpochDay(), note = s.note),
                    )
                    s.sets.forEachIndexed { i, set ->
                        dao.insertSet(
                            WorkSet(
                                sessionId = sessionId,
                                position = i,
                                reps = set.reps,
                                weight = set.weight,
                                done = set.done,
                                distance = set.distance,
                                speed = set.speed,
                                incline = set.incline,
                                level = set.level,
                            ),
                        )
                    }
                }
            }
        }
    }

}
