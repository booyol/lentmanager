package com.lentmanager.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.compose.runtime.getValue
import com.lentmanager.app.ui.dashboard.DashboardScreen
import com.lentmanager.app.ui.review.ReviewScreen
import com.lentmanager.app.ui.review.ManualEntryScreen
import com.lentmanager.app.ui.sync.SyncStatusScreen
import com.lentmanager.app.ui.unit.UnitEditScreen
import com.lentmanager.app.ui.unit.UnitListScreen

private object Routes {
    const val DASHBOARD = "dashboard"
    const val UNITS = "units"
    const val REVIEW = "review"
    const val MANUAL_ENTRY = "manual_entry"
    const val SYNC_STATUS = "sync_status"
    const val UNIT_EDIT = "unit_edit/{unitId}"

    fun unitEdit(unitId: Long) = "unit_edit/$unitId"
}

private data class BottomDestination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val bottomDestinations = listOf(
    BottomDestination(Routes.DASHBOARD, "홈", Icons.Filled.Home),
    BottomDestination(Routes.UNITS, "세대관리", Icons.Filled.People),
    BottomDestination(Routes.REVIEW, "확인대기", Icons.Filled.FactCheck),
)

@Composable
fun AppScaffold(onLogout: () -> Unit) {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = backStackEntry?.destination

            NavigationBar {
                bottomDestinations.forEach { dest ->
                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { navController.navigate(Routes.MANUAL_ENTRY) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Filled.Add, contentDescription = "입금 수동 입력")
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
        ) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    onReviewClick = { navController.navigate(Routes.REVIEW) },
                    onSyncStatusClick = { navController.navigate(Routes.SYNC_STATUS) },
                    onLogout = onLogout,
                )
            }
            composable(Routes.UNITS) {
                UnitListScreen(
                    onAddUnit = { navController.navigate(Routes.unitEdit(0)) },
                    onEditUnit = { unitId -> navController.navigate(Routes.unitEdit(unitId)) },
                )
            }
            composable(
                Routes.UNIT_EDIT,
                arguments = listOf(navArgument("unitId") { type = NavType.LongType }),
            ) { backStackEntry ->
                UnitEditScreen(
                    unitId = backStackEntry.arguments?.getLong("unitId") ?: 0L,
                    onDone = { navController.popBackStack() },
                )
            }
            composable(Routes.REVIEW) {
                ReviewScreen()
            }
            composable(Routes.MANUAL_ENTRY) {
                ManualEntryScreen(onDone = { navController.popBackStack() })
            }
            composable(Routes.SYNC_STATUS) {
                SyncStatusScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
