package com.irontrack.app.ui.exercises

import android.content.ContentResolver
import com.irontrack.app.domain.tr
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.irontrack.app.data.Backup
import com.irontrack.app.data.BackupException
import com.irontrack.app.data.BackupData
import com.irontrack.app.data.Exercise
import com.irontrack.app.data.GymRepository
import com.irontrack.app.domain.ExerciseSummary
import com.irontrack.app.domain.Equipment
import com.irontrack.app.domain.ExerciseType
import com.irontrack.app.domain.WeekSummary
import com.irontrack.app.domain.WeeklySummary
import java.time.LocalDate
import com.irontrack.app.domain.Fmt
import com.irontrack.app.domain.Progress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.DayOfWeek

/** A parsed backup waiting for the user to confirm that it replaces the current data. */
data class ImportPreview(val data: BackupData) {
    val exerciseCount: Int get() = data.exercises.size
    val sessionCount: Int get() = data.exercises.sumOf { it.sessions.size }
}

class ExercisesViewModel(private val repository: GymRepository) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    /** One-off message for the snackbar. */
    val message = _message.asStateFlow()

    private val _pendingImport = MutableStateFlow<ImportPreview?>(null)
    val pendingImport = _pendingImport.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }

    /** null while loading. */
    val items: StateFlow<List<ExerciseSummary>?> = repository.exercises
        .map { list -> list.map(Progress::summary) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** This week vs last week, by muscle group; null when there is nothing to compare. */
    val weekSummary: StateFlow<WeekSummary?> = repository.exercises
        .map { list -> WeeklySummary.compute(list, LocalDate.now()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun add(name: String, group: String, days: Int, type: ExerciseType, equipment: Equipment?) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.addExercise(name, group, days, type, equipment) }
    }

    fun reorder(orderedIds: List<Long>) {
        val all = items.value?.map { it.exercise } ?: return
        viewModelScope.launch { repository.reorder(all, orderedIds) }
    }

    fun setDayExercises(day: DayOfWeek, ids: Set<Long>) {
        val all = items.value?.map { it.exercise } ?: return
        viewModelScope.launch { repository.setDayExercises(all, day, ids) }
    }

    fun delete(exercise: Exercise) {
        viewModelScope.launch { repository.deleteExercise(exercise) }
    }

    fun export(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            _message.value = try {
                val json = repository.exportJson()
                withContext(Dispatchers.IO) {
                    val out = resolver.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
                    out.use { it.write(json.toByteArray()) }
                }
                tr("Copia de seguridad guardada")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Export failed", e)
                tr("No se pudo guardar la copia")
            }
        }
    }

    /** Reads and validates a backup file; the user then confirms with [confirmImport]. */
    fun readImport(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            try {
                val data = withContext(Dispatchers.Default) {
                    val text = withContext(Dispatchers.IO) {
                        val input = resolver.openInputStream(uri) ?: throw IOException("No input stream")
                        input.use(Backup::readCapped)
                    }
                    Backup.fromJson(text)
                }
                _pendingImport.value = ImportPreview(data)
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupException) {
                _message.value = e.message
            } catch (e: Exception) {
                Log.w(TAG, "Import failed", e)
                _message.value = tr("No se pudo leer el archivo")
            }
        }
    }

    fun confirmImport() {
        val preview = _pendingImport.value ?: return
        _pendingImport.value = null
        viewModelScope.launch {
            _message.value = try {
                repository.replaceAll(preview.data)
                tr("Datos importados: %s", Fmt.count(preview.exerciseCount, tr("ejercicio"), tr("ejercicios")))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Import failed", e)
                tr("No se pudieron importar los datos")
            }
        }
    }

    fun cancelImport() {
        _pendingImport.value = null
    }

    companion object {
        private const val TAG = "IronTrackBackup"

        fun factory(repository: GymRepository) = viewModelFactory {
            initializer { ExercisesViewModel(repository) }
        }
    }
}
