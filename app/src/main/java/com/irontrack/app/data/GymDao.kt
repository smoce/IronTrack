package com.irontrack.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GymDao {

    @Transaction
    @Query("SELECT * FROM exercises ORDER BY position, name COLLATE NOCASE")
    fun observeExercisesWithHistory(): Flow<List<ExerciseWithHistory>>

    @Transaction
    @Query("SELECT * FROM exercises WHERE id = :id")
    fun observeExercise(id: Long): Flow<ExerciseWithHistory?>

    @Query("SELECT * FROM exercises WHERE id = :id")
    suspend fun exerciseById(id: Long): Exercise?

    @Insert
    suspend fun insertExercise(exercise: Exercise): Long

    /** Position for a new exercise: after all the others. */
    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM exercises")
    suspend fun nextPosition(): Int

    @Query("UPDATE exercises SET position = :position WHERE id = :id")
    suspend fun setPosition(id: Long, position: Int)

    @Query("UPDATE exercises SET machineSettings = :text WHERE id = :id")
    suspend fun setMachineSettings(id: Long, text: String)

    /** Type of the exercise a session belongs to. */
    @Query("SELECT e.type FROM exercises e JOIN sessions s ON s.exerciseId = e.id WHERE s.id = :sessionId")
    suspend fun typeForSession(sessionId: Long): String?

    @Update
    suspend fun updateExercise(exercise: Exercise)

    @Update
    suspend fun updateExercises(exercises: List<Exercise>)

    @Query("SELECT * FROM exercises")
    suspend fun exercisesOnce(): List<Exercise>

    @Delete
    suspend fun deleteExercise(exercise: Exercise)

    @Query("SELECT * FROM sessions WHERE exerciseId = :exerciseId AND epochDay = :epochDay LIMIT 1")
    suspend fun findSession(exerciseId: Long, epochDay: Long): ExerciseSession?

    @Insert
    suspend fun insertSession(session: ExerciseSession): Long

    @Query("UPDATE sessions SET note = :note WHERE id = :sessionId")
    suspend fun updateNote(sessionId: Long, note: String)

    @Query("SELECT * FROM sessions WHERE id = :sessionId")
    suspend fun sessionById(sessionId: Long): ExerciseSession?

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("SELECT * FROM sets WHERE sessionId = :sessionId ORDER BY position")
    suspend fun setsForSession(sessionId: Long): List<WorkSet>

    /** Sets of the most recent non-empty session before the given day. */
    @Query(
        """
        SELECT * FROM sets WHERE sessionId = (
            SELECT s.id FROM sessions s
            WHERE s.exerciseId = :exerciseId AND s.epochDay < :epochDay
              AND EXISTS (SELECT 1 FROM sets w WHERE w.sessionId = s.id)
            ORDER BY s.epochDay DESC LIMIT 1
        ) ORDER BY position
        """,
    )
    suspend fun previousSessionSets(exerciseId: Long, epochDay: Long): List<WorkSet>

    @Query("SELECT COUNT(*) FROM sets WHERE sessionId = :sessionId")
    suspend fun countSets(sessionId: Long): Int

    @Insert
    suspend fun insertSet(set: WorkSet): Long

    @Update
    suspend fun updateSet(set: WorkSet)

    @Delete
    suspend fun deleteSet(set: WorkSet)

    /** Deletes everything; sessions and sets go with their exercises (ON DELETE CASCADE). */
    @Query("DELETE FROM exercises")
    suspend fun deleteAllExercises()

    @Transaction
    @Query("SELECT * FROM exercises ORDER BY position, name COLLATE NOCASE")
    suspend fun allExercisesWithHistory(): List<ExerciseWithHistory>

    // --- Body weight ---

    @Query("SELECT * FROM body_weights ORDER BY epochDay")
    fun observeBodyWeights(): Flow<List<BodyWeight>>

    @Query("SELECT * FROM body_weights ORDER BY epochDay")
    suspend fun allBodyWeights(): List<BodyWeight>

    /** Saves the weight of a day, replacing that day's previous entry. */
    @Query("INSERT OR REPLACE INTO body_weights (epochDay, kg) VALUES (:epochDay, :kg)")
    suspend fun setBodyWeight(epochDay: Long, kg: Double)

    @Query("DELETE FROM body_weights WHERE epochDay = :epochDay")
    suspend fun deleteBodyWeight(epochDay: Long)

    @Query("DELETE FROM body_weights")
    suspend fun deleteAllBodyWeights()
}
