package com.tonic.app.feature.tonic.presentation.model

import androidx.compose.runtime.Immutable

/** Tolerance in cents inside which a note counts as in tune. */
const val IN_TUNE_TOLERANCE_CENTS = 5

/**
 * Pre-formatted note information for rendering.
 *
 * @property noteName Latin sharp spelling of the note, e.g. `C`, `C#`, `A`.
 * @property octave Scientific octave of the nearest note (C4 = middle C).
 * @property frequencyText Frequency in Hz formatted with one decimal, e.g. `440.0`.
 * @property cents Rounded deviation from the nearest note in `-50..50`.
 * @property centsText Deviation with an explicit sign, e.g. `+12`, `0`, `-7`.
 * @property isInTune True when the note is within the in-tune tolerance (|cents| <= 5).
 * @property confidencePercent Detection confidence in `0..100`.
 */
@Immutable
data class NoteUi(
    val noteName: String,
    val octave: Int,
    val frequencyText: String,
    val cents: Int,
    val centsText: String,
    val isInTune: Boolean,
    val confidencePercent: Int,
)
