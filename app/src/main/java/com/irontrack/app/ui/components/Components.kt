package com.irontrack.app.ui.components

import androidx.compose.foundation.background
import com.irontrack.app.domain.tr
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irontrack.app.domain.Fmt
import com.irontrack.app.domain.Trend
import com.irontrack.app.ui.theme.FpSurfaceHigh
import com.irontrack.app.ui.theme.FpSurfaceHighest
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow
import com.irontrack.app.ui.theme.ProgressGreen
import com.irontrack.app.ui.theme.ProgressRed

/** "IRONTRACK" text logo with the second half in yellow. */
@Composable
fun BrandTitle() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("IRON", color = Color.White, fontWeight = FontWeight.Black, fontSize = 24.sp, letterSpacing = 1.sp)
        Text("TRACK", color = FpYellow, fontWeight = FontWeight.Black, fontSize = 24.sp, letterSpacing = 1.sp)
    }
}

fun trendColor(trend: Trend): Color = when (trend) {
    Trend.UP -> ProgressGreen
    Trend.DOWN -> ProgressRed
    Trend.SAME -> FpYellow
    Trend.NONE -> FpTextDim
}

fun trendSymbol(trend: Trend): String = when (trend) {
    Trend.UP -> "▲"
    Trend.DOWN -> "▼"
    Trend.SAME -> "="
    Trend.NONE -> "•"
}

/** Colored pill with an arrow and the difference, e.g. "▲ +5 kg". [unit] is a Metric unit ("kg" follows Settings). */
@Composable
fun TrendBadge(trend: Trend, diff: Double?, unit: String, modifier: Modifier = Modifier) {
    val color = trendColor(trend)
    val text = when {
        trend == Trend.NONE || diff == null -> tr("Sin comparar")
        else -> "${trendSymbol(trend)} ${Fmt.signedValue(diff, unit)}"
    }
    Box(
        modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
fun RoundButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, size: Int = 40) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = FpSurfaceHighest,
        modifier = modifier.size(size.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = FpYellow, fontWeight = FontWeight.Black, fontSize = 18.sp)
        }
    }
}

/**
 * Numeric field with − / + buttons. Accepts comma or dot as decimal separator.
 */
@Composable
fun StepperField(
    label: String,
    value: Double,
    step: Double,
    decimals: Boolean,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    min: Double = 0.0,
    max: Double = Double.MAX_VALUE,
) {
    val focus = LocalFocusManager.current
    // Reset whenever the stored value changes (e.g. after pressing +/−).
    var text by remember(value) { mutableStateOf(if (decimals) Fmt.input(value) else value.toInt().toString()) }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = FpTextDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.width(40.dp),
        )
        RoundButton("−", onClick = { onValueChange((value - step).coerceAtLeast(min)) })
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = text,
            onValueChange = { new ->
                val filtered = new.filter { it.isDigit() || (decimals && (it == ',' || it == '.')) }.take(6)
                text = filtered
                val parsed = Fmt.parse(filtered)
                if (parsed != null && parsed in min..max && parsed != value) {
                    onValueChange(if (decimals) parsed else parsed.toInt().toDouble())
                }
            },
            singleLine = true,
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            ),
            cursorBrush = SolidColor(FpYellow),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) { inner() }
            },
            modifier = Modifier
                .weight(1f)
                .height(40.dp)
                .background(FpSurfaceHigh, RoundedCornerShape(10.dp))
                .border(1.dp, FpSurfaceHighest, RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(8.dp))
        RoundButton("+", onClick = { onValueChange((value + step).coerceAtMost(max)) })
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = FpYellow,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.5.sp,
        modifier = modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
    )
}
