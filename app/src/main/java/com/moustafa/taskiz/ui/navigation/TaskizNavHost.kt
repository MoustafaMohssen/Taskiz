package com.moustafa.taskiz.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.moustafa.taskiz.R
import com.moustafa.taskiz.ui.AppViewModelProvider
import com.moustafa.taskiz.ui.history.HistoryScreen
import com.moustafa.taskiz.ui.onboarding.StarterScreen
import com.moustafa.taskiz.ui.onboarding.StarterViewModel
import com.moustafa.taskiz.ui.today.TodayScreen

object Routes {
    const val TODAY = "today"
    const val HISTORY = "history"
    const val STARTER = "starter"
}

@Composable
fun TaskizNavHost(
    modifier: Modifier = Modifier,
    openTodayRequests: Int = 0,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val starterViewModel: StarterViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val starterState by starterViewModel.state.collectAsStateWithLifecycle()

    // The starter suggestions are shown once, on the very first run, and only
    // when there is nothing in the database yet. A user who skipped them before
    // is never asked again.
    LaunchedEffect(starterState.isLoading, starterState.onboarded, starterState.hasTasks) {
        if (starterState.isLoading) return@LaunchedEffect
        if (!starterState.onboarded && !starterState.hasTasks && currentRoute == Routes.TODAY) {
            navController.navigate(Routes.STARTER) { launchSingleTop = true }
        }
    }

    // A tapped reminder asks for Today; the app may be sitting on History.
    LaunchedEffect(openTodayRequests) {
        if (openTodayRequests <= 0) return@LaunchedEffect
        navController.navigate(Routes.TODAY) {
            popUpTo(navController.graph.findStartDestination().id) { inclusive = false }
            launchSingleTop = true
        }
    }

    val showBars = currentRoute != Routes.STARTER

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBars) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Routes.TODAY,
                        onClick = {
                            navController.navigate(Routes.TODAY) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_today)) },
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.HISTORY,
                        onClick = {
                            navController.navigate(Routes.HISTORY) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_history)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.TODAY) {
                TodayScreen(
                    onOpenStarter = { navController.navigate(Routes.STARTER) { launchSingleTop = true } },
                )
            }
            composable(Routes.HISTORY) { HistoryScreen() }
            composable(Routes.STARTER) {
                StarterScreen(onDone = { navController.popBackStack() })
            }
        }
    }
}
