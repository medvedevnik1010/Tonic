package com.tonic.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tonic.app.feature.tonic.presentation.ui.SettingsScreen
import com.tonic.app.feature.tonic.presentation.ui.TonicScreen
import com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModel
import org.koin.compose.viewmodel.koinViewModel

/**
 * Central navigation graph. Owns the [androidx.navigation.NavHostController] and maps every
 * [NavigationConfig] destination to its screen.
 *
 * The single [TonicViewModel] is resolved at graph level (activity-scoped) so the A4 reference
 * chosen on the settings screen stays shared with the tuner screen.
 */
@Composable
fun AppNavGraph(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val tonicViewModel: TonicViewModel = koinViewModel()

    NavHost(
        navController = navController,
        startDestination = NavigationConfig.Tonic,
        modifier = modifier,
    ) {
        composable<NavigationConfig.Tonic> {
            TonicScreen(
                viewModel = tonicViewModel,
                onOpenSettings = {
                    val isAlreadyOnSettings = navController.currentDestination
                        ?.hasRoute<NavigationConfig.Settings>() == true
                    if (!isAlreadyOnSettings) {
                        navController.navigate(NavigationConfig.Settings) {
                            launchSingleTop = true
                        }
                    }
                },
            )
        }
        composable<NavigationConfig.Settings> {
            SettingsScreen(
                viewModel = tonicViewModel,
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
