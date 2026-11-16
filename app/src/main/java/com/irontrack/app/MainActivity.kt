package com.irontrack.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.irontrack.app.ui.detail.ExerciseDetailScreen
import com.irontrack.app.ui.exercises.ExercisesScreen
import com.irontrack.app.ui.theme.IronTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val repository = (application as IronTrackApp).repository
        setContent {
            IronTrackTheme { AppNavigation(repository) }
        }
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
