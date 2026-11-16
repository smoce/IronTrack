package com.irontrack.app.ui.exercises

import androidx.compose.foundation.ExperimentalFoundationApi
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
import com.irontrack.app.domain.ExerciseType
import com.irontrack.app.domain.Progress
import com.irontrack.app.domain.Trend
import com.irontrack.app.domain.WeekSummary
import com.irontrack.app.domain.Fmt
import com.irontrack.app.domain.Validation
import com.irontrack.app.domain.WeekDays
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
import java.time.DayOfWeek
import java.time.LocalDate

val MUSCLE_GROUPS = listOf("Pecho", "Espalda", "Piernas", "Hombros", "Bíceps", "Tríceps", "Core", "Otros")

/** Day-picker value that means "all exercises". */
private const val ALL_DAYS = 0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(repository: GymRepository, onOpenExercise: (Long) -> Unit, onOpenBodyWeight: () -> Unit) {
    val vm: ExercisesViewModel = viewModel(factory = ExercisesViewModel.factory(repository))
    val items by vm.items.collectAsStateWithLifecycle()
    val weekSummary by vm.weekSummary.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    // 1..7 = Monday..Sunday; 0 = all. Defaults to today.
    var selected by rememberSaveable { mutableIntStateOf(today.dayOfWeek.value) }
    val selectedDay: DayOfWeek? = if (selected == ALL_DAYS) null else DayOfWeek.of(selected)

    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showAssign by rememberSaveable { mutableStateOf(false) }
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
                        Icon(Icons.Filled.MoreVert, contentDescription = "Más opciones")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = FpSurfaceHigh) {
                        DropdownMenuItem(
                            text = { Text("Peso corporal") },
                            onClick = {
                                menuOpen = false
                                onOpenBodyWeight()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Exportar datos") },
                            onClick = {
                                menuOpen = false
                                exportLauncher.launch("irontrack-${LocalDate.now()}.json")
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Importar datos") },
                            onClick = {
                                menuOpen = false
                                // Cloud providers often report JSON files as text or generic binary.
                                importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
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
                text = { Text("EJERCICIO", fontWeight = FontWeight.Black) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            DayPicker(
                selected = selected,
                today = today.dayOfWeek,
                counts = items.orEmpty().let { list ->
                    WeekDays.all.associateWith { d -> list.count { WeekDays.contains(it.exercise.days, d) } }
                },
                onSelect = { selected = it },
            )

            weekSummary?.let { WeekSummaryCard(it) }

            val list = items
            when {
                list == null -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = FpYellow)
                }
                list.isEmpty() -> EmptyState(
                    emoji = "🏋️",
                    title = "Aún no hay ejercicios",
                    text = "Pulsa «+ EJERCICIO» para añadir tu primer ejercicio y asignarlo a los días de tu rutina.",
                )
                else -> {
                    val visible = if (selectedDay == null) list
                    else list.filter { WeekDays.contains(it.exercise.days, selectedDay) }

                    DayHeader(
                        day = selectedDay,
                        isToday = selectedDay == today.dayOfWeek,
                        count = visible.size,
                        onEdit = { showAssign = true },
                    )

                    if (visible.isEmpty() && selectedDay != null) {
                        EmptyState(
                            emoji = "😴",
                            title = "Día de descanso",
                            text = "No hay ejercicios asignados al ${WeekDays.name(selectedDay).lowercase()}.",
                            action = "AÑADIR EJERCICIOS A ESTE DÍA",
                            onAction = { showAssign = true },
                        )
                    } else {
                        ExerciseList(
                            exercises = visible,
                            showDays = selectedDay == null,
                            markDoneToday = selectedDay == today.dayOfWeek,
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
            initialDays = selectedDay?.let(WeekDays::bit) ?: 0,
            onDismiss = { showAdd = false },
            onConfirm = { name, group, days, type ->
                vm.add(name, group, days, type)
                showAdd = false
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
            title = { Text("¿Importar copia de seguridad?") },
            text = {
                Text(
                    "La copia contiene ${Fmt.count(preview.exerciseCount, "ejercicio", "ejercicios")} y " +
                        "${Fmt.count(preview.sessionCount, "sesión", "sesiones")}.\n\n" +
                        "Sustituirá TODOS tus datos actuales. Si quieres conservarlos, expórtalos antes.",
                )
            },
            confirmButton = {
                TextButton(onClick = vm::confirmImport) {
                    Text("IMPORTAR", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = vm::cancelImport) { Text("CANCELAR", color = FpTextDim) } },
        )
    }

    toDelete?.let { exercise ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = FpSurface,
            title = { Text("¿Eliminar ${exercise.name}?") },
            text = { Text("Se borrará también todo su historial de series.") },
            confirmButton = {
                TextButton(onClick = { vm.delete(exercise); toDelete = null }) {
                    Text("ELIMINAR", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("CANCELAR", color = FpTextDim) } },
        )
    }
}

/** "TODOS · L M X J V S D" row. Today is marked with a yellow dot. */
@Composable
private fun DayPicker(
    selected: Int,
    today: DayOfWeek,
    counts: Map<DayOfWeek, Int>,
    onSelect: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DayPill("TODOS", selected == ALL_DAYS, dot = false, hasItems = true, Modifier.weight(1.7f)) { onSelect(ALL_DAYS) }
        WeekDays.all.forEach { d ->
            DayPill(
                label = WeekDays.letter(d),
                selected = selected == d.value,
                dot = d == today,
                hasItems = (counts[d] ?: 0) > 0,
                modifier = Modifier.weight(1f),
            ) { onSelect(d.value) }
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
            .background(if (selected) FpYellow else FpSurface)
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
private fun DayHeader(day: DayOfWeek?, isToday: Boolean, count: Int, onEdit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                when {
                    day == null -> "Todos los ejercicios"
                    isToday -> "Hoy · ${WeekDays.name(day)}"
                    else -> WeekDays.name(day)
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                if (count == 1) "1 ejercicio" else "$count ejercicios",
                color = FpTextDim,
                fontSize = 13.sp,
            )
        }
        if (day != null) {
            TextButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = null, tint = FpYellow, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("ORGANIZAR", color = FpYellow, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun ExerciseList(
    exercises: List<ExerciseSummary>,
    showDays: Boolean,
    markDoneToday: Boolean,
    today: LocalDate,
    onOpen: (Long) -> Unit,
    onLongClick: (Exercise) -> Unit,
) {
    val grouped = exercises.groupBy { it.exercise.muscleGroup }
        .toSortedMap(compareBy<String>({ MUSCLE_GROUPS.indexOf(it).let { i -> if (i < 0) 99 else i } }, { it }))
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        grouped.forEach { (group, list) ->
            item(key = "h-$group") { SectionLabel(group) }
            items(list, key = { it.exercise.id }) { summary ->
                ExerciseCard(
                    summary = summary,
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
    summary: ExerciseSummary,
    showDays: Boolean,
    doneToday: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val last = summary.lastWeek
    val prev = summary.previousWeek
    Row(
        modifier = Modifier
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
                    summary.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val subtitle = buildList {
                    if (showDays) add(WeekDays.label(summary.exercise.days) ?: "Sin día")
                    add(summary.lastDay?.let { "Último: ${Fmt.day(it)}" } ?: "Sin registros")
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
                                Text("✓ HECHO", color = FpBlack, fontWeight = FontWeight.Black, fontSize = 12.sp)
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
                    ExerciseType.WEIGHT -> Fmt.num(headline) to "KG MÁX"
                    ExerciseType.BODYWEIGHT -> "${headline.toInt()}" to "MEJOR SERIE"
                    ExerciseType.TIME -> Fmt.duration(headline.toInt()) to "MEJOR TIEMPO"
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
    day: DayOfWeek,
    exercises: List<Exercise>,
    onDismiss: () -> Unit,
    onConfirm: (Set<Long>) -> Unit,
    onCreateNew: () -> Unit,
) {
    var checked by remember(day) {
        mutableStateOf(exercises.filter { WeekDays.contains(it.days, day) }.map { it.id }.toSet())
    }
    val sorted = exercises.sortedWith(
        compareBy<Exercise>({ MUSCLE_GROUPS.indexOf(it.muscleGroup).let { i -> if (i < 0) 99 else i } }, { it.name.lowercase() }),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FpSurface,
        title = { Text("Ejercicios del ${WeekDays.name(day).lowercase()}") },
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
                            Text(ex.muscleGroup, color = FpTextDim, fontSize = 12.sp)
                        }
                    }
                }
                TextButton(onClick = onCreateNew) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = FpYellow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CREAR EJERCICIO NUEVO", color = FpYellow, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(checked) }) { Text("GUARDAR", color = FpYellow, fontWeight = FontWeight.Black) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR", color = FpTextDim) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, group: String, days: Int, type: ExerciseType) -> Unit,
    initialName: String = "",
    initialGroup: String = MUSCLE_GROUPS.first(),
    initialDays: Int = 0,
    initialType: ExerciseType = ExerciseType.WEIGHT,
    title: String = "Nuevo ejercicio",
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var group by rememberSaveable { mutableStateOf(initialGroup) }
    var days by rememberSaveable { mutableIntStateOf(initialDays) }
    var type by rememberSaveable { mutableStateOf(initialType) }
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
                    label = { Text("Nombre (p. ej. Press banca)") },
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
                Text("SE MIDE POR", color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseType.entries.forEach { t ->
                        FilterChip(selected = t == type, onClick = { type = t }, label = { Text(t.label) }, colors = chipColors)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("GRUPO MUSCULAR", color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MUSCLE_GROUPS.forEach { g ->
                        FilterChip(selected = g == group, onClick = { group = g }, label = { Text(g) }, colors = chipColors)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("DÍAS DE LA RUTINA", color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WeekDays.all.forEach { d ->
                        val on = WeekDays.contains(days, d)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(if (on) FpYellow else FpSurfaceHigh)
                                .clickable { days = WeekDays.toggle(days, d) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                WeekDays.letter(d),
                                color = if (on) FpBlack else Color.White,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, group, days, type) }, enabled = name.isNotBlank()) {
                Text("GUARDAR", color = if (name.isNotBlank()) FpYellow else FpTextDim)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCELAR", color = FpTextDim) } },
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ESTA SEMANA", color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(
                    buildList {
                        add(Fmt.count(summary.setsThisWeek, "serie", "series"))
                        add(Fmt.count(summary.daysThisWeek, "día", "días"))
                        if (summary.volumeThisWeek > 0) add("${Fmt.num(summary.volumeThisWeek)} kg")
                    }.joinToString("  ·  "),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                (summary.setsThisWeek - summary.setsLastWeek).let { diff ->
                    if (diff == 0) "= que la sem. pasada" else "${trendSymbol(trend)} ${if (diff > 0) "+" else "−"}${kotlin.math.abs(diff)} vs. sem. pasada"
                },
                color = trendColor(trend),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "Ocultar detalle" else "Ver detalle",
                tint = FpTextDim,
            )
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            Row {
                Text("GRUPO", color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("ESTA", color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(56.dp), textAlign = TextAlign.End)
                Text("PASADA", color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(64.dp), textAlign = TextAlign.End)
            }
            summary.groups
                .sortedWith(compareBy({ MUSCLE_GROUPS.indexOf(it.group).let { i -> if (i < 0) 99 else i } }, { it.group }))
                .forEach { g ->
                    val groupTrend = Progress.trend(g.setsThisWeek.toDouble(), g.setsLastWeek.toDouble())
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(g.group, color = Color.White, modifier = Modifier.weight(1f))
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
                    "Volumen (ejercicios con peso): ${Fmt.num(summary.volumeThisWeek)} kg esta semana · " +
                        "${Fmt.num(summary.volumeLastWeek)} kg la pasada",
                    color = FpTextDim,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
