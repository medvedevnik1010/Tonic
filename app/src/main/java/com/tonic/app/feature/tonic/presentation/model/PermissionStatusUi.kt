package com.tonic.app.feature.tonic.presentation.model

/**
 * Microphone permission status as presented to the user.
 *
 * The ViewModel owns this state; the Screen synchronizes it with the system permission and
 * requests permission / opens settings through one-time effects.
 */
enum class PermissionStatusUi {
    /** Permission has not been resolved yet (first launch, or unknown). */
    UNKNOWN,

    /** RECORD_AUDIO is granted. */
    GRANTED,

    /** Permission was denied but the system still allows asking again. */
    DENIED_CAN_ASK_AGAIN,

    /** Permission is permanently denied; the user has to enable it in app settings. */
    DENIED_PERMANENTLY,
}
