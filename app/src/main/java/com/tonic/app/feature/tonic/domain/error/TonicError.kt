package com.tonic.app.feature.tonic.domain.error

/**
 * Domain failures of the Tonic audio analysis stream.
 *
 * Errors are values returned inside [Result.failure]; they are never thrown.
 */
sealed class TonicError : Exception() {

    /** Microphone permission is missing (`SecurityException` from capture). */
    data object PermissionDenied : TonicError()

    /** Microphone capture is unavailable (`AudioCaptureException` from capture). */
    data object AudioUnavailable : TonicError()

    /** Any other failure raised while capturing or analysing audio. */
    data class UnknownError(val throwable: Throwable) : TonicError()
}
