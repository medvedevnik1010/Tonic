package com.tonic.app.feature.tonic.presentation.model

import androidx.compose.runtime.Immutable

/**
 * Pre-formatted chord information for rendering.
 *
 * @property symbol Chord symbol with sharp roots and a `m` suffix for minor triads, e.g. `Am`, `C`,
 * `F#m`.
 * @property quality Triad quality; the View resolves its localized label.
 * @property confidencePercent Detection confidence in `0..100`.
 */
@Immutable
data class ChordUi(
    val symbol: String,
    val quality: ChordQualityUi,
    val confidencePercent: Int,
)
