package com.irontrack.app.domain

import com.irontrack.app.data.WorkSet

/**
 * How an exercise's sets are measured. Stored by name in Exercise.type.
 * - WEIGHT: reps × kg (bench press).
 * - BODYWEIGHT: reps, plus optional added weight in kg (pull-ups, dips).
 * - TIME: seconds, stored in the set's reps field (plank).
 * - CARDIO: minutes (stored as seconds in reps) on a cardio machine, plus the machine's
 *   settings (speed, incline, level, distance) in the set's extra columns.
 */
enum class ExerciseType(private val es: String) {
    WEIGHT("Peso"),
    BODYWEIGHT("Peso corporal"),
    TIME("Tiempo"),
    CARDIO("Cardio"),
    ;

    val label: String get() = tr(es)

    /** True when the set's reps field holds seconds. */
    val isTimed: Boolean get() = this == TIME || this == CARDIO

    /** Metrics that make sense for this type, the first one being the headline metric. */
    val metrics: List<Metric>
        get() = when (this) {
            WEIGHT -> listOf(Metric.MAX_WEIGHT, Metric.ONE_RM, Metric.VOLUME, Metric.REPS)
            BODYWEIGHT -> listOf(Metric.BEST_SET, Metric.REPS, Metric.MAX_WEIGHT)
            TIME -> listOf(Metric.BEST_SET, Metric.REPS)
            CARDIO -> listOf(Metric.REPS, Metric.DISTANCE)
        }

    val primaryMetric: Metric get() = metrics.first()

    /** Personal records tracked for this type. */
    val records: List<RecordType>
        get() = when (this) {
            WEIGHT -> listOf(RecordType.MAX_WEIGHT, RecordType.ONE_RM, RecordType.VOLUME, RecordType.REPS)
            BODYWEIGHT -> listOf(RecordType.REPS, RecordType.MAX_WEIGHT)
            TIME -> listOf(RecordType.REPS)
            CARDIO -> listOf(RecordType.SESSION_TIME, RecordType.DISTANCE)
        }

    /** Values a new set starts with when there is no previous set to copy. */
    val defaultReps: Int
        get() = when (this) {
            TIME -> 30
            CARDIO -> 20 * 60
            else -> 10
        }
    val defaultWeight: Double get() = if (this == WEIGHT) 20.0 else 0.0

    /** Highest value of the set's reps field (reps, or seconds for timed types). */
    val maxReps: Int get() = if (isTimed) Validation.MAX_SECONDS else Validation.MAX_REPS

    /** One set as text: "8 × 62,5 kg", "10 reps (+5 kg)", "1:30 min", "20:00 min · 10 km/h · 3 km". */
    fun formatSet(set: WorkSet): String = when (this) {
        CARDIO -> buildList {
            add(Fmt.duration(set.reps))
            if (set.level > 0) add(tr("nivel %s", set.level))
            if (set.speed > 0) add("${Fmt.num(set.speed)} km/h")
            if (set.incline > 0) add("${Fmt.num(set.incline)} %")
            if (set.distance > 0) add("${Fmt.num(set.distance)} km")
        }.joinToString(" · ")
        else -> formatSet(set.reps, set.weight)
    }

    fun formatSet(reps: Int, weight: Double): String = when (this) {
        WEIGHT -> "$reps × ${Fmt.weight(weight)}"
        BODYWEIGHT -> if (weight > 0) "$reps reps (+${Fmt.weight(weight)})" else "$reps reps"
        TIME, CARDIO -> Fmt.duration(reps)
    }

    companion object {
        /** Parses a stored name; anything unknown falls back to WEIGHT. */
        fun of(raw: String?): ExerciseType = entries.firstOrNull { it.name == raw } ?: WEIGHT
    }
}
