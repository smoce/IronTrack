package com.irontrack.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.irontrack.app.ui.bodyweight.BodyWeightScreen
import com.irontrack.app.ui.detail.ExerciseDetailScreen
import com.irontrack.app.ui.exercises.ExercisesScreen
import com.irontrack.app.ui.components.UpdateBanner
import com.irontrack.app.ui.theme.IronTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val app = application as IronTrackApp
        setContent {
            IronTrackTheme {
                Box(Modifier.fillMaxSize()) {
                    AppNavigation(app.repository)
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
private fun AppNavigation(repository: com.irontrack.app.data.GymRepository) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "exercises") {
        composable("exercises") {
            ExercisesScreen(
                repository = repository,
                onOpenExercise = { id -> nav.navigate("exercise/$id") },
                onOpenBodyWeight = { nav.navigate("bodyweight") },
            )
        }
        composable("bodyweight") {
            BodyWeightScreen(repository = repository, onBack = { nav.popBackStack() })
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
