package com.irontrack.app.ui.components

import android.content.Intent
import com.irontrack.app.domain.tr
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.irontrack.app.ui.theme.FpBlack
import com.irontrack.app.ui.theme.FpSurface
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow
import com.irontrack.app.domain.I18n
import com.irontrack.app.domain.WhatsNew
import com.irontrack.app.update.UpdateState
import com.irontrack.app.update.release

/** Yellow banner shown while a new version is being downloaded or needs the user's attention. */
@Composable
fun UpdateBanner(
    state: UpdateState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showNotes by rememberSaveable { mutableStateOf(false) }
    val notes = WhatsNew.section(state.release?.second.orEmpty(), I18n.language)
    val (message, action) = when (state) {
        UpdateState.Idle, is UpdateState.Installing -> return
        is UpdateState.Downloading -> tr("Descargando la versión %s…", state.version) to null
        is UpdateState.NeedsPermission ->
            tr("Versión %s disponible. Permite a IronTrack instalar actualizaciones.", state.version) to
                (tr("PERMITIR") to {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            "package:${context.packageName}".toUri(),
                        ),
                    )
                })
        is UpdateState.ReadyToInstall -> tr("Versión %s lista para instalar.", state.version) to (tr("INSTALAR") to onRetry)
        is UpdateState.Failed -> state.message to (tr("REINTENTAR") to onRetry)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = FpYellow,
        contentColor = FpBlack,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state is UpdateState.Downloading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = FpBlack, strokeWidth = 2.dp)
            }
            Column(
                Modifier
                    .weight(1f)
                    .clickable(enabled = notes.isNotBlank()) { showNotes = true }
                    .padding(vertical = 8.dp),
            ) {
                Text(text = message, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                if (notes.isNotBlank()) {
                    Text(
                        tr("Ver novedades"),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                    )
                }
            }
            if (action != null) {
                TextButton(onClick = action.second) {
                    Text(action.first, color = FpBlack, fontWeight = FontWeight.Black)
                }
                TextButton(onClick = onDismiss) { Text("✕", color = FpBlack) }
            }
        }
    }

    if (showNotes) {
        AlertDialog(
            onDismissRequest = { showNotes = false },
            containerColor = FpSurface,
            title = { Text(tr("Novedades de la versión %s", state.release?.first.orEmpty())) },
            text = { Text(notes, color = FpTextDim) },
            confirmButton = {
                TextButton(onClick = { showNotes = false }) { Text(tr("CERRAR"), color = FpYellow) }
            },
        )
    }
}
