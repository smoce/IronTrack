package com.irontrack.app.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** An exercise in the user's catalog (e.g. "Bench press"). */
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscleGroup: String,
    val createdAt: Long = System.currentTimeMillis(),
    /** Routine days as a bitmask: bit 0 = Monday … bit 6 = Sunday (see WeekDays). */
    @ColumnInfo(defaultValue = "0") val days: Int = 0,
)

/** A session of one exercise on a given day. There is at most one per exercise and day. */
@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["exerciseId", "epochDay"], unique = true)],
)
data class ExerciseSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val exerciseId: Long,
    /** Day as LocalDate.toEpochDay(). */
    val epochDay: Long,
    /** Free-text note for the day ("shoulder hurt", "narrow grip"…). */
    @ColumnInfo(defaultValue = "''") val note: String = "",
)

/** A set: repetitions and weight (kg). */
@Entity(
    tableName = "sets",
    foreignKeys = [
        ForeignKey(
            entity = ExerciseSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class WorkSet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val position: Int,
    val reps: Int,
    val weight: Double,
    /** Ticked by the user once the set is actually performed. Only done sets count for progress and records. */
    @ColumnInfo(defaultValue = "0") val done: Boolean = false,
)

data class SessionWithSets(
    @Embedded val session: ExerciseSession,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val sets: List<WorkSet>,
)

data class ExerciseWithHistory(
    @Embedded val exercise: Exercise,
    @Relation(entity = ExerciseSession::class, parentColumn = "id", entityColumn = "exerciseId")
    val sessions: List<SessionWithSets>,
)
