package com.tonic.app.feature.tonic.domain.model

/**
 * One analysis snapshot produced for an audio frame.
 *
 * @property note stably detected note, or null while no stable pitch is present.
 * @property chord stably detected major/minor triad, or null when no chord is certain.
 * @property inputLevel input signal level normalized to 0f..1f.
 */
data class TonicAnalysis(
    val note: DetectedNote?,
    val chord: DetectedChord?,
    val inputLevel: Float,
)
