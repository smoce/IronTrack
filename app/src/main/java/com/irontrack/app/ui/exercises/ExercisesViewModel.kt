package com.irontrack.app.ui.exercises

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.irontrack.app.data.Exercise
import com.irontrack.app.data.GymRepository
import com.irontrack.app.domain.ExerciseSummary
import com.irontrack.app.domain.Progress
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek

class ExercisesViewModel(private val repository: GymRepository) : ViewModel() {

    /** null while loading. */
    val items: StateFlow<List<ExerciseSummary>?> = repository.exercises
        .map { list -> list.map(Progress::summary) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun add(name: String, group: String, days: Int) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.addExercise(name, group, days) }
    }

    fun setDayExercises(day: DayOfWeek, ids: Set<Long>) {
        val all = items.value?.map { it.exercise } ?: return
        viewModelScope.launch { repository.setDayExercises(all, day, ids) }
    }

    fun delete(exercise: Exercise) {
        viewModelScope.launch { repository.deleteExercise(exercise) }
    }

    companion object {
        fun factory(repository: GymRepository) = viewModelFactory {
            initializer { ExercisesViewModel(repository) }
        }
    }
}
