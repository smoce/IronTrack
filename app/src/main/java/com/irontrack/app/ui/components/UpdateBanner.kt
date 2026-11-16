package com.irontrack.app.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.irontrack.app.ui.theme.FpBlack
import com.irontrack.app.ui.theme.FpYellow
import com.irontrack.app.update.UpdateState

/** Yellow banner shown while a new version is being downloaded or needs the user's attention. */
@Composable
fun UpdateBanner(
    state: UpdateState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val (message, action) = when (state) {
        UpdateState.Idle, is UpdateState.Installing -> return
        is UpdateState.Downloading -> "Descargando la versión ${state.version}…" to null
        is UpdateState.NeedsPermission ->
            "Versión ${state.version} disponible. Permite a IronTrack instalar actualizaciones." to
                ("PERMITIR" to {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            "package:${context.packageName}".toUri(),
                        ),
                    )
                })
        is UpdateState.ReadyToInstall -> "Versión ${state.version} lista para instalar." to ("INSTALAR" to onRetry)
        is UpdateState.Failed -> state.message to ("REINTENTAR" to onRetry)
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
            Text(
                text = message,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            if (action != null) {
                TextButton(onClick = action.second) {
                    Text(action.first, color = FpBlack, fontWeight = FontWeight.Black)
                }
                TextButton(onClick = onDismiss) { Text("✕", color = FpBlack) }
            }
        }
    }
}
