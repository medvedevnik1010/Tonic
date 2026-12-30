package com.tonic.app.feature.tonic.domain.model

/**
 * A stably detected single note in scientific pitch notation (C4 = middle C, A4 = MIDI 69).
 *
 * @property pitchClass pitch class of the nearest equal-tempered note.
 * @property octave scientific octave of the nearest note (C4 -> 4).
 * @property frequencyHz measured fundamental frequency in Hz.
 * @property cents deviation from the nearest note in -50..50 relative to the active A4 reference.
 * @property confidence detection confidence in 0f..1f.
 */
data class DetectedNote(
    val pitchClass: PitchClass,
    val octave: Int,
    val frequencyHz: Float,
    val cents: Float,
    val confidence: Float,
)
