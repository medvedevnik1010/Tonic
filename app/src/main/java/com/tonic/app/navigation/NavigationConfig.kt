package com.tonic.app.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation destinations of the app.
 */
sealed interface NavigationConfig {

    /** Single screen of the app: note tuner and chord detector. */
    @Serializable
    data object Tonic : NavigationConfig
}
