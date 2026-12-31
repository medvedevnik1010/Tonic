package com.tonic.app.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation destinations of the app.
 */
sealed interface NavigationConfig {

    /** Main screen of the app: note tuner and chord detector. */
    @Serializable
    data object Tonic : NavigationConfig

    /** In-app settings screen with the A4 reference pitch control. */
    @Serializable
    data object Settings : NavigationConfig
}
