package com.example.walk2lose

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val startDestination = remember {
        if (FirebaseAuth.getInstance().currentUser != null) "main" else "login"
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable("login") {
            LoginScreen(navController)
        }
        composable("registration") {
            RegistrationScreen(navController)
        }
        composable("main") {
            MainScreen(navController = navController)
        }
        composable(
            route = "challenge/{steps}/{isRoundTrip}",
            arguments = listOf(
                navArgument("steps") { type = NavType.IntType },
                navArgument("isRoundTrip") {
                    type = NavType.BoolType
                    defaultValue = true
                }
            )
        ) { backStackEntry ->
            val steps = backStackEntry.arguments?.getInt("steps") ?: 3000
            val isRoundTrip = backStackEntry.arguments?.getBoolean("isRoundTrip") ?: true
            ChallengeScreen(
                selectedSteps = steps,
                isRoundTrip = isRoundTrip,
                navController = navController
            )
        }
        composable(
            route = "finish/{steps}/{calories}/{duration}",
            arguments = listOf(
                navArgument("steps") { type = NavType.IntType },
                navArgument("calories") { type = NavType.IntType },
                navArgument("duration") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val steps = backStackEntry.arguments?.getInt("steps") ?: 0
            val calories = backStackEntry.arguments?.getInt("calories") ?: 0
            val duration = backStackEntry.arguments?.getString("duration") ?: "00:00"
            FinishScreen(
                navController = navController,
                steps = steps,
                calories = calories,
                duration = duration
            )
        }
        composable(
            route = "incomplete/{steps}/{calories}/{duration}",
            arguments = listOf(
                navArgument("steps") { type = NavType.IntType },
                navArgument("calories") { type = NavType.IntType },
                navArgument("duration") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val steps = backStackEntry.arguments?.getInt("steps") ?: 0
            val calories = backStackEntry.arguments?.getInt("calories") ?: 0
            val duration = backStackEntry.arguments?.getString("duration") ?: "00:00"
            IncompleteScreen(
                steps = steps,
                calories = calories,
                duration = duration,
                navController = navController
            )
        }
        composable("profile") {
            ProfileScreen(navController)
        }
        composable("edit_profile") {
            EditProfileScreen(navController)
        }
    }
}
