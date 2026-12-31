package com.tonic.app.feature.tonic.presentation.mvi

/** User intents and system callbacks handled by the Tonic ViewModel. */
sealed interface TonicUiEvent {

    /** App moved to foreground (listening should be active) or background (capture stops). */
    data class AppActiveChanged(
        val isActive: Boolean,
    ) : TonicUiEvent

    /** Retry tapped on the error or permission banner. */
    data object RetryClicked : TonicUiEvent

    /** A4 reference increased by one hertz. */
    data object IncreaseReferenceClicked : TonicUiEvent

    /** A4 reference decreased by one hertz. */
    data object DecreaseReferenceClicked : TonicUiEvent

    /** Open-settings action tapped on the permanently denied banner (opens system app settings). */
    data object OpenSettingsClicked : TonicUiEvent

    /** Settings icon tapped on the main screen: open the in-app settings screen. */
    data object SettingsMenuClicked : TonicUiEvent

    /** In-app settings screen left composition: clears the pending navigation guard. */
    data object SettingsScreenClosed : TonicUiEvent

    /**
     * Result of the system microphone permission request.
     *
     * @param granted whether RECORD_AUDIO is now granted.
     * @param canAskAgain whether the system still allows showing the permission request again.
     */
    data class PermissionResult(
        val granted: Boolean,
        val canAskAgain: Boolean,
    ) : TonicUiEvent

    /**
     * Microphone permission state observed when the screen resumes.
     *
     * @param granted whether RECORD_AUDIO is currently granted according to the system.
     */
    data class PermissionStateChecked(
        val granted: Boolean,
    ) : TonicUiEvent
}
