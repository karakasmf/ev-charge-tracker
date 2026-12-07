package com.evcharge.tracker.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.evcharge.tracker.ui.dashboard.DashboardScreen
import com.evcharge.tracker.ui.sessions.AddEditSessionScreen
import com.evcharge.tracker.ui.sessions.SessionDetailScreen
import com.evcharge.tracker.ui.sessions.SessionListScreen
import com.evcharge.tracker.ui.vehicles.AddEditVehicleScreen
import com.evcharge.tracker.ui.vehicles.VehicleListScreen
import com.evcharge.tracker.viewmodel.ChargingViewModel

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_SESSIONS = "sessions"
private const val ROUTE_VEHICLES = "vehicles"
private const val ARG_SESSION_ID = "sessionId"
private const val ARG_VEHICLE_ID = "vehicleId"
private const val ROUTE_ADD_EDIT_SESSION = "add_edit_session?sessionId={sessionId}"
private const val ROUTE_DETAIL = "detail/{sessionId}"
private const val ROUTE_ADD_EDIT_VEHICLE = "add_edit_vehicle?vehicleId={vehicleId}"

private fun addEditSessionRoute(sessionId: Long? = null) =
    if (sessionId == null) "add_edit_session" else "add_edit_session?sessionId=$sessionId"

private fun detailRoute(sessionId: Long) = "detail/$sessionId"

private fun addEditVehicleRoute(vehicleId: Long? = null) =
    if (vehicleId == null) "add_edit_vehicle" else "add_edit_vehicle?vehicleId=$vehicleId"

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    BottomTab(ROUTE_DASHBOARD, "Ana Sayfa", Icons.Filled.Insights),
    BottomTab(ROUTE_SESSIONS, "Şarjlarım", Icons.AutoMirrored.Filled.List),
    BottomTab(ROUTE_VEHICLES, "Araçlarım", Icons.Filled.DirectionsCar)
)

@Composable
fun EvChargeNavHost(viewModel: ChargingViewModel) {
    val navController: NavHostController = rememberNavController()

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val showBottomBar = bottomTabs.any { tab ->
                currentDestination?.hierarchy?.any { it.route == tab.route } == true
            }
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = ROUTE_DASHBOARD,
            modifier = Modifier.padding(paddingValues),
        ) {
            composable(ROUTE_DASHBOARD) {
                DashboardScreen(
                    viewModel = viewModel,
                    onAddSession = { navController.navigate(addEditSessionRoute()) }
                )
            }
            composable(ROUTE_SESSIONS) {
                SessionListScreen(
                    viewModel = viewModel,
                    onAddSession = { navController.navigate(addEditSessionRoute()) },
                    onSessionClick = { id -> navController.navigate(detailRoute(id)) }
                )
            }
            composable(ROUTE_VEHICLES) {
                VehicleListScreen(
                    viewModel = viewModel,
                    onAddVehicle = { navController.navigate(addEditVehicleRoute()) },
                    onVehicleClick = { id -> navController.navigate(addEditVehicleRoute(id)) }
                )
            }
            composable(
                route = ROUTE_ADD_EDIT_SESSION,
                arguments = listOf(
                    navArgument(ARG_SESSION_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getLong(ARG_SESSION_ID) ?: -1L
                AddEditSessionScreen(
                    viewModel = viewModel,
                    sessionId = if (sessionId == -1L) null else sessionId,
                    onDone = { navController.popBackStack() },
                    onNavigateToAddVehicle = { navController.navigate(addEditVehicleRoute()) }
                )
            }
            composable(
                route = ROUTE_DETAIL,
                arguments = listOf(navArgument(ARG_SESSION_ID) { type = NavType.LongType })
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getLong(ARG_SESSION_ID) ?: return@composable
                SessionDetailScreen(
                    viewModel = viewModel,
                    sessionId = sessionId,
                    onEdit = { navController.navigate(addEditSessionRoute(sessionId)) },
                    onDeleted = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = ROUTE_ADD_EDIT_VEHICLE,
                arguments = listOf(
                    navArgument(ARG_VEHICLE_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                val vehicleId = backStackEntry.arguments?.getLong(ARG_VEHICLE_ID) ?: -1L
                AddEditVehicleScreen(
                    viewModel = viewModel,
                    vehicleId = if (vehicleId == -1L) null else vehicleId,
                    onDone = { navController.popBackStack() }
                )
            }
        }
    }
}
