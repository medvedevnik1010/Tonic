package com.tonic.app.feature.tonic.domain.usecase

/** Raw fundamental-frequency estimate of a single frame. */
internal data class PitchEstimate(
    val frequencyHz: Float,
    val confidence: Float,
)
