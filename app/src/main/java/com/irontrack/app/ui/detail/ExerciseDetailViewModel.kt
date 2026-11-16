package com.irontrack.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.irontrack.app.data.Exercise
import com.irontrack.app.data.GymRepository
import com.irontrack.app.data.SessionWithSets
import com.irontrack.app.data.WorkSet
import com.irontrack.app.domain.Progress
import com.irontrack.app.domain.WeekStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class DetailState(
    val loaded: Boolean = false,
    val exercise: Exercise? = null,
    val day: LocalDate = LocalDate.now(),
    val sets: List<WorkSet> = emptyList(),
    val previous: SessionWithSets? = null,
    val weeks: List<WeekStats> = emptyList(),
    val sessions: List<SessionWithSets> = emptyList(),
) {
    val isToday: Boolean get() = day == LocalDate.now()
}

class ExerciseDetailViewModel(
    private val repository: GymRepository,
    private val exerciseId: Long,
) : ViewModel() {

    private val day = MutableStateFlow(LocalDate.now())

    val state: StateFlow<DetailState> = combine(repository.exercise(exerciseId), day) { item, d ->
        val sessions = item?.sessions.orEmpty()
            .filter { it.sets.isNotEmpty() }
            .map { it.copy(sets = it.sets.sortedBy(WorkSet::position)) }
            .sortedByDescending { it.session.epochDay }
        val epoch = d.toEpochDay()
        DetailState(
            loaded = true,
            exercise = item?.exercise,
            day = d,
            sets = sessions.firstOrNull { it.session.epochDay == epoch }?.sets.orEmpty(),
            previous = sessions.firstOrNull { it.session.epochDay < epoch },
            weeks = Progress.weekly(sessions),
            sessions = sessions,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailState())

    fun previousDay() = day.update { it.minusDays(1) }

    fun nextDay() = day.update { if (it < LocalDate.now()) it.plusDays(1) else it }

    fun goTo(date: LocalDate) {
        day.value = minOf(date, LocalDate.now())
    }

    fun addSet() {
        viewModelScope.launch { repository.addSet(exerciseId, day.value) }
    }

    fun removeLastSet() {
        val last = state.value.sets.lastOrNull() ?: return
        removeSet(last)
    }

    fun removeSet(set: WorkSet) {
        viewModelScope.launch { repository.removeSet(set) }
    }

    fun updateSet(set: WorkSet) {
        viewModelScope.launch { repository.updateSet(set) }
    }

    fun edit(name: String, group: String, days: Int) {
        val exercise = state.value.exercise ?: return
        if (name.isBlank()) return
        viewModelScope.launch { repository.editExercise(exercise, name, group, days) }
    }

    fun delete(onDone: () -> Unit) {
        val exercise = state.value.exercise ?: return
        viewModelScope.launch {
            repository.deleteExercise(exercise)
            onDone()
        }
    }

    companion object {
        fun factory(repository: GymRepository, exerciseId: Long) = viewModelFactory {
            initializer { ExerciseDetailViewModel(repository, exerciseId) }
        }
    }
}
