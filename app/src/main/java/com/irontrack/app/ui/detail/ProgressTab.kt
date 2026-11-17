package com.irontrack.app.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import com.irontrack.app.domain.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irontrack.app.domain.ExerciseType
import com.irontrack.app.domain.Fmt
import com.irontrack.app.domain.Metric
import com.irontrack.app.domain.Progress
import com.irontrack.app.domain.RecordEntry
import com.irontrack.app.domain.Reference
import com.irontrack.app.domain.Trend
import com.irontrack.app.domain.Units
import com.irontrack.app.domain.WeekStats
import com.irontrack.app.ui.components.SectionLabel
import com.irontrack.app.ui.components.TrendBadge
import com.irontrack.app.ui.components.trendColor
import com.irontrack.app.ui.components.trendSymbol
import com.irontrack.app.ui.theme.FpBlack
import com.irontrack.app.ui.theme.FpSurface
import com.irontrack.app.ui.theme.FpSurfaceHigh
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow
import java.time.LocalDate

private const val CHART_WEEKS = 12

@Composable
fun ProgressTab(weeks: List<WeekStats>, records: List<RecordEntry>, type: ExerciseType, bodyWeight: Double?) {
    if (weeks.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
            Text(
                tr("Registra series y márcalas como hechas (✓) para ver tu progreso semana a semana."),
                color = FpTextDim,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    var selected by rememberSaveable { mutableStateOf(type.primaryMetric) }
    // The exercise type may have changed since the metric was picked.
    val metric = if (selected in type.metrics) selected else type.primaryMetric
    var reference by rememberSaveable { mutableStateOf(Reference.PREVIOUS) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ChipRow(type.metrics, metric, { it.label(type) }) { selected = it }
        }
        item { ComparisonCard(weeks, metric, type, reference) { reference = it } }
        item {
            val shown = weeks.takeLast(CHART_WEEKS)
            LineChartCard(
                title = "${metric.label(type).uppercase()} · " +
                    if (shown.size == 1) tr("ÚLTIMA SEMANA") else tr("ÚLTIMAS %s SEMANAS", shown.size),
                dates = shown.map { it.weekStart },
                // Weights are charted in the chosen unit.
                values = shown.map { week ->
                    metric.of(week).let { if (metric.unit(type) == "kg") Units.toDisplay(it) else it }
                },
            )
        }
        val oneRm = weeks.last().bestOneRm
        if (type == ExerciseType.WEIGHT && bodyWeight != null && oneRm > 0) {
            item { RelativeStrengthCard(oneRm, bodyWeight) }
        }
        if (records.isNotEmpty()) {
            item { SectionLabel(tr("Récords personales")) }
            item { RecordsCard(records, type) }
        }
        item { SectionLabel(tr("Semana a semana")) }
        val rows = weeks.reversed()
        items(rows.size) { i ->
            val week = rows[i]
            val prev = rows.getOrNull(i + 1)
            WeekRow(week, prev, metric, type)
        }
    }
}

@Composable
private fun <T> ChipRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = FpYellow,
                    selectedLabelColor = FpBlack,
                    labelColor = Color.White,
                ),
            )
        }
    }
}

@Composable
private fun ComparisonCard(
    weeks: List<WeekStats>,
    metric: Metric,
    type: ExerciseType,
    reference: Reference,
    onReference: (Reference) -> Unit,
) {
    val current = weeks.last()
    val ref = Progress.reference(weeks, reference)
    val currentValue = metric.of(current)
    val refValue = ref?.let(metric::of)
    val trend = Progress.trend(currentValue, refValue)
    val pct = refValue?.let { Progress.percent(currentValue, it) }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(16.dp),
    ) {
        Text(tr("COMPARAR CON"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        ChipRow(Reference.entries, reference, { it.label }, onReference)
        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(Fmt.week(current.weekStart).uppercase(), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text(
                    metric.format(currentValue, type),
                    color = FpYellow,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    (ref?.let { Fmt.week(it.weekStart) } ?: reference.label).uppercase(),
                    color = FpTextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    refValue?.let { metric.format(it, type) } ?: "—",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrendBadge(trend, refValue?.let { currentValue - it }, metric.unit(type))
            if (pct != null) {
                Text(
                    "  ${if (pct >= 0) "+" else "−"}${Fmt.num(kotlin.math.abs(pct))} %",
                    color = trendColor(trend),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            when (trend) {
                Trend.UP -> tr("💪 ¡Estás progresando! Sigue así.")
                Trend.SAME -> tr("Te mantienes. Prueba a subir un poco el peso o las reps.")
                Trend.DOWN -> tr("Has bajado respecto a esa semana. ¡A recuperar!")
                Trend.NONE -> if (weeks.size < 2) {
                    tr("Necesitas al menos dos semanas con registros para comparar.")
                } else {
                    tr("No hay registros tan antiguos para esta comparación.")
                }
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
    }
}

/** Line chart of [values] over [dates] (same size, ascending), with a title. Also used for body weight. */
@Composable
fun LineChartCard(title: String, dates: List<LocalDate>, values: List<Double>) {
    if (values.isEmpty()) return
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = FpTextDim, fontSize = 10.sp)

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(16.dp),
    ) {
        Text(
            title,
            color = FpTextDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(12.dp))
        val reveal = remember(values) { Animatable(0f) }
        LaunchedEffect(values) { reveal.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        Canvas(Modifier.fillMaxWidth().height(180.dp)) {
            val leftPad = 44.dp.toPx()
            val bottomPad = 20.dp.toPx()
            val topPad = 8.dp.toPx()
            val chartW = size.width - leftPad
            val chartH = size.height - bottomPad - topPad

            val (minV, maxV) = niceRange(values.min(), values.max())

            // Points rise from the bottom of the chart to their value while [reveal] goes 0 → 1.
            fun y(v: Double) = topPad + chartH - ((v - minV) / (maxV - minV) * chartH).toFloat() * reveal.value
            fun x(i: Int) = if (values.size == 1) leftPad + chartW / 2 else leftPad + chartW * i / (values.size - 1)

            // Grid lines and Y-axis labels
            for (k in 0..3) {
                val v = minV + (maxV - minV) * k / 3
                val yy = y(v)
                drawLine(FpSurfaceHigh, Offset(leftPad, yy), Offset(size.width, yy), strokeWidth = 1.dp.toPx())
                val layout = measurer.measure(Fmt.num(v), labelStyle)
                drawText(layout, topLeft = Offset(0f, yy - layout.size.height / 2))
            }

            // Area under the curve + line
            val line = Path()
            values.forEachIndexed { i, v -> if (i == 0) line.moveTo(x(i), y(v)) else line.lineTo(x(i), y(v)) }
            if (values.size > 1) {
                val area = Path().apply {
                    addPath(line)
                    lineTo(x(values.lastIndex), topPad + chartH)
                    lineTo(x(0), topPad + chartH)
                    close()
                }
                drawPath(
                    area,
                    Brush.verticalGradient(listOf(FpYellow.copy(alpha = 0.35f), Color.Transparent), startY = topPad, endY = topPad + chartH),
                )
                drawPath(line, FpYellow, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            values.forEachIndexed { i, v ->
                drawCircle(FpBlack, radius = 6.dp.toPx(), center = Offset(x(i), y(v)))
                drawCircle(FpYellow, radius = 4.dp.toPx(), center = Offset(x(i), y(v)))
            }

            // X-axis labels: first and last date
            val first = measurer.measure(Fmt.short(dates.first()), labelStyle)
            drawText(first, topLeft = Offset((x(0) - first.size.width / 2).coerceAtLeast(leftPad), size.height - first.size.height))
            if (dates.size > 1) {
                val last = measurer.measure(Fmt.short(dates.last()), labelStyle)
                drawText(last, topLeft = Offset(size.width - last.size.width, size.height - last.size.height))
            }
        }
    }
}

/**
 * Y-axis range split into 3 intervals of a "round" size (1, 2, 2.5, 5 × 10ⁿ),
 * so labels read e.g. 38 · 40 · 42 · 44 instead of 39.67 · 41.33…
 */
internal fun niceRange(rawMin: Double, rawMax: Double): Pair<Double, Double> {
    val span = (rawMax - rawMin).takeIf { it > 0 } ?: maxOf(rawMax * 0.1, 1.0)
    var magnitude = Math.pow(10.0, Math.floor(Math.log10(span / 3)))
    while (true) {
        for (m in doubleArrayOf(1.0, 2.0, 2.5, 5.0)) {
            val step = m * magnitude
            val lo = (Math.floor(rawMin / step) * step).let { if (it == rawMin && it - step >= 0) it - step else it }
            val hi = lo + step * 3
            if (hi > rawMax) return lo to hi
        }
        magnitude *= 10
    }
}

@Composable
private fun WeekRow(week: WeekStats, previous: WeekStats?, metric: Metric, type: ExerciseType) {
    val value = metric.of(week)
    val prevValue = previous?.let(metric::of)
    val trend = Progress.trend(value, prevValue)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(FpSurface).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(Fmt.week(week.weekStart), style = MaterialTheme.typography.titleMedium)
            Text(
                "${Fmt.count(week.trainingDays, tr("día"), tr("días"))} · ${Fmt.count(week.totalSets, tr("serie"), tr("series"))} · " +
                    if (type.isTimed) Fmt.duration(week.totalReps) else "${week.totalReps} reps",
                color = FpTextDim,
                fontSize = 12.sp,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(metric.format(value, type), color = Color.White, fontWeight = FontWeight.Black, fontSize = 17.sp)
            if (prevValue != null) {
                Text(
                    "${trendSymbol(trend)} ${Fmt.signedValue(value - prevValue, metric.unit(type))}",
                    color = trendColor(trend),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun RecordsCard(records: List<RecordEntry>, type: ExerciseType) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(vertical = 6.dp),
    ) {
        records.forEach { record ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🏆", fontSize = 18.sp)
                Spacer(Modifier.padding(start = 12.dp))
                Column(Modifier.weight(1f)) {
                    Text(record.type.label(type), color = Color.White, fontWeight = FontWeight.Bold)
                    Text(Fmt.day(record.day), color = FpTextDim, fontSize = 12.sp)
                }
                Text(record.type.format(record.value, type), color = FpYellow, fontWeight = FontWeight.Black, fontSize = 16.sp)
            }
        }
    }
}

/** Latest week's estimated 1RM divided by the user's body weight. */
@Composable
private fun RelativeStrengthCard(oneRm: Double, bodyWeight: Double) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(16.dp),
    ) {
        Text(tr("FUERZA RELATIVA"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(6.dp))
        Text("${Fmt.num(oneRm / bodyWeight)} ×", color = FpYellow, fontSize = 32.sp, fontWeight = FontWeight.Black)
        Text(
            tr("Tu 1RM estimado de la última semana (%s) entre tu peso corporal (%s).", Fmt.weight(oneRm), Fmt.bodyWeight(bodyWeight)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
    }
}
