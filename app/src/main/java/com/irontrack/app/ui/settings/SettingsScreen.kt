package com.irontrack.app.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import com.irontrack.app.domain.RoutineDays
import com.irontrack.app.ui.theme.FpSurfaceHigh
import com.irontrack.app.ui.theme.Motion
import com.irontrack.app.domain.tr
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.irontrack.app.data.AppSettings
import com.irontrack.app.domain.Language
import com.irontrack.app.domain.WeightUnit
import com.irontrack.app.ui.theme.FpBlack
import com.irontrack.app.ui.theme.FpSurface
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    versionName: String,
    onShowWhatsNew: (() -> Unit)?,
    onLanguageChanged: () -> Unit,
    onBack: () -> Unit,
) {
    val unit by settings.weightUnit.collectAsStateWithLifecycle()
    val language by settings.language.collectAsStateWithLifecycle()
    val trainingDays by settings.trainingDays.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = FpBlack,
        topBar = {
            TopAppBar(
                title = { Text(tr("Ajustes"), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Volver"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = FpBlack),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(16.dp)) {
                Text(tr("DÍAS DE ENTRENAMIENTO"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("Días que entrenas a la semana, sin contar los de descanso. La pantalla principal muestra una pestaña por día."),
                    color = FpTextDim,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..RoutineDays.MAX).forEach { n ->
                        val on = n == trainingDays
                        Box(
                            Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(animateColorAsState(if (on) FpYellow else FpSurfaceHigh, Motion.fast(), label = "days").value)
                                .clickable(role = Role.RadioButton) { settings.setTrainingDays(n) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(n.toString(), color = if (on) FpBlack else Color.White, fontWeight = FontWeight.Black)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("Los ejercicios de los días que quites no se borran: siguen en TODOS."),
                    color = FpTextDim,
                    fontSize = 12.sp,
                )
            }

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(vertical = 8.dp)) {
                Text(
                    tr("UNIDAD DE PESO"),
                    color = FpTextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                WeightUnit.entries.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) { settings.setWeightUnit(option) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option == unit,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = FpYellow),
                            modifier = Modifier.padding(8.dp),
                        )
                        Text(option.label, color = Color.White)
                    }
                }
                Text(
                    tr("Los pesos se guardan siempre en kg; esto solo cambia cómo se muestran y se escriben."),
                    color = FpTextDim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(vertical = 8.dp)) {
                Text(
                    tr("IDIOMA"),
                    color = FpTextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                Language.entries.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) {
                                if (option != language) {
                                    settings.setLanguage(option)
                                    onLanguageChanged()
                                }
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = option == language,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = FpYellow),
                            modifier = Modifier.padding(8.dp),
                        )
                        // Each language is named in its own language.
                        Text(option.label, color = Color.White)
                    }
                }
            }

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(FpSurface).padding(16.dp)) {
                Text(tr("VERSIÓN"), color = FpTextDim, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(4.dp))
                Text("IronTrack $versionName", color = Color.White, fontWeight = FontWeight.Bold)
                if (onShowWhatsNew != null) {
                    TextButton(onClick = onShowWhatsNew, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text(tr("VER NOVEDADES DE ESTA VERSIÓN"), color = FpYellow, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
