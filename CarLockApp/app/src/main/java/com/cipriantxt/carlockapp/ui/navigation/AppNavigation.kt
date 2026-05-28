package com.cipriantxt.carlockapp.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cipriantxt.carlockapp.CarLockApplication
import com.cipriantxt.carlockapp.R
import com.cipriantxt.carlockapp.ui.display.DisplayScreen
import com.cipriantxt.carlockapp.ui.display.DisplayViewModel
import com.cipriantxt.carlockapp.ui.home.HomeScreen
import com.cipriantxt.carlockapp.ui.home.HomeViewModel
import com.cipriantxt.carlockapp.ui.settings.SettingsScreen
import com.cipriantxt.carlockapp.ui.settings.SettingsViewModel

sealed class Screen(val route: String, val titleRes: Int, val iconRes: Int) {
    data object Home : Screen("home", R.string.title_home, R.drawable.ic_home_24dp)
    data object Display : Screen("display", R.string.title_display, R.drawable.ic_display_24dp)
    data object Settings : Screen("settings", R.string.title_settings, R.drawable.ic_settings_24dp)
}

private val screens = listOf(Screen.Home, Screen.Display, Screen.Settings)

@Composable
fun AppNavigation(app: CarLockApplication) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    Scaffold(
        bottomBar = {
            NavigationBar {
                screens.forEach { screen ->
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painter = painterResource(screen.iconRes),
                                contentDescription = stringResource(screen.titleRes)
                            )
                        },
                        label = { Text(stringResource(screen.titleRes)) },
                        selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app.repository))
                HomeScreen(vm)
            }
            composable(Screen.Display.route) {
                val vm: DisplayViewModel = viewModel(factory = DisplayViewModel.Factory(app.repository))
                DisplayScreen(vm)
            }
            composable(Screen.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory(app.repository))
                SettingsScreen(vm)
            }
        }
    }
}
