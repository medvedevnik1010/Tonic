package com.tonic.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tonic.app.feature.tonic.presentation.ui.TonicScreen

/**
 * Central navigation graph. Owns the [androidx.navigation.NavHostController] and maps every
 * [NavigationConfig] destination to its screen.
 */
@Composable
fun AppNavGraph(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = NavigationConfig.Tonic,
        modifier = modifier,
    ) {
        composable<NavigationConfig.Tonic> {
            TonicScreen()
        }
    }
}
