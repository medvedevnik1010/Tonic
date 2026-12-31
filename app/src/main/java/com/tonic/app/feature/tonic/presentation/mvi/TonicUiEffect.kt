package com.tonic.app.feature.tonic.presentation.mvi

/** One-time side effects emitted by the Tonic ViewModel and executed by the Screen. */
sealed interface TonicUiEffect {

    /** Launch the system microphone permission request. */
    data object RequestMicrophonePermission : TonicUiEffect

    /** Open this app's system settings page so the user can enable microphone access. */
    data object OpenAppSettings : TonicUiEffect

    /** Navigate to the in-app settings screen. */
    data object OpenSettingsScreen : TonicUiEffect
}
