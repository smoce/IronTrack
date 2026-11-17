package com.irontrack.app.ui.bodyweight

import androidx.compose.foundation.background
import com.irontrack.app.ui.theme.Motion
import com.irontrack.app.domain.tr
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.irontrack.app.data.BodyWeight
import com.irontrack.app.data.GymRepository
import com.irontrack.app.domain.Fmt
import com.irontrack.app.domain.Units
import com.irontrack.app.domain.Validation
import com.irontrack.app.ui.components.SectionLabel
import com.irontrack.app.ui.components.StepperField
import com.irontrack.app.ui.detail.LineChartCard
import com.irontrack.app.ui.theme.FpBlack
import com.irontrack.app.ui.theme.FpSurface
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow
import com.irontrack.app.ui.theme.ProgressGreen
import com.irontrack.app.ui.theme.ProgressRed
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val CHART_ENTRIES = 30
private const val DEFAULT_KG = 70.0

class BodyWeightViewModel(private val repository: GymRepository) : ViewModel() {

    /** Ascending by day; null while loading. */
    val entries: StateFlow<List<BodyWeight>?> = repository.bodyWeights
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveToday(kg: Double) {
        viewModelScope.launch { repository.setBodyWeight(LocalDate.now(), kg) }
    }

    fun delete(entry: BodyWeight) {
        viewModelScope.launch { repository.deleteBodyWeight(LocalDate.ofEpochDay(entry.epochDay)) }
    }

    companion object {
        fun factory(repository: GymRepository) = viewModelFactory {
            initializer { BodyWeightViewModel(repository) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyWeightScreen(repository: GymRepository, onBack: () -> Unit) {
    val vm: BodyWeightViewModel = viewModel(factory = BodyWeightViewModel.factory(repository))
    val entries by vm.entries.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = FpBlack,
        topBar = {
            TopAppBar(
                title = { Text(tr("Peso corporal"), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Volver"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FpBlack),
            )
        },
    ) { padding ->
        val list = entries
        if (list == null) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { CircularProgressIndicator(color = FpYellow) }
            return@Scaffold
        }
        val todayEpoch = LocalDate.now().toEpochDay()
        val todayEntry = list.lastOrNull { it.epochDay == todayEpoch }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { TodayCard(initialKg = todayEntry?.kg ?: list.lastOrNull()?.kg ?: DEFAULT_KG, updating = todayEntry != null, onSave = vm::saveToday) }

            if (list.isNotEmpty()) {
                item { SummaryCard(list) }
            }
            if (list.size >= 2) {
                item {
                    val shown = list.takeLast(CHART_ENTRIES)
                    LineChartCard(
                        title = tr("PESO · ÚLTIMOS %s REGISTROS", shown.size),
                        dates = shown.map { LocalDate.ofEpochDay(it.epochDay) },
                        values = shown.map { Units.toDisplay(it.kg) },
                    )
                }
            }
            if (list.isNotEmpty()) {
                item { SectionLabel(tr("Historial")) }
                val rows = list.reversed()
                items(rows, key = { it.epochDay }) { entry ->
                    val index = rows.indexOf(entry)
                    Box(Modifier.animateItem(placementSpec = Motion.placement)) {
                        EntryRow(entry, previous = rows.getOrNull(index + 1), onDelete = { vm.delete(entry) })
                    }
                }
            } else {
                item {
                    Text(
                        tr(
                            "Registra tu peso de vez en cuando (por ejemplo, una vez por semana, en ayunas) para ver su " +
                                "evolución y tu fuerza relativa en cada ejercicio.",
                        ),
                        color = FpTextDim,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayCard(initialKg: Double, updating: Boolean, onSave: (Double) -> Unit) {
    // Edited in the chosen unit, saved in kg.
    var shown by rememberSaveable(initialKg) { mutableDoubleStateOf(Math.round(Units.toDisplay(initialKg) * 10) / 10.0) }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(tr("HOY"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        StepperField(
            label = Units.symbol.uppercase(),
            value = shown,
            step = 0.1,
            decimals = true,
            min = Units.toDisplay(Validation.MIN_BODY_WEIGHT_KG),
            max = Units.toDisplay(Validation.MAX_BODY_WEIGHT_KG),
            onValueChange = { shown = Math.round(it * 10) / 10.0 },
        )
        Button(
            onClick = { onSave(Units.fromDisplay(shown)) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FpYellow, contentColor = FpBlack),
        ) { Text(tr(if (updating) "ACTUALIZAR PESO DE HOY" else "GUARDAR PESO DE HOY"), fontWeight = FontWeight.Black) }
    }
}

@Composable
private fun SummaryCard(entries: List<BodyWeight>) {
    val latest = entries.last()
    val first = entries.first()
    val monthAgo = entries.lastOrNull { it.epochDay <= latest.epochDay - 30 }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Change(tr("ACTUAL"), Fmt.bodyWeight(latest.kg), null)
        Change(tr("VS. HACE 1 MES"), monthAgo?.let { Fmt.signedValue(latest.kg - it.kg, "kg") } ?: "—", monthAgo?.let { latest.kg - it.kg })
        Change(tr("VS. INICIO"), if (entries.size > 1) Fmt.signedValue(latest.kg - first.kg, "kg") else "—", null)
    }
}

@Composable
private fun Change(label: String, value: String, diff: Double?) {
    Column {
        Text(label, color = FpTextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(
            value,
            color = if (diff == null) FpYellow else Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
        )
    }
}

@Composable
private fun EntryRow(entry: BodyWeight, previous: BodyWeight?, onDelete: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FpSurface).padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(Fmt.day(LocalDate.ofEpochDay(entry.epochDay)), color = Color.White, modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(Fmt.bodyWeight(entry.kg), color = FpYellow, fontWeight = FontWeight.Black)
            if (previous != null) {
                val diff = entry.kg - previous.kg
                // Neutral colours: gaining or losing weight is not good or bad by itself.
                Text(Fmt.signedValue(diff, "kg"), color = if (diff > 0) ProgressGreen.copy(alpha = 0.8f) else if (diff < 0) ProgressRed.copy(alpha = 0.8f) else FpTextDim, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.padding(start = 4.dp))
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = tr("Borrar registro"), tint = FpTextDim)
        }
    }
}
