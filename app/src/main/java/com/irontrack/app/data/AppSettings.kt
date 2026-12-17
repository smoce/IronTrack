package com.irontrack.app.data

import android.content.Context
import androidx.core.content.edit
import com.irontrack.app.domain.I18n
import com.irontrack.app.domain.Language
import com.irontrack.app.domain.RoutineDays
import com.irontrack.app.domain.Units
import com.irontrack.app.domain.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Small user preferences kept in SharedPreferences (not in the workout database, so they are
 * not part of backups): weight unit, language, training days per week and the last version
 * whose "what's new" was seen.
 */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _weightUnit = MutableStateFlow(WeightUnit.of(prefs.getString(KEY_WEIGHT_UNIT, null)))
    val weightUnit: StateFlow<WeightUnit> = _weightUnit.asStateFlow()

    private val _language = MutableStateFlow(
        Language.of(prefs.getString(KEY_LANGUAGE, null)) ?: Language.fromDevice(),
    )
    /** App language; until the user picks one, the device language (English or Spanish). */
    val language: StateFlow<Language> = _language.asStateFlow()

    private val _trainingDays = MutableStateFlow(
        prefs.getInt(KEY_TRAINING_DAYS, RoutineDays.DEFAULT_COUNT).coerceIn(1, RoutineDays.MAX),
    )
    /** Training days per week, rest days not counted: one home-screen tab per day. */
    val trainingDays: StateFlow<Int> = _trainingDays.asStateFlow()

    fun setTrainingDays(count: Int) {
        val value = count.coerceIn(1, RoutineDays.MAX)
        prefs.edit { putInt(KEY_TRAINING_DAYS, value) }
        _trainingDays.value = value
    }

    /** Whether the routine days were already renumbered after leaving weekdays (done once). */
    val routineDaysPrepared: Boolean get() = prefs.getBoolean(KEY_ROUTINE_DAYS_PREPARED, false)

    /** Marks the renumbering done and sets the training days to the days the routine uses. */
    fun finishRoutineDaysSetup(usedDays: Int) {
        if (usedDays > 0) setTrainingDays(usedDays)
        prefs.edit { putBoolean(KEY_ROUTINE_DAYS_PREPARED, true) }
    }

    init {
        Units.weight = _weightUnit.value
        I18n.language = _language.value
    }

    fun setLanguage(language: Language) {
        prefs.edit { putString(KEY_LANGUAGE, language.name) }
        I18n.language = language
        _language.value = language
    }

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit { putString(KEY_WEIGHT_UNIT, unit.name) }
        Units.weight = unit
        _weightUnit.value = unit
    }

    /** Version code whose release notes the user has already seen (0 = never). */
    var lastSeenVersion: Long
        get() = prefs.getLong(KEY_LAST_SEEN_VERSION, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_SEEN_VERSION, value) }

    private companion object {
        const val KEY_WEIGHT_UNIT = "weight_unit"
        const val KEY_LAST_SEEN_VERSION = "last_seen_version"
        const val KEY_LANGUAGE = "language"
        const val KEY_TRAINING_DAYS = "training_days"
        const val KEY_ROUTINE_DAYS_PREPARED = "routine_days_prepared"
    }
}
