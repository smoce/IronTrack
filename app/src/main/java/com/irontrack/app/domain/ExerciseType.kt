package com.irontrack.app.domain

/**
 * How an exercise's sets are measured. Stored by name in Exercise.type.
 * - WEIGHT: reps × kg (bench press).
 * - BODYWEIGHT: reps, plus optional added weight in kg (pull-ups, dips).
 * - TIME: seconds, stored in the set's reps field (plank).
 */
enum class ExerciseType(val label: String) {
    WEIGHT("Peso"),
    BODYWEIGHT("Peso corporal"),
    TIME("Tiempo"),
    ;

    /** Metrics that make sense for this type, the first one being the headline metric. */
    val metrics: List<Metric>
        get() = when (this) {
            WEIGHT -> listOf(Metric.MAX_WEIGHT, Metric.ONE_RM, Metric.VOLUME, Metric.REPS)
            BODYWEIGHT -> listOf(Metric.BEST_SET, Metric.REPS, Metric.MAX_WEIGHT)
            TIME -> listOf(Metric.BEST_SET, Metric.REPS)
        }

    val primaryMetric: Metric get() = metrics.first()

    /** Personal records tracked for this type. */
    val records: List<RecordType>
        get() = when (this) {
            WEIGHT -> listOf(RecordType.MAX_WEIGHT, RecordType.ONE_RM, RecordType.VOLUME, RecordType.REPS)
            BODYWEIGHT -> listOf(RecordType.REPS, RecordType.MAX_WEIGHT)
            TIME -> listOf(RecordType.REPS)
        }

    /** Values a new set starts with when there is no previous set to copy. */
    val defaultReps: Int get() = if (this == TIME) 30 else 10
    val defaultWeight: Double get() = if (this == WEIGHT) 20.0 else 0.0

    /** One set as text: "8 × 62,5 kg", "10 reps (+5 kg)", "1:30 min". */
    fun formatSet(reps: Int, weight: Double): String = when (this) {
        WEIGHT -> "$reps × ${Fmt.num(weight)} kg"
        BODYWEIGHT -> if (weight > 0) "$reps reps (+${Fmt.num(weight)} kg)" else "$reps reps"
        TIME -> Fmt.duration(reps)
    }

    companion object {
        /** Parses a stored name; anything unknown falls back to WEIGHT. */
        fun of(raw: String?): ExerciseType = entries.firstOrNull { it.name == raw } ?: WEIGHT
    }
}
