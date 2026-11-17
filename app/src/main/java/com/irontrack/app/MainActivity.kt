package com.irontrack.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.irontrack.app.domain.WhatsNew
import com.irontrack.app.ui.bodyweight.BodyWeightScreen
import com.irontrack.app.ui.components.UpdateBanner
import com.irontrack.app.ui.detail.ExerciseDetailScreen
import com.irontrack.app.ui.exercises.ExercisesScreen
import com.irontrack.app.ui.settings.SettingsScreen
import com.irontrack.app.ui.theme.FpSurface
import com.irontrack.app.ui.theme.FpTextDim
import com.irontrack.app.ui.theme.FpYellow
import com.irontrack.app.ui.theme.IronTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val app = application as IronTrackApp

        // "What's new" after an update: notes bundled by the release workflow, shown once per version.
        val info = packageManager.getPackageInfo(packageName, 0)
        val versionCode = PackageInfoCompat.getLongVersionCode(info)
        val versionName = info.versionName.orEmpty()
        val notes = WhatsNew.clean(runCatching { assets.open("whatsnew.txt").bufferedReader().use { it.readText() } }.getOrNull())
        val showOnStart = savedInstanceState == null && WhatsNew.shouldShow(
            lastSeen = app.settings.lastSeenVersion,
            current = versionCode,
            freshInstall = info.firstInstallTime == info.lastUpdateTime,
            hasNotes = notes != null,
        )
        if (savedInstanceState == null && !showOnStart) app.settings.lastSeenVersion = versionCode

        setContent {
            IronTrackTheme {
                var whatsNewOpen by rememberSaveable { mutableStateOf(showOnStart) }
                Box(Modifier.fillMaxSize()) {
                    AppNavigation(
                        app = app,
                        versionName = versionName,
                        onShowWhatsNew = if (notes != null) ({ whatsNewOpen = true }) else null,
                    )
                    val updateState by app.updater.state.collectAsStateWithLifecycle()
                    UpdateBanner(
                        state = updateState,
                        onRetry = app.updater::retry,
                        onDismiss = app.updater::dismiss,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(12.dp),
                    )
                }
                if (whatsNewOpen && notes != null) {
                    WhatsNewDialog(versionName, notes) {
                        app.settings.lastSeenVersion = versionCode
                        whatsNewOpen = false
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Looks for a newer release on GitHub (at most once an hour) and installs it.
        (application as IronTrackApp).updater.onResume()
    }
}

@Composable
private fun WhatsNewDialog(versionName: String, notes: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FpSurface,
        title = { Text("Novedades de la versión $versionName") },
        text = {
            Text(notes, color = FpTextDim, modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()))
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("ENTENDIDO", color = FpYellow, fontWeight = FontWeight.Black) }
        },
    )
}

@Composable
private fun AppNavigation(app: IronTrackApp, versionName: String, onShowWhatsNew: (() -> Unit)?) {
    val repository = app.repository
    val nav = rememberNavController()
    // Screens read the weight unit when they are composed; going back recomposes them,
    // so a unit change in Settings is picked up everywhere.
    NavHost(navController = nav, startDestination = "exercises") {
        composable("exercises") {
            ExercisesScreen(
                repository = repository,
                onOpenExercise = { id -> nav.navigate("exercise/$id") },
                onOpenBodyWeight = { nav.navigate("bodyweight") },
                onOpenSettings = { nav.navigate("settings") },
            )
        }
        composable("bodyweight") {
            BodyWeightScreen(repository = repository, onBack = { nav.popBackStack() })
        }
        composable("settings") {
            SettingsScreen(
                settings = app.settings,
                versionName = versionName,
                onShowWhatsNew = onShowWhatsNew,
                onBack = { nav.popBackStack() },
            )
        }
        composable(
            route = "exercise/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            ExerciseDetailScreen(
                repository = repository,
                exerciseId = entry.arguments?.getLong("id") ?: 0L,
                onBack = { nav.popBackStack() },
            )
        }
    }
}
