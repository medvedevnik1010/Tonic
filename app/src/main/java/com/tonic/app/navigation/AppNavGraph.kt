package com.tonic.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.compose.rememberNavController
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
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
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, tonicViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START ->
                    tonicViewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))

                Lifecycle.Event.ON_STOP ->
                    tonicViewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = false))

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            tonicViewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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
