package com.tonic.app.feature.tonic.domain.model

/**
 * A detected major or minor triad.
 *
 * @property root root pitch class of the triad.
 * @property quality major or minor triad quality.
 * @property confidence detection confidence in 0f..1f.
 */
data class DetectedChord(
    val root: PitchClass,
    val quality: ChordQuality,
    val confidence: Float,
)
