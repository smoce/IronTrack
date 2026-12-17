package com.irontrack.app.ui.exercises

import androidx.compose.foundation.ExperimentalFoundationApi
import com.irontrack.app.ui.theme.Motion
import androidx.compose.ui.draw.rotate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import com.irontrack.app.domain.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.irontrack.app.data.Exercise
import com.irontrack.app.data.GymRepository
import com.irontrack.app.domain.ExerciseSummary
import com.irontrack.app.domain.Equipment
import com.irontrack.app.domain.ExerciseType
import com.irontrack.app.domain.Units
import com.irontrack.app.domain.Progress
import com.irontrack.app.domain.Trend
import com.irontrack.app.domain.WeekSummary
import com.irontrack.app.domain.Fmt
import com.irontrack.app.domain.Validation
import com.irontrack.app.domain.RoutineDays
import com.irontrack.app.ui.components.BrandTitle
import com.irontrack.app.ui.components.SectionLabel
import com.irontrack.app.ui.components.TrendBadge
import com.irontrack.app.ui.components.trendColor
import com.irontrack.app.ui.components.trendSymbol
import com.irontrack.app.ui.theme.FpBlack
import com.irontrack.app.ui.theme.FpSurface
import com.irontrack.app.ui.theme.FpSurfaceHigh
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow
import com.irontrack.app.ui.theme.ProgressGreen
import java.time.LocalDate

/** Muscle groups offered when creating an exercise. Legs are split into front (quads) and back (hamstrings, glutes). */
val MUSCLE_GROUPS = listOf(
    "Pecho", "Espalda", "Pierna anterior", "Pierna posterior", "Hombros", "Bíceps", "Tríceps", "Core", "Cardio", "Otros",
)

/** Display order of groups, including "Piernas" from before legs were split. */
private val GROUP_ORDER = MUSCLE_GROUPS.toMutableList().apply { add(indexOf("Pierna posterior") + 1, "Piernas") }

private fun groupIndex(group: String): Int = GROUP_ORDER.indexOf(group).let { if (it < 0) 99 else it }

/** Day-picker value that means "all exercises". */
private const val ALL_DAYS = 0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(
    repository: GymRepository,
    settings: com.irontrack.app.data.AppSettings,
    onOpenExercise: (Long) -> Unit,
    onOpenBodyWeight: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val vm: ExercisesViewModel = viewModel(factory = ExercisesViewModel.factory(repository))
    val items by vm.items.collectAsStateWithLifecycle()
    val weekSummary by vm.weekSummary.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    // The routine day due today ("Día 2" after training "Día 1" last time), once the list loads.
    val dayCount by settings.trainingDays.collectAsStateWithLifecycle()
    val currentDay = items?.let { list ->
        RoutineDays.current(list.map { it.exercise.days to it.lastDay }, today, dayCount)
    }
    // 1..7 = routine day; 0 = all; null = not chosen yet (follows the current day).
    var chosen by rememberSaveable { mutableStateOf<Int?>(null) }
    val selected = (chosen ?: currentDay ?: ALL_DAYS).let { if (it > dayCount) ALL_DAYS else it }
    val selectedDay: Int? = selected.takeIf { it != ALL_DAYS }

    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showAssign by rememberSaveable { mutableStateOf(false) }
    var showReorder by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Exercise?>(null) }
    var menuOpen by remember { mutableStateOf(false) }

    val resolver = LocalContext.current.contentResolver
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(resolver, uri)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.readImport(resolver, uri)
    }
    val pendingImport by vm.pendingImport.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        // Consume only after showing: clearing it first changes the key and cancels this effect.
        val text = message ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        vm.consumeMessage()
    }

    Scaffold(
        containerColor = FpBlack,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { BrandTitle() },
                actions = {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = tr("Más opciones"))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = FpSurfaceHigh) {
                        DropdownMenuItem(
                            text = { Text(tr("Peso corporal")) },
                            onClick = {
                                menuOpen = false
                                onOpenBodyWeight()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Exportar datos")) },
                            onClick = {
                                menuOpen = false
                                exportLauncher.launch("irontrack-${LocalDate.now()}.json")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Importar datos")) },
                            onClick = {
                                menuOpen = false
                                // Cloud providers often report JSON files as text or generic binary.
                                importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(tr("Ajustes")) },
                            onClick = {
                                menuOpen = false
                                onOpenSettings()
                            },
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FpBlack),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAdd = true },
                containerColor = FpYellow,
                contentColor = FpBlack,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(tr("EJERCICIO"), fontWeight = FontWeight.Black) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            DayPicker(
                selected = selected,
                dayCount = dayCount,
                current = currentDay,
                counts = items.orEmpty().let { list ->
                    (1..dayCount).associateWith { d -> list.count { RoutineDays.contains(it.exercise.days, d) } }
                },
                onSelect = { chosen = it },
            )

            weekSummary?.let { WeekSummaryCard(it) }

            val list = items
            when {
                list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = FpYellow)
                }
                list.isEmpty() -> EmptyState(
                    emoji = "🏋️",
                    title = tr("Aún no hay ejercicios"),
                    text = tr("Pulsa «+ EJERCICIO» para añadir tu primer ejercicio y asignarlo a los días de tu rutina."),
                )
                else -> {
                    val visible = if (selectedDay == null) list
                    else list.filter { RoutineDays.contains(it.exercise.days, selectedDay) }

                    DayHeader(
                        day = selectedDay,
                        isToday = selectedDay == currentDay,
                        count = visible.size,
                        onEdit = { showAssign = true },
                        onReorder = { showReorder = true },
                    )

                    if (visible.isEmpty() && selectedDay != null) {
                        EmptyState(
                            emoji = "😴",
                            title = tr("Día sin ejercicios"),
                            text = tr("No hay ejercicios asignados al %s.", RoutineDays.nameInSentence(selectedDay)),
                            action = tr("AÑADIR EJERCICIOS A ESTE DÍA"),
                            onAction = { showAssign = true },
                        )
                    } else {
                        ExerciseList(
                            exercises = visible,
                            // A day is a routine: shown in its order. "TODOS" is a catalog grouped by muscle.
                            grouped = selectedDay == null,
                            showDays = selectedDay == null,
                            markDoneToday = selectedDay != null,
                            today = today,
                            onOpen = onOpenExercise,
                            onLongClick = { toDelete = it },
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddExerciseDialog(
            initialDays = selectedDay?.let(RoutineDays::bit) ?: 0,
            dayCount = dayCount,
            onDismiss = { showAdd = false },
            onConfirm = { name, group, days, type, equipment ->
                vm.add(name, group, days, type, equipment)
                showAdd = false
            },
        )
    }

    if (showReorder && selectedDay != null) {
        ReorderDialog(
            day = selectedDay,
            exercises = items.orEmpty().map { it.exercise }.filter { RoutineDays.contains(it.days, selectedDay) },
            onDismiss = { showReorder = false },
            onConfirm = { ids ->
                vm.reorder(ids)
                showReorder = false
            },
        )
    }

    if (showAssign && selectedDay != null) {
        AssignDayDialog(
            day = selectedDay,
            exercises = items.orEmpty().map { it.exercise },
            onDismiss = { showAssign = false },
            onConfirm = { ids ->
                vm.setDayExercises(selectedDay, ids)
                showAssign = false
            },
            onCreateNew = { showAssign = false; showAdd = true },
        )
    }

    pendingImport?.let { preview ->
        AlertDialog(
            onDismissRequest = vm::cancelImport,
            containerColor = FpSurface,
            title = { Text(tr("¿Importar copia de seguridad?")) },
            text = {
                Text(
                    tr(
                        "La copia contiene %s y %s.",
                        Fmt.count(preview.exerciseCount, tr("ejercicio"), tr("ejercicios")),
                        Fmt.count(preview.sessionCount, tr("sesión"), tr("sesiones")),
                    ) + "\n\n" +
                        tr("Sustituirá TODOS tus datos actuales. Si quieres conservarlos, expórtalos antes."),
                )
            },
            confirmButton = {
                TextButton(onClick = vm::confirmImport) {
                    Text(tr("IMPORTAR"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = vm::cancelImport) { Text(tr("CANCELAR"), color = FpTextDim) } },
        )
    }

    toDelete?.let { exercise ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = FpSurface,
            title = { Text(tr("¿Eliminar %s?", exercise.name)) },
            text = { Text(tr("Se borrará también todo su historial de series.")) },
            confirmButton = {
                TextButton(onClick = { vm.delete(exercise); toDelete = null }) {
                    Text(tr("ELIMINAR"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text(tr("CANCELAR"), color = FpTextDim) } },
        )
    }
}

/** "TODOS · 1 2 3…" row. The day due today is marked with a yellow dot. */
@Composable
private fun DayPicker(
    selected: Int,
    dayCount: Int,
    current: Int?,
    counts: Map<Int, Int>,
    onSelect: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DayPill(tr("TODOS"), selected == ALL_DAYS, dot = false, hasItems = true, Modifier.weight(1.7f)) { onSelect(ALL_DAYS) }
        (1..dayCount).forEach { d ->
            DayPill(
                label = d.toString(),
                selected = selected == d,
                dot = d == current,
                hasItems = (counts[d] ?: 0) > 0,
                modifier = Modifier.weight(1f),
            ) { onSelect(d) }
        }
    }
}

@Composable
private fun DayPill(
    label: String,
    selected: Boolean,
    dot: Boolean,
    hasItems: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(animateColorAsState(if (selected) FpYellow else FpSurface, Motion.fast(), label = "pill").value)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            color = when {
                selected -> FpBlack
                hasItems -> Color.White
                else -> FpTextDim
            },
            fontWeight = FontWeight.Black,
            fontSize = if (label.length > 1) 12.sp else 16.sp,
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (!dot) Color.Transparent else if (selected) FpBlack else FpYellow),
        )
    }
}

@Composable
private fun DayHeader(day: Int?, isToday: Boolean, count: Int, onEdit: () -> Unit, onReorder: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                when {
                    day == null -> tr("Todos los ejercicios")
                    isToday -> tr("Hoy · %s", RoutineDays.name(day))
                    else -> RoutineDays.name(day)
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                Fmt.count(count, tr("ejercicio"), tr("ejercicios")),
                color = FpTextDim,
                fontSize = 13.sp,
            )
        }
        if (day != null && count > 1) {
            TextButton(onClick = onReorder) {
                Text(tr("ORDENAR"), color = FpYellow, fontWeight = FontWeight.Black)
            }
        }
        if (day != null) {
            TextButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = null, tint = FpYellow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("ORGANIZAR"), color = FpYellow, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun ExerciseList(
    exercises: List<ExerciseSummary>,
    grouped: Boolean,
    showDays: Boolean,
    markDoneToday: Boolean,
    today: LocalDate,
    onOpen: (Long) -> Unit,
    onLongClick: (Exercise) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (grouped) {
            // Exercises arrive in routine order, which is kept inside each group.
            exercises.groupBy { it.exercise.muscleGroup }
                .toSortedMap(compareBy<String>({ groupIndex(it) }, { it }))
                .forEach { (group, list) ->
                    item(key = "h-$group") { SectionLabel(tr(group)) }
                    items(list, key = { it.exercise.id }) { summary ->
                        ExerciseCard(
                            modifier = Modifier.animateItem(placementSpec = Motion.placement),
                            summary = summary,
                            number = null,
                            showDays = showDays,
                            doneToday = markDoneToday && summary.lastDay == today,
                            onClick = { onOpen(summary.exercise.id) },
                            onLongClick = { onLongClick(summary.exercise) },
                        )
                    }
                }
        } else {
            itemsIndexed(exercises, key = { _, it -> it.exercise.id }) { index, summary ->
                // Reordering and day changes slide the cards into their new places.
                ExerciseCard(
                    modifier = Modifier.animateItem(placementSpec = Motion.placement),
                    summary = summary,
                    number = index + 1,
                    showDays = showDays,
                    doneToday = markDoneToday && summary.lastDay == today,
                    onClick = { onOpen(summary.exercise.id) },
                    onLongClick = { onLongClick(summary.exercise) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExerciseCard(
    modifier: Modifier = Modifier,
    summary: ExerciseSummary,
    /** Position in the day's routine, or null in the grouped catalog. */
    number: Int?,
    showDays: Boolean,
    doneToday: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val last = summary.lastWeek
    val prev = summary.previousWeek
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(14.dp))
            .background(FpSurface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(if (doneToday) ProgressGreen else FpYellow))
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    (number?.let { "$it. " } ?: "") + summary.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val subtitle = buildList {
                    // In a day's routine there are no group headers, so show the group on each card.
                    if (number != null && summary.type != ExerciseType.CARDIO) add(tr(summary.exercise.muscleGroup))
                    Equipment.of(summary.exercise.equipment)?.let { add(it.label) }
                    if (showDays) add(RoutineDays.label(summary.exercise.days) ?: tr("Sin día"))
                    add(summary.lastDay?.let { tr("Último: %s", Fmt.day(it)) } ?: tr("Sin registros"))
                }.joinToString("  ·  ")
                Text(subtitle, color = FpTextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (doneToday || last != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (doneToday) {
                            Box(
                                Modifier
                                    .background(ProgressGreen, RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(tr("✓ HECHO"), color = FpBlack, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                        if (last != null) {
                            val metric = summary.type.primaryMetric
                            TrendBadge(
                                trend = summary.trend,
                                diff = prev?.let { metric.of(last) - metric.of(it) },
                                unit = metric.unit(summary.type),
                            )
                        }
                    }
                }
            }
            if (last != null) {
                val headline = summary.headline ?: 0.0
                val (big, caption) = when (summary.type) {
                    ExerciseType.WEIGHT -> Fmt.num(Units.toDisplay(headline)) to tr("%s MÁX", Units.symbol.uppercase())
                    ExerciseType.BODYWEIGHT -> "${headline.toInt()}" to tr("MEJOR SERIE")
                    ExerciseType.TIME -> Fmt.duration(headline.toInt()) to tr("MEJOR TIEMPO")
                    ExerciseType.CARDIO -> Fmt.duration(headline.toInt()) to tr("TIEMPO")
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(big, color = FpYellow, fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Text(
                        "$caption · ${Fmt.week(last.weekStart).uppercase()}",
                        color = FpTextDim,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(
    emoji: String,
    title: String,
    text: String,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(emoji, fontSize = 56.sp)
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(text, color = FpTextDim, textAlign = TextAlign.Center)
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FpYellow, contentColor = FpBlack),
            ) { Text(action, fontWeight = FontWeight.Black) }
        }
    }
}

/** Lets the user pick which exercises are done on [day]. */
@Composable
private fun AssignDayDialog(
    day: Int,
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onConfirm: (Set<Long>) -> Unit,
    onCreateNew: () -> Unit,
) {
    var checked by remember(day) {
        mutableStateOf(exercises.filter { RoutineDays.contains(it.days, day) }.map { it.id }.toSet())
    }
    val sorted = exercises.sortedWith(
        compareBy<Exercise>({ groupIndex(it.muscleGroup) }, { it.name.lowercase() }),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FpSurface,
        title = { Text(tr("Ejercicios del %s", RoutineDays.nameInSentence(day))) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                sorted.forEach { ex ->
                    val isChecked = ex.id in checked
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { checked = if (isChecked) checked - ex.id else checked + ex.id }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = FpYellow, checkmarkColor = FpBlack),
                            modifier = Modifier.padding(12.dp),
                        )
                        Column {
                            Text(ex.name, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(tr(ex.muscleGroup), color = FpTextDim, fontSize = 12.sp)
                        }
                    }
                }
                TextButton(onClick = onCreateNew) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = FpYellow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("CREAR EJERCICIO NUEVO"), color = FpYellow, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(checked) }) { Text(tr("GUARDAR"), color = FpYellow, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("CANCELAR"), color = FpTextDim) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, group: String, days: Int, type: ExerciseType, equipment: Equipment?) -> Unit,
    initialName: String = "",
    initialGroup: String = MUSCLE_GROUPS.first(),
    initialDays: Int = 0,
    initialType: ExerciseType = ExerciseType.WEIGHT,
    initialEquipment: Equipment? = null,
    /** Day chips to offer; more are shown if the exercise already has a later day. */
    dayCount: Int = RoutineDays.MAX,
    title: String = tr("Nuevo ejercicio"),
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var group by rememberSaveable { mutableStateOf(initialGroup) }
    var days by rememberSaveable { mutableIntStateOf(initialDays) }
    var type by rememberSaveable { mutableStateOf(initialType) }
    var equipment by rememberSaveable { mutableStateOf(initialEquipment) }
    val isCardio = type == ExerciseType.CARDIO
    // Cardio exercises use a cardio machine and belong to the "Cardio" group; the others a strength tool.
    val equipmentOptions = if (isCardio) Equipment.cardioMachines else Equipment.strength
    val shownEquipment = equipment?.takeIf { it in equipmentOptions }
    val shownGroup = when {
        isCardio -> "Cardio"
        group == "Cardio" -> MUSCLE_GROUPS.first() // switched from cardio to a strength type
        else -> group
    }
    // "Cardio" is set automatically for cardio exercises; an old group (e.g. "Piernas") stays selectable.
    val strengthGroups = MUSCLE_GROUPS - "Cardio"
    val groups = if (group in strengthGroups || group == "Cardio") strengthGroups else strengthGroups + group
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = FpYellow,
        selectedLabelColor = FpBlack,
        labelColor = Color.White,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FpSurface,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.filterNot(Char::isISOControl).take(Validation.MAX_NAME_LENGTH) },
                    supportingText = { Text("${name.length}/${Validation.MAX_NAME_LENGTH}") },
                    label = { Text(tr("Nombre (p. ej. Press banca)")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FpYellow,
                        focusedLabelColor = FpYellow,
                        cursorColor = FpYellow,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(tr("SE MIDE POR"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseType.entries.forEach { t ->
                        FilterChip(selected = t == type, onClick = { type = t }, label = { Text(t.label) }, colors = chipColors)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(tr(if (isCardio) "MÁQUINA" else "MATERIAL"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    equipmentOptions.forEach { e ->
                        FilterChip(
                            selected = e == shownEquipment,
                            // Tapping the selected one again clears it (equipment is optional).
                            onClick = { equipment = if (e == shownEquipment) null else e },
                            label = { Text(e.label) },
                            colors = chipColors,
                        )
                    }
                }
                if (!isCardio) {
                    Spacer(Modifier.height(12.dp))
                    Text(tr("GRUPO MUSCULAR"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        groups.forEach { g ->
                            FilterChip(selected = g == shownGroup, onClick = { group = g }, label = { Text(tr(g)) }, colors = chipColors)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(tr("DÍAS DE LA RUTINA"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..maxOf(dayCount, RoutineDays.of(days).maxOrNull() ?: 0)).forEach { d ->
                        val on = RoutineDays.contains(days, d)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(if (on) FpYellow else FpSurfaceHigh)
                                .clickable { days = RoutineDays.toggle(days, d) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                d.toString(),
                                color = if (on) FpBlack else Color.White,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, shownGroup, days, type, shownEquipment) }, enabled = name.isNotBlank()) {
                Text(tr("GUARDAR"), color = if (name.isNotBlank()) FpYellow else FpTextDim)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("CANCELAR"), color = FpTextDim) } },
    )
}

/** Collapsible "this week vs last week" summary: done sets per muscle group and weight volume. */
@Composable
private fun WeekSummaryCard(summary: WeekSummary) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val trend = Progress.trend(summary.setsThisWeek.toDouble(), summary.setsLastWeek.toDouble())
    Column(
        Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(FpSurface)
            .clickable { expanded = !expanded }
            .animateContentSize(Motion.standard())
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("ESTA SEMANA"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(
                    buildList {
                        add(Fmt.count(summary.setsThisWeek, tr("serie"), tr("series")))
                        add(Fmt.count(summary.daysThisWeek, tr("día"), tr("días")))
                        if (summary.volumeThisWeek > 0) add(Fmt.volume(summary.volumeThisWeek))
                    }.joinToString("  ·  "),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                (summary.setsThisWeek - summary.setsLastWeek).let { diff ->
                    if (diff == 0) {
                        tr("= que la sem. pasada")
                    } else {
                        tr("%s vs. sem. pasada", "${trendSymbol(trend)} ${if (diff > 0) "+" else "−"}${kotlin.math.abs(diff)}")
                    }
                },
                color = trendColor(trend),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            val arrow by animateFloatAsState(if (expanded) 180f else 0f, Motion.standard(), label = "arrow")
            Icon(
                Icons.Filled.KeyboardArrowDown,
                modifier = Modifier.rotate(arrow),
                contentDescription = tr(if (expanded) "Ocultar detalle" else "Ver detalle"),
                tint = FpTextDim,
            )
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            Row {
                Text(tr("GRUPO"), color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(tr("ESTA"), color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp), textAlign = TextAlign.End)
                Text(tr("PASADA"), color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
            }
            summary.groups
                .sortedWith(compareBy({ groupIndex(it.group) }, { it.group }))
                .forEach { g ->
                    val groupTrend = Progress.trend(g.setsThisWeek.toDouble(), g.setsLastWeek.toDouble())
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(g.group), color = Color.White, modifier = Modifier.weight(1f))
                        Text(
                            "${g.setsThisWeek}",
                            color = if (groupTrend == Trend.DOWN) trendColor(groupTrend) else FpYellow,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.width(56.dp),
                            textAlign = TextAlign.End,
                        )
                        Text("${g.setsLastWeek}", color = FpTextDim, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
                    }
                }
            if (summary.volumeLastWeek > 0 || summary.volumeThisWeek > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(
                        "Volumen (ejercicios con peso): %s esta semana · %s la pasada",
                        Fmt.volume(summary.volumeThisWeek),
                        Fmt.volume(summary.volumeLastWeek),
                    ),
                    color = FpTextDim,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

/** Lets the user put a day's exercises in the order they do them. */
@Composable
private fun ReorderDialog(
    day: Int,
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
) {
    var order by remember(exercises) { mutableStateOf(exercises) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FpSurface,
        title = { Text(tr("Orden del %s", RoutineDays.nameInSentence(day))) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                order.forEachIndexed { i, ex ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${i + 1}.", color = FpYellow, fontWeight = FontWeight.Black, modifier = Modifier.width(28.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ex.name, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(tr(ex.muscleGroup), color = FpTextDim, fontSize = 12.sp)
                        }
                        IconButton(
                            onClick = { order = order.toMutableList().apply { add(i - 1, removeAt(i)) } },
                            enabled = i > 0,
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr("Subir %s", ex.name), tint = if (i > 0) FpYellow else FpSurfaceHigh)
                        }
                        IconButton(
                            onClick = { order = order.toMutableList().apply { add(i + 1, removeAt(i)) } },
                            enabled = i < order.lastIndex,
                        ) {
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                contentDescription = tr("Bajar %s", ex.name),
                                tint = if (i < order.lastIndex) FpYellow else FpSurfaceHigh,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(order.map { it.id }) }) { Text(tr("GUARDAR"), color = FpYellow, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("CANCELAR"), color = FpTextDim) } },
    )
}
