package com.irontrack.app.data

import android.content.Context
import androidx.core.content.edit
import com.irontrack.app.domain.Units
import com.irontrack.app.domain.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Small user preferences kept in SharedPreferences (not in the workout database, so they are
 * not part of backups): the weight unit and the last version whose "what's new" was seen.
 */
class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _weightUnit = MutableStateFlow(WeightUnit.of(prefs.getString(KEY_WEIGHT_UNIT, null)))
    val weightUnit: StateFlow<WeightUnit> = _weightUnit.asStateFlow()

    init {
        Units.weight = _weightUnit.value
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
    }
}
