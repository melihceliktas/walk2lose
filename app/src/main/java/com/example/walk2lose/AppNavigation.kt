package com.example.walk2lose

import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.walk2lose.social.ChatScreen
import com.example.walk2lose.social.DuelWaitingScreen
import com.example.walk2lose.social.DuelsScreen
import com.example.walk2lose.social.SocialScreen
import com.example.walk2lose.social.SocialViewModel
import com.example.walk2lose.ui.components.Walk2LoseAnimatedLogo
import com.example.walk2lose.ui.components.rememberAdaptiveWindowInfo
import com.example.walk2lose.ui.theme.CoralSecondary
import com.google.firebase.auth.FirebaseAuth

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
    val socialViewModel: SocialViewModel = viewModel()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val matchesTab: (String) -> Boolean = { tabRoute ->
        currentRoute == tabRoute || (tabRoute == "social" && currentRoute == "social?tab={tab}")
    }
    val showTopLevelNav = bottomTabs.any { matchesTab(it.route) }
    val windowInfo = rememberAdaptiveWindowInfo()
    val showRail = showTopLevelNav && windowInfo.useNavigationRail
    val showBottomBar = showTopLevelNav && !windowInfo.useNavigationRail

    val duels by socialViewModel.duels.collectAsState()
    val friendships by socialViewModel.friendships.collectAsState()
    val myUid = socialViewModel.currentUid.orEmpty()
    val incomingOfferCount = remember(duels, myUid) {
        if (myUid.isBlank()) 0 else duels.count { it.status == "pending" && it.opponentUid == myUid }
    }
    val incomingFriendReqCount = remember(friendships, myUid) {
        if (myUid.isBlank()) 0 else friendships.count { it.status == "pending" && it.addresseeUid == myUid }
    }

    LaunchedEffect(currentRoute) {
        if (FirebaseAuth.getInstance().currentUser != null) {
            socialViewModel.startSocialListeners()
        }
    }

    val onSelectTab: (String) -> Unit = { route ->
        if (!matchesTab(route)) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val tabIcon: @Composable (BottomNavTab) -> Unit = { tab ->
        val badgeCount = when (tab.route) {
            "duels" -> incomingOfferCount
            "social" -> incomingFriendReqCount
            else -> 0
        }
        if (badgeCount > 0) {
            BadgedBox(
                badge = {
                    Badge(containerColor = CoralSecondary) {
                        Text(if (badgeCount > 9) "9+" else "$badgeCount")
                    }
                }
            ) {
                Icon(tab.icon, contentDescription = tab.label)
            }
        } else {
            Icon(tab.icon, contentDescription = tab.label)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (showRail) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding(),
                header = {
                    ColumnSpacerHeader()
                }
            ) {
                bottomTabs.forEach { tab ->
                    val selected = matchesTab(tab.route)
                    NavigationRailItem(
                        selected = selected,
                        onClick = { onSelectTab(tab.route) },
                        icon = { tabIcon(tab) },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
            VerticalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            )
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = matchesTab(tab.route)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onSelectTab(tab.route) },
                                icon = { tabIcon(tab) },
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
                        MainScreen(
                            navController = navController,
                            socialViewModel = socialViewModel
                        )
                    }

                    composable(
                        route = "social?tab={tab}",
                        arguments = listOf(
                            navArgument("tab") {
                                type = NavType.IntType
                                defaultValue = 0
                            }
                        ),
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(180)) }
                    ) { entry ->
                        val tab = entry.arguments?.getInt("tab") ?: 0
                        SocialScreen(
                            navController = navController,
                            initialTab = tab,
                            socialViewModel = socialViewModel
                        )
                    }

                    composable(
                        route = "duels",
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(180)) }
                    ) {
                        DuelsScreen(
                            navController = navController,
                            socialViewModel = socialViewModel
                        )
                    }

                    composable(
                        route = "duel_lobby/{duelId}",
                        arguments = listOf(
                            navArgument("duelId") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val duelId = entry.arguments?.getString("duelId") ?: ""
                        DuelWaitingScreen(
                            duelId = duelId,
                            navController = navController,
                            socialViewModel = socialViewModel
                        )
                    }

                    composable(
                        route = "profile",
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(180)) }
                    ) {
                        ProfileScreen(
                            navController = navController,
                            socialViewModel = socialViewModel
                        )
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
                        ChatScreen(
                            roomId = roomId,
                            roomTitle = title,
                            navController = navController,
                            socialViewModel = socialViewModel
                        )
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
                            socialViewModel = socialViewModel,
                            navController = navController
                        )
                    }

                    composable(
                        route = "finish/{steps}/{calories}/{duration}?duelId={duelId}",
                        arguments = listOf(
                            navArgument("steps") { type = NavType.IntType },
                            navArgument("calories") { type = NavType.IntType },
                            navArgument("duration") { type = NavType.StringType },
                            navArgument("duelId") {
                                type = NavType.StringType
                                defaultValue = ""
                            }
                        )
                    ) { entry ->
                        val steps = entry.arguments?.getInt("steps") ?: 0
                        val calories = entry.arguments?.getInt("calories") ?: 0
                        val duration = entry.arguments?.getString("duration") ?: "00:00"
                        val duelId = entry.arguments?.getString("duelId") ?: ""
                        FinishScreen(
                            navController = navController,
                            steps = steps,
                            calories = calories,
                            duration = duration,
                            duelId = duelId,
                            socialViewModel = socialViewModel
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
                            navController = navController,
                            socialViewModel = socialViewModel
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnSpacerHeader() {
    Spacer(modifier = Modifier.height(10.dp))
    Walk2LoseAnimatedLogo(size = 36.dp, animate = false)
    Spacer(modifier = Modifier.height(16.dp))
}
