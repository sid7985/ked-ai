package com.arkai.aria.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaBottomNav
import com.arkai.aria.ui.splash.SplashScreen
import com.arkai.aria.ui.onboarding.OnboardingCarouselScreen
import com.arkai.aria.ui.onboarding.PermissionSetupScreen
import com.arkai.aria.ui.onboarding.QuickPersonalizationScreen
import com.arkai.aria.ui.chat.ChatScreen
import com.arkai.aria.ui.routines.RoutinesScreen
import com.arkai.aria.ui.insights.InsightsScreen
import com.arkai.aria.ui.planner.DayPlannerSheet
import com.arkai.aria.ui.health.HealthDashboardScreen
import com.arkai.aria.ui.memory.MemoryScreen
import com.arkai.aria.ui.notifications.NotificationsScreen
import com.arkai.aria.ui.settings.SettingsScreen
import com.arkai.aria.ui.settings.ApiKeySetupScreen
import com.arkai.aria.ui.audit.AuditLogScreen
import com.arkai.aria.ui.tasks.TasksScreen
import com.arkai.aria.ui.search.WebSearchScreen
import com.arkai.aria.browser.BrowserScreen
import com.arkai.aria.ui.mcp.McpSettingsScreen
import com.arkai.aria.ui.today.AriaTodayScreen

/**
 * Root navigation graph for ARIA.
 *
 * Structure:
 * - Onboarding flow (splash → carousel → permissions → personalization)
 * - Main shell with bottom nav (home, chat, routines, insights)
 * - Secondary screens pushed on top of main shell
 */
@Composable
fun AriaNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val chatViewModel: com.arkai.aria.ui.chat.ChatViewModel = androidx.hilt.navigation.compose.hiltViewModel()
    val agentState by chatViewModel.agentState.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Screens that show the bottom navigation bar
    val bottomNavScreens = setOf(
        Screen.Home.route,
        Screen.Chat.route,
        Screen.Tasks.route,
        Screen.Routines.route,
        Screen.HealthDashboard.route,
        Screen.Browser.route,
        Screen.Settings.route,
    )

    val showBottomNav = currentRoute != null && (
        currentRoute in bottomNavScreens ||
        currentRoute.startsWith("chat") ||
        currentRoute == Screen.Home.route
    )

    Scaffold(
        bottomBar = {
            if (showBottomNav) {
                AriaBottomNav(
                    currentRoute = currentRoute ?: Screen.Home.route,
                    onNavigate = { screen ->
                        val routeToNavigate = screen.route.replace("?prompt={prompt}", "")
                        navController.navigate(routeToNavigate) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Screen.Splash.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(animationSpec = tween(300)) },
                exitTransition = { fadeOut(animationSpec = tween(300)) },
            ) {
                // ── Onboarding ──
                composable(Screen.Splash.route) {
                SplashScreen(
                    onNavigateToOnboarding = {
                        navController.navigate(Screen.OnboardingCarousel.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.OnboardingCarousel.route) {
                OnboardingCarouselScreen(
                    onGetStarted = {
                        navController.navigate(Screen.PermissionSetup.route)
                    }
                )
            }

            composable(Screen.PermissionSetup.route) {
                PermissionSetupScreen(
                    onComplete = {
                        navController.navigate(Screen.Personalization.route)
                    }
                )
            }

            composable(Screen.Personalization.route) {
                QuickPersonalizationScreen(
                    onDone = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.OnboardingCarousel.route) { inclusive = true }
                        }
                    }
                )
            }

            // ── Main Shell (Bottom Nav) ──
            // Home tab = Aria Today (the actionable dashboard)
            composable(route = Screen.Home.route) {
                AriaTodayScreen(
                    onNavigateToChat = { prompt ->
                        navController.navigate(Screen.Chat.withPrompt(prompt)) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // Chat tab — still accessible from bottom nav and from Aria Today
            composable(
                route = Screen.Chat.BASE_ROUTE,
                arguments = listOf(
                    androidx.navigation.navArgument("prompt") {
                        type = androidx.navigation.NavType.StringType
                        defaultValue = ""
                        nullable = true
                    }
                )
            ) { backStackEntry ->
                val prompt = backStackEntry.arguments?.getString("prompt")
                    ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
                    ?.takeIf { it.isNotBlank() }
                ChatScreen(
                    initialPrompt = prompt,
                    onNavigateToPlanner = { navController.navigate(Screen.DayPlanner.route) },
                    onNavigateToHealth = { navController.navigate(Screen.HealthDashboard.route) },
                    onNavigateToNotifications = { navController.navigate(Screen.Notifications.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToTasks = { navController.navigate(Screen.Tasks.route) },
                    onNavigateToBrowser = { navController.navigate(Screen.Browser.route) },
                    onNavigateToRoutines = { navController.navigate(Screen.Routines.route) }
                )
            }

            composable(Screen.Routines.route) {
                RoutinesScreen(
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToChatWithPrompt = { prompt ->
                        navController.navigate(Screen.Chat.withPrompt(prompt)) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Tasks.route) {
                TasksScreen(
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }

            composable(Screen.Insights.route) {
                InsightsScreen(
                    onNavigateToMemory = { navController.navigate(Screen.Memory.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToChatWithPrompt = { prompt ->
                        navController.navigate(Screen.Chat.withPrompt(prompt)) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.Browser.route) {
                BrowserScreen()
            }

            // ── Secondary Screens ──
            composable(Screen.DayPlanner.route) {
                DayPlannerSheet(onDismiss = { navController.popBackStack() })
            }

            composable(Screen.HealthDashboard.route) {
                HealthDashboardScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.Memory.route) {
                MemoryScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.Notifications.route) {
                NotificationsScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToAuditLog = { navController.navigate(Screen.AuditLog.route) },
                    onNavigateToApiSetup = { navController.navigate(Screen.ApiSetup.route) },
                    onNavigateToMcp = { navController.navigate(Screen.McpSettings.route) },
                )
            }

            composable(Screen.ApiSetup.route) {
                ApiKeySetupScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.AuditLog.route) {
                AuditLogScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.McpSettings.route) {
                McpSettingsScreen(onBack = { navController.popBackStack() })
            }

            composable(
                route = Screen.WebSearch.route,
                arguments = listOf(
                    androidx.navigation.navArgument("query") {
                        type = androidx.navigation.NavType.StringType
                        defaultValue = ""
                        nullable = true
                    }
                ),
            ) { backStackEntry ->
                val query = backStackEntry.arguments?.getString("query")
                    ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
                    ?.takeIf { it.isNotBlank() } ?: ""
                WebSearchScreen(
                    initialQuery = query,
                    onNavigateBack = { navController.popBackStack() },
                    onAskKedai = { prompt ->
                        navController.navigate(Screen.Chat.withPrompt(prompt)) {
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
        }
    }
}
