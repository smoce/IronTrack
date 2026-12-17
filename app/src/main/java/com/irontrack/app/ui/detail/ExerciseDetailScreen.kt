package com.irontrack.app.ui.detail

import androidx.compose.foundation.background
import com.irontrack.app.ui.theme.Motion
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import com.irontrack.app.domain.tr
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.irontrack.app.data.GymRepository
import com.irontrack.app.data.SessionWithSets
import com.irontrack.app.data.WorkSet
import com.irontrack.app.domain.CardioField
import com.irontrack.app.domain.Equipment
import com.irontrack.app.domain.ExerciseType
import com.irontrack.app.domain.Units
import com.irontrack.app.domain.Fmt
import com.irontrack.app.domain.Progress
import com.irontrack.app.domain.RecordEntry
import com.irontrack.app.domain.RecordType
import com.irontrack.app.domain.Records
import com.irontrack.app.domain.Validation
import com.irontrack.app.ui.components.SectionLabel
import com.irontrack.app.ui.components.StepperField
import com.irontrack.app.ui.exercises.AddExerciseDialog
import com.irontrack.app.ui.theme.FpBlack
import com.irontrack.app.ui.theme.FpSurface
import com.irontrack.app.ui.theme.FpSurfaceHigh
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow
import kotlinx.coroutines.delay
import java.time.LocalDate

private const val TIME_STEP = 5.0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    repository: GymRepository,
    settings: com.irontrack.app.data.AppSettings,
    exerciseId: Long,
    onBack: () -> Unit,
) {
    val trainingDays by settings.trainingDays.collectAsStateWithLifecycle()
    val vm: ExerciseDetailViewModel = viewModel(factory = ExerciseDetailViewModel.factory(repository, exerciseId))
    val state by vm.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = FpBlack,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.exercise?.name.orEmpty(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        state.exercise?.let {
                            val days = com.irontrack.app.domain.RoutineDays.label(it.days)
                            Text(
                                listOfNotNull(
                                    tr(it.muscleGroup).takeIf { _ -> state.type != ExerciseType.CARDIO },
                                    state.type.label.takeIf { _ -> state.type != ExerciseType.WEIGHT },
                                    state.equipment?.label,
                                    days,
                                ).joinToString("  ·  ").uppercase(),
                                color = FpYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Volver"))
                    }
                },
                actions = {
                    IconButton(onClick = { editing = true }) { Icon(Icons.Filled.Edit, contentDescription = tr("Editar")) }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = tr("Eliminar")) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FpBlack),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PrimaryTabRow(selectedTabIndex = tab, containerColor = FpBlack, contentColor = FpYellow) {
                listOf(tr("ENTRENO"), tr("PROGRESO"), tr("HISTORIAL")).forEachIndexed { i, title ->
                    Tab(
                        selected = tab == i,
                        onClick = { tab = i },
                        text = { Text(title, fontWeight = FontWeight.Black) },
                        selectedContentColor = FpYellow,
                        unselectedContentColor = FpTextDim,
                    )
                }
            }
            when {
                !state.loaded -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = FpYellow) }
                state.exercise == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text(tr("Ejercicio no encontrado"), color = FpTextDim) }
                // Tabs cross-fade and slide a little in the direction of the tab chosen.
                else -> AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (fadeIn(Motion.standard()) + slideInHorizontally(Motion.standard()) { dir * it / 10 })
                            .togetherWith(fadeOut(Motion.fast()))
                    },
                    label = "tab",
                ) { shown ->
                    when (shown) {
                        0 -> WorkoutTab(state, vm)
                        1 -> ProgressTab(state.weeks, state.records, state.type, state.bodyWeight)
                        else -> HistoryTab(state.sessions, state.type, onOpenDay = { vm.goTo(it); tab = 0 })
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = FpSurface,
            title = { Text(tr("¿Eliminar %s?", state.exercise?.name.orEmpty())) },
            text = { Text(tr("Se borrará también todo su historial de series.")) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(onBack) }) {
                    Text(tr("ELIMINAR"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(tr("CANCELAR"), color = FpTextDim) } },
        )
    }

    if (editing) {
        state.exercise?.let { ex ->
            AddExerciseDialog(
                title = tr("Editar ejercicio"),
                initialName = ex.name,
                initialGroup = ex.muscleGroup,
                initialDays = ex.days,
                dayCount = trainingDays,
                initialType = state.type,
                initialEquipment = state.equipment,
                onDismiss = { editing = false },
                onConfirm = { name, group, days, type, equipment ->
                    vm.edit(name, group, days, type, equipment)
                    editing = false
                },
            )
        }
    }
}

@Composable
private fun WorkoutTab(state: DetailState, vm: ExerciseDetailViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { DaySelector(state.day, state.isToday, vm::previousDay, vm::nextDay) }

        if (state.equipment?.hasMachineSettings == true) {
            item(key = "machine") { MachineSettingsCard(state.exercise?.machineSettings.orEmpty(), vm::setMachineSettings) }
        }

        if (state.newRecords.isNotEmpty()) {
            item(key = "records") { Box(Modifier.animateItem()) { NewRecordsCard(state.newRecords, state.type) } }
        }

        state.previous?.let { prev ->
            item { PreviousSessionCard(prev, state.type) }
        }

        if (state.sets.isEmpty()) {
            state.previous?.let { prev ->
                item(key = "copy") {
                    OutlinedButton(
                        onClick = vm::copyPreviousSession,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = FpYellow),
                    ) {
                        Text(
                            tr("REPETIR SESIÓN ANTERIOR (%s)", Fmt.count(prev.sets.size, tr("serie"), tr("series")).uppercase()),
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
            item {
                Text(
                    tr("No hay series registradas este día. Pulsa «+ SERIE» para empezar y toca el número de cada serie al completarla."),
                    color = FpTextDim,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }

        // The set that holds a record beaten today gets a trophy.
        val recordWeight = state.newRecords.firstOrNull { it.type == RecordType.MAX_WEIGHT }?.value
        val recordReps = state.newRecords.firstOrNull { it.type == RecordType.REPS }?.value
        itemsIndexed(state.sets, key = { _, s -> s.id }) { index, set ->
            val counted = set.done && set.reps > 0
            // New sets fade in, deleted ones fade out, and the rest slide into place.
            SetCard(
                modifier = Modifier.animateItem(placementSpec = Motion.placement),
                number = index + 1,
                set = set,
                type = state.type,
                equipment = state.equipment,
                previous = state.previous?.sets?.getOrNull(index),
                isRecord = counted && (
                    (recordWeight != null && set.weight >= recordWeight - 0.001) ||
                        (recordReps != null && set.reps >= recordReps)
                    ),
                onChange = vm::updateSet,
                onToggleDone = { vm.toggleDone(set) },
                onDelete = { vm.removeSet(set) },
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = vm::removeLastSet,
                    enabled = state.sets.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FpYellow),
                ) { Text(tr("− SERIE"), fontWeight = FontWeight.Black) }
                Button(
                    onClick = vm::addSet,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FpYellow, contentColor = FpBlack),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("SERIE"), fontWeight = FontWeight.Black)
                }
            }
        }

        if (state.sets.isNotEmpty()) {
            item { DayTotals(state.sets, state.type) }
        }

        item(key = "note-${state.day}") { NoteField(state.day, state.note, vm::setNote) }
    }
}

@Composable
private fun NewRecordsCard(records: List<RecordEntry>, type: ExerciseType) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FpYellow)
            .padding(14.dp),
    ) {
        Text(tr("🏆 ¡NUEVO RÉCORD!"), color = FpBlack, fontWeight = FontWeight.Black, fontSize = 16.sp)
        records.forEach { record ->
            Text("${record.type.label(type)}: ${record.type.format(record.value, type)}", color = FpBlack, fontWeight = FontWeight.Medium)
        }
    }
}

/** The day's note. Saved automatically a moment after the user stops typing. */
@Composable
private fun NoteField(day: LocalDate, saved: String, onSave: (String) -> Unit) {
    var text by rememberSaveable(day) { mutableStateOf(saved) }
    LaunchedEffect(day, text) {
        if (text.trim() == saved) return@LaunchedEffect
        delay(600)
        onSave(text)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { if (it.length <= Validation.MAX_NOTE_LENGTH) text = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(tr("Notas del día")) },
        placeholder = { Text(tr("Ej.: agarre estrecho, molestia en el hombro…"), color = FpTextDim) },
        minLines = 2,
        maxLines = 5,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = FpYellow,
            focusedLabelColor = FpYellow,
            cursorColor = FpYellow,
            unfocusedBorderColor = FpSurfaceHigh,
        ),
    )
}

@Composable
private fun DaySelector(day: LocalDate, isToday: Boolean, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FpSurface).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = tr("Día anterior"), tint = FpYellow)
        }
        // The day name slides left or right when moving between days.
        AnimatedContent(
            targetState = day,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(Motion.fast()) { dir * it / 3 } + fadeIn(Motion.fast()))
                    .togetherWith(slideOutHorizontally(Motion.fast()) { -dir * it / 3 } + fadeOut(Motion.fast()))
            },
            modifier = Modifier.weight(1f),
            label = "day",
        ) { shown ->
            Text(
                Fmt.day(shown),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        IconButton(onClick = onNext, enabled = !isToday) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = tr("Día siguiente"),
                tint = if (isToday) FpSurfaceHigh else FpYellow,
            )
        }
    }
}

@Composable
private fun PreviousSessionCard(prev: SessionWithSets, type: ExerciseType) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, FpSurfaceHigh, RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text(
            tr("SESIÓN ANTERIOR · %s", Fmt.day(LocalDate.ofEpochDay(prev.session.epochDay)).uppercase()),
            color = FpTextDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(prev.sets.joinToString("  ·  ") { type.formatSet(it) }, color = Color.White)
        if (prev.session.note.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("📝 ${prev.session.note}", color = FpTextDim, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SetCard(
    modifier: Modifier = Modifier,
    number: Int,
    set: WorkSet,
    type: ExerciseType,
    equipment: Equipment?,
    previous: WorkSet?,
    isRecord: Boolean,
    onChange: (WorkSet) -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
) {
    // The done circle fills and empties smoothly.
    val circleColor by animateColorAsState(if (set.done) FpYellow else Color.Transparent, Motion.fast(), label = "done")
    val borderColor by animateColorAsState(if (set.done) FpYellow else FpTextDim, Motion.fast(), label = "doneBorder")
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(FpSurface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(44.dp)) {
            // Tapping the number marks the set as done (yellow with a check) or pending (outlined).
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(circleColor)
                    .border(2.dp, borderColor, CircleShape)
                    .clickable(role = Role.Checkbox, onClick = onToggleDone)
                    .semantics {
                        contentDescription = tr("Serie %s", number)
                        stateDescription = tr(if (set.done) "Hecha" else "Pendiente")
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = set.done,
                    transitionSpec = { (scaleIn(Motion.fast(), 0.6f) + fadeIn(Motion.fast())).togetherWith(fadeOut(Motion.fast())) },
                    label = "doneIcon",
                ) { done ->
                    if (done) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = FpBlack, modifier = Modifier.size(22.dp))
                    } else {
                        Text("$number", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                    }
                }
            }
            if (isRecord) {
                Spacer(Modifier.height(2.dp))
                Text("🏆", fontSize = 14.sp)
            }
            if (previous != null) {
                // Weight exercises compare weight; the others compare reps / time.
                val diff = if (type == ExerciseType.WEIGHT) set.weight - previous.weight else (set.reps - previous.reps).toDouble()
                val unit = when {
                    type == ExerciseType.WEIGHT -> "kg"
                    type.isTimed -> "s"
                    else -> ""
                }
                val color = when {
                    diff > 0.001 -> com.irontrack.app.ui.theme.ProgressGreen
                    diff < -0.001 -> com.irontrack.app.ui.theme.ProgressRed
                    else -> FpTextDim
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (kotlin.math.abs(diff) < 0.001) "=" else Fmt.signedValue(diff, unit).removeSuffix(" "),
                    color = color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (type) {
                ExerciseType.CARDIO -> {
                    // Minutes on screen, seconds in the database.
                    StepperField(
                        label = "MIN",
                        value = set.reps / 60.0,
                        step = 1.0,
                        decimals = false,
                        max = Validation.MAX_SECONDS / 60.0,
                        onValueChange = { onChange(set.copy(reps = (it * 60).toInt())) },
                    )
                    (equipment ?: Equipment.OTHER_CARDIO).cardioFields.forEach { field ->
                        CardioStepper(field, set, onChange)
                    }
                }
                else -> {
                    StepperField(
                        label = if (type == ExerciseType.TIME) tr("SEG") else "REPS",
                        value = set.reps.toDouble(),
                        step = if (type == ExerciseType.TIME) TIME_STEP else 1.0,
                        decimals = false,
                        max = Validation.MAX_REPS.toDouble(),
                        onValueChange = { onChange(set.copy(reps = it.toInt())) },
                    )
                    if (type != ExerciseType.TIME) {
                        // Shown and typed in the chosen unit (kg or lb), stored in kg.
                        StepperField(
                            label = (if (type == ExerciseType.BODYWEIGHT) "+" else "") + Units.symbol.uppercase(),
                            value = Units.toDisplay(set.weight),
                            step = Units.weight.step,
                            decimals = true,
                            max = Units.toDisplay(Validation.MAX_WEIGHT_KG),
                            onValueChange = { onChange(set.copy(weight = Units.fromDisplay(it))) },
                        )
                    }
                }
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = tr("Quitar serie"), tint = FpTextDim)
        }
    }
}

@Composable
private fun CardioStepper(field: CardioField, set: WorkSet, onChange: (WorkSet) -> Unit) {
    val value = when (field) {
        CardioField.SPEED -> set.speed
        CardioField.INCLINE -> set.incline
        CardioField.LEVEL -> set.level.toDouble()
        CardioField.DISTANCE -> set.distance
    }
    StepperField(
        label = field.label,
        value = value,
        step = field.step,
        decimals = field.decimals,
        max = field.max,
        onValueChange = { v ->
            onChange(
                when (field) {
                    CardioField.SPEED -> set.copy(speed = v)
                    CardioField.INCLINE -> set.copy(incline = v)
                    CardioField.LEVEL -> set.copy(level = v.toInt())
                    CardioField.DISTANCE -> set.copy(distance = v)
                },
            )
        },
    )
}

/** Free-text setup of a machine or cable (seat height, pulley position…), kept per exercise. */
@Composable
private fun MachineSettingsCard(saved: String, onSave: (String) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FpSurface)
            .clickable { editing = true }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(tr("⚙ CONFIGURACIÓN DE LA MÁQUINA"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Spacer(Modifier.height(2.dp))
            Text(
                saved.ifBlank { tr("Toca para apuntar la altura del asiento, el respaldo…") },
                color = if (saved.isBlank()) FpTextDim else Color.White,
                fontSize = 14.sp,
            )
        }
        Icon(Icons.Filled.Edit, contentDescription = tr("Editar configuración"), tint = FpYellow, modifier = Modifier.size(18.dp))
    }
    if (editing) {
        var text by rememberSaveable { mutableStateOf(saved) }
        AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = FpSurface,
            title = { Text(tr("Configuración de la máquina")) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= Validation.MAX_MACHINE_SETTINGS_LENGTH) text = it },
                    placeholder = { Text(tr("Ej.: Asiento 4 · Respaldo 2 · Agarre medio"), color = FpTextDim) },
                    minLines = 3,
                    maxLines = 6,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FpYellow,
                        cursorColor = FpYellow,
                        unfocusedBorderColor = FpSurfaceHigh,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = { onSave(text); editing = false }) {
                    Text(tr("GUARDAR"), color = FpYellow, fontWeight = FontWeight.Black)
                }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text(tr("CANCELAR"), color = FpTextDim) } },
        )
    }
}

@Composable
private fun DayTotals(sets: List<WorkSet>, type: ExerciseType) {
    // Only sets ticked as done count, like in Progress.
    val valid = sets.filter { it.done && it.reps > 0 }
    val best = valid.maxOfOrNull { it.reps } ?: 0
    val total = valid.sumOf { it.reps }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FpSurface).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Stat(tr("HECHAS"), "${sets.count { it.done }}/${sets.size}")
        when (type) {
            ExerciseType.WEIGHT -> {
                Stat(tr("MÁX"), Fmt.weight(valid.maxOfOrNull { it.weight } ?: 0.0))
                Stat(tr("1RM EST."), Fmt.weight(valid.maxOfOrNull { Progress.epley(it.weight, it.reps) } ?: 0.0))
                Stat(tr("VOLUMEN"), Fmt.volume(valid.sumOf { it.reps * it.weight }))
            }
            ExerciseType.BODYWEIGHT -> {
                Stat("REPS", "$total")
                Stat(tr("MEJOR SERIE"), "$best")
                Stat(tr("LASTRE MÁX"), Fmt.weight(valid.maxOfOrNull { it.weight } ?: 0.0))
            }
            ExerciseType.TIME -> {
                Stat("TOTAL", Fmt.duration(total))
                Stat(tr("MEJOR"), Fmt.duration(best))
            }
            ExerciseType.CARDIO -> {
                Stat(tr("TIEMPO"), Fmt.duration(total))
                Stat(tr("DISTANCIA"), "${Fmt.num(valid.sumOf { it.distance })} km")
            }
        }
    }
}

@Composable
fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = FpYellow, fontWeight = FontWeight.Black, fontSize = 15.sp)
        Text(label, color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun HistoryTab(sessions: List<SessionWithSets>, type: ExerciseType, onOpenDay: (LocalDate) -> Unit) {
    if (sessions.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
            Text(tr("Todavía no hay sesiones registradas."), color = FpTextDim)
        }
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        var lastWeek: LocalDate? = null
        sessions.forEach { s ->
            val date = LocalDate.ofEpochDay(s.session.epochDay)
            val week = Progress.weekStart(date)
            if (week != lastWeek) {
                lastWeek = week
                item(key = "w-$week") { SectionLabel(Fmt.week(week)) }
            }
            item(key = s.session.id) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(FpSurface)
                        .clickable { onOpenDay(date) }
                        .padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Fmt.day(date), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        val headline = when (type) {
                            ExerciseType.WEIGHT -> RecordType.MAX_WEIGHT
                            ExerciseType.CARDIO -> RecordType.SESSION_TIME
                            else -> RecordType.REPS
                        }
                        Records.dayValue(s, headline)?.let { best ->
                            val label = when (type) {
                                ExerciseType.WEIGHT -> tr("máx %s", Fmt.weight(best))
                                ExerciseType.BODYWEIGHT -> tr("mejor %s reps", best.toInt())
                                ExerciseType.TIME -> tr("mejor %s", Fmt.duration(best.toInt()))
                                ExerciseType.CARDIO -> tr("total %s", Fmt.duration(best.toInt()))
                            }
                            Text(label, color = FpYellow, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    s.sets.forEachIndexed { i, set ->
                        Text(
                            (if (set.done) "✓ " else "○ ") + tr("Serie %s:  %s", i + 1, type.formatSet(set)),
                            color = if (set.done) FpTextDim else FpSurfaceHigh,
                            fontSize = 14.sp,
                        )
                    }
                    if (s.session.note.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text("📝 ${s.session.note}", color = Color.White, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
