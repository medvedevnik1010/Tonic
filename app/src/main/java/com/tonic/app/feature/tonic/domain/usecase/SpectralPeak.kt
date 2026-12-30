package com.tonic.app.feature.tonic.domain.usecase

/** A spectral peak with parabolically interpolated frequency and normalized amplitude. */
internal data class SpectralPeak(
    val frequencyHz: Double,
    val amplitude: Double,
)
