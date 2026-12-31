package com.tonic.app.feature.tonic.presentation.mvi

import androidx.compose.runtime.Immutable
import com.tonic.app.core.ui.UiText
import com.tonic.app.feature.tonic.presentation.model.ChordUi
import com.tonic.app.feature.tonic.presentation.model.NoteUi
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import kotlin.math.roundToInt

/** Lowest selectable A4 reference pitch in Hz. */
const val TONIC_MIN_REFERENCE_A4_HZ = 415

/** Highest selectable A4 reference pitch in Hz. */
const val TONIC_MAX_REFERENCE_A4_HZ = 466

/** Default A4 reference pitch in Hz. */
const val TONIC_DEFAULT_REFERENCE_A4_HZ = 440

/** Step applied when the A4 reference pitch changes. */
const val TONIC_REFERENCE_STEP_HZ = 1

/**
 * The single source of truth for the Tonic screen.
 *
 * Rendering states map onto these fields:
 * - idle: `!isListening && note == null && error == null`
 * - listening/waiting: `isListening && note == null`
 * - detecting: `isListening && note != null`
 * - permissionRequired: `permission == UNKNOWN` (foreground activation requests permission once)
 * - permissionDenied: `permission == DENIED_CAN_ASK_AGAIN`
 * - permissionPermanentlyDenied: `permission == DENIED_PERMANENTLY`
 * - error + retry: `error != null` (Retry re-requests permission or restarts listening)
 * - disabled: reference controls are disabled at the A4 bounds.
 */
@Immutable
data class TonicUiState(
    val isListening: Boolean = false,
    val note: NoteUi? = null,
    val chord: ChordUi? = null,
    val inputLevel: Float = 0f,
    val referenceA4Hz: Int = TONIC_DEFAULT_REFERENCE_A4_HZ,
    val permission: PermissionStatusUi = PermissionStatusUi.UNKNOWN,
    val error: UiText? = null,
) {
    /** True while listening and a stable note is being shown. */
    val isDetecting: Boolean
        get() = isListening && note != null

    /** True while listening without a stable note (waiting state). */
    val isWaiting: Boolean
        get() = isListening && note == null

    /** True when the A4 reference can be increased. */
    val canIncreaseReference: Boolean
        get() = referenceA4Hz < TONIC_MAX_REFERENCE_A4_HZ

    /** True when the A4 reference can be decreased. */
    val canDecreaseReference: Boolean
        get() = referenceA4Hz > TONIC_MIN_REFERENCE_A4_HZ

    /** Input level as a rounded percentage in `0..100`. */
    val inputLevelPercent: Int
        get() = (inputLevel * 100f).roundToInt().coerceIn(0, 100)
}
