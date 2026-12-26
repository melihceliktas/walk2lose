package com.example.walk2lose

import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.walk2lose.social.ChatScreen
import com.example.walk2lose.social.DuelsScreen
import com.example.walk2lose.social.SocialScreen

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomNavTab("main", "Keşfet", Icons.Default.Explore),
    BottomNavTab("social", "Topluluk", Icons.Default.Groups),
    BottomNavTab("duels", "Düello", Icons.Default.Bolt),
    BottomNavTab("profile", "Profil", Icons.Default.Person)
)

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            NavHost(
                navController = navController,
                startDestination = "splash",
                enterTransition = { fadeIn(tween(260)) + slideInHorizontally(tween(280)) { it / 14 } },
                exitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(240)) { -it / 16 } },
                popEnterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(260)) { -it / 16 } },
                popExitTransition = { fadeOut(tween(200)) + slideOutHorizontally(tween(240)) { it / 14 } }
            ) {
                composable(
                    route = "splash",
                    enterTransition = { fadeIn(tween(200)) },
                    exitTransition = { fadeOut(tween(300)) }
                ) {
                    SplashScreen(navController)
                }

                composable(
                    route = "onboarding?fromProfile={fromProfile}",
                    arguments = listOf(
                        navArgument("fromProfile") {
                            type = NavType.BoolType
                            defaultValue = false
                        }
                    )
                ) { entry ->
                    val fromProfile = entry.arguments?.getBoolean("fromProfile") ?: false
                    OnboardingScreen(navController = navController, fromProfile = fromProfile)
                }

                composable("login") {
                    LoginScreen(navController)
                }

                composable("registration") {
                    RegistrationScreen(navController)
                }

                composable(
                    route = "main",
                    enterTransition = { fadeIn(tween(220)) },
                    exitTransition = { fadeOut(tween(180)) }
                ) {
                    MainScreen(navController = navController)
                }

                composable(
                    route = "social",
                    enterTransition = { fadeIn(tween(220)) },
                    exitTransition = { fadeOut(tween(180)) }
                ) {
                    SocialScreen(navController = navController)
                }

                composable(
                    route = "duels",
                    enterTransition = { fadeIn(tween(220)) },
                    exitTransition = { fadeOut(tween(180)) }
                ) {
                    DuelsScreen(navController = navController)
                }

                composable(
                    route = "profile",
                    enterTransition = { fadeIn(tween(220)) },
                    exitTransition = { fadeOut(tween(180)) }
                ) {
                    ProfileScreen(navController)
                }

                composable("edit_profile") {
                    EditProfileScreen(navController)
                }

                composable(
                    route = "chat/{roomId}/{roomTitle}",
                    arguments = listOf(
                        navArgument("roomId") { type = NavType.StringType },
                        navArgument("roomTitle") { type = NavType.StringType }
                    )
                ) { entry ->
                    val roomId = entry.arguments?.getString("roomId") ?: "global_lounge"
                    val title = Uri.decode(entry.arguments?.getString("roomTitle") ?: "Sohbet")
                    ChatScreen(roomId = roomId, roomTitle = title, navController = navController)
                }

                composable(
                    route = "challenge/{steps}/{isRoundTrip}?duelId={duelId}",
                    arguments = listOf(
                        navArgument("steps") { type = NavType.IntType },
                        navArgument("isRoundTrip") {
                            type = NavType.BoolType
                            defaultValue = true
                        },
                        navArgument("duelId") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { entry ->
                    val steps = entry.arguments?.getInt("steps") ?: 3000
                    val isRoundTrip = entry.arguments?.getBoolean("isRoundTrip") ?: true
                    val duelId = entry.arguments?.getString("duelId") ?: ""
                    ChallengeScreen(
                        selectedSteps = steps,
                        isRoundTrip = isRoundTrip,
                        duelId = duelId,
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
                ) { entry ->
                    val steps = entry.arguments?.getInt("steps") ?: 0
                    val calories = entry.arguments?.getInt("calories") ?: 0
                    val duration = entry.arguments?.getString("duration") ?: "00:00"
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
                ) { entry ->
                    val steps = entry.arguments?.getInt("steps") ?: 0
                    val calories = entry.arguments?.getInt("calories") ?: 0
                    val duration = entry.arguments?.getString("duration") ?: "00:00"
                    IncompleteScreen(
                        steps = steps,
                        calories = calories,
                        duration = duration,
                        navController = navController
                    )
                }
            }
        }
    }
}
