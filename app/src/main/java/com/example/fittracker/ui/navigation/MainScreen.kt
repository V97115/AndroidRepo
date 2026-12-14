package com.example.fittracker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.fittracker.ui.AppViewModelProvider
import com.example.fittracker.ui.screens.ActiveWorkoutScreen
import com.example.fittracker.ui.screens.DashboardScreen
import com.example.fittracker.ui.screens.HistoryStatsScreen
import com.example.fittracker.ui.screens.PlanEditorScreen
import com.example.fittracker.ui.screens.PlansScreen
import com.example.fittracker.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val bottomItems = listOf(
        BottomNavItem("dashboard", "Pulpit", Icons.Default.Home),
        BottomNavItem("plans", "Plany", Icons.Default.FitnessCenter),
        BottomNavItem("history", "Statystyki", Icons.Default.BarChart),
        BottomNavItem("settings", "Ustawienia", Icons.Default.Settings)
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomItems.any { it.route == currentRoute }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("dashboard") {
                DashboardScreen(
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onStartWorkout = { planId -> navController.navigate("active_workout/$planId") },
                    onGoToPlans = { navController.navigate("plans") }
                )
            }

            composable("plans") {
                PlansScreen(
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onAddPlan = { navController.navigate("plan_editor/-1") },
                    onEditPlan = { id -> navController.navigate("plan_editor/$id") },
                    onStartWorkout = { id -> navController.navigate("active_workout/$id") },
                    onShowMessage = showMessage
                )
            }

            composable(
                route = "plan_editor/{planId}",
                arguments = listOf(navArgument("planId") { type = NavType.LongType })
            ) { entry ->
                val planId = entry.arguments?.getLong("planId") ?: -1L
                PlanEditorScreen(
                    planId = planId,
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onBack = { navController.popBackStack() },
                    onShowMessage = showMessage
                )
            }

            composable(
                route = "active_workout/{planId}",
                arguments = listOf(navArgument("planId") { type = NavType.LongType })
            ) { entry ->
                val planId = entry.arguments?.getLong("planId") ?: -1L
                ActiveWorkoutScreen(
                    planId = planId,
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onFinished = { navController.popBackStack() },
                    onShowMessage = showMessage
                )
            }

            composable("history") {
                HistoryStatsScreen(viewModel = viewModel(factory = AppViewModelProvider.Factory))
            }

            composable("settings") {
                SettingsScreen(
                    viewModel = viewModel(factory = AppViewModelProvider.Factory),
                    onShowMessage = showMessage
                )
            }
        }
    }
}