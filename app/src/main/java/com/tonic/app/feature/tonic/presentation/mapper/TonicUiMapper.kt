package com.tonic.app.feature.tonic.presentation.mapper

import com.tonic.app.R
import com.tonic.app.core.ui.UiText
import com.tonic.app.feature.tonic.domain.error.TonicError
import com.tonic.app.feature.tonic.domain.model.ChordQuality
import com.tonic.app.feature.tonic.domain.model.DetectedChord
import com.tonic.app.feature.tonic.domain.model.DetectedNote
import com.tonic.app.feature.tonic.domain.model.PitchClass
import com.tonic.app.feature.tonic.presentation.model.ChordQualityUi
import com.tonic.app.feature.tonic.presentation.model.ChordUi
import com.tonic.app.feature.tonic.presentation.model.IN_TUNE_TOLERANCE_CENTS
import com.tonic.app.feature.tonic.presentation.model.NoteUi
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Maps a domain failure to user-visible text, keeping the ViewModel free of string building. */
fun TonicError.toUiText(): UiText = when (this) {
    TonicError.PermissionDenied -> UiText.Resource(R.string.tonic_error_permission_denied)
    TonicError.AudioUnavailable -> UiText.Resource(R.string.tonic_error_audio_unavailable)
    is TonicError.UnknownError -> UiText.Resource(R.string.tonic_error_unknown)
}

/**
 * Converts a domain note into pre-formatted presentation data.
 *
 * Non-finite or out-of-range values are sanitized so no NaN or Infinity can reach the UI state.
 */
fun DetectedNote.toNoteUi(): NoteUi {
    val safeFrequency = if (frequencyHz.isFinite() && frequencyHz > 0f) frequencyHz else 0f
    val safeCents = if (cents.isFinite()) cents.coerceIn(MIN_CENTS, MAX_CENTS) else 0f
    val roundedCents = safeCents.roundToInt().coerceIn(MIN_CENTS.toInt(), MAX_CENTS.toInt())
    val safeConfidence = if (confidence.isFinite()) confidence.coerceIn(0f, 1f) else 0f
    return NoteUi(
        noteName = pitchClass.toSymbol(),
        octave = octave,
        frequencyText = String.format(Locale.US, "%.1f", safeFrequency),
        cents = roundedCents,
        centsText = formatCents(roundedCents),
        isInTune = abs(roundedCents) <= IN_TUNE_TOLERANCE_CENTS,
        confidencePercent = (safeConfidence * 100f).roundToInt().coerceIn(0, 100),
    )
}

/** Converts a domain chord into pre-formatted presentation data. */
fun DetectedChord.toChordUi(): ChordUi {
    val safeConfidence = if (confidence.isFinite()) confidence.coerceIn(0f, 1f) else 0f
    return ChordUi(
        symbol = buildChordSymbol(root, quality),
        quality = quality.toUiQuality(),
        confidencePercent = (safeConfidence * 100f).roundToInt().coerceIn(0, 100),
    )
}

/** Latin sharp spelling of a pitch class: `C`, `C#`, `D`, ... `B`. */
fun PitchClass.toSymbol(): String = when (this) {
    PitchClass.C -> "C"
    PitchClass.C_SHARP -> "C#"
    PitchClass.D -> "D"
    PitchClass.D_SHARP -> "D#"
    PitchClass.E -> "E"
    PitchClass.F -> "F"
    PitchClass.F_SHARP -> "F#"
    PitchClass.G -> "G"
    PitchClass.G_SHARP -> "G#"
    PitchClass.A -> "A"
    PitchClass.A_SHARP -> "A#"
    PitchClass.B -> "B"
}

/** Presentation quality of a triad. */
fun ChordQuality.toUiQuality(): ChordQualityUi = when (this) {
    ChordQuality.MAJOR -> ChordQualityUi.MAJOR
    ChordQuality.MINOR -> ChordQualityUi.MINOR
}

/** Chord symbol with sharp roots and a `m` suffix for minor triads, e.g. `Am`, `C`, `F#m`. */
fun buildChordSymbol(root: PitchClass, quality: ChordQuality): String {
    val suffix = when (quality) {
        ChordQuality.MAJOR -> ""
        ChordQuality.MINOR -> "m"
    }
    return root.toSymbol() + suffix
}

/** Clamps an input level to `0f..1f`, replacing non-finite values with `0f`. */
fun sanitizeInputLevel(level: Float): Float =
    if (level.isFinite()) level.coerceIn(0f, 1f) else 0f

private fun formatCents(cents: Int): String = if (cents > 0) "+$cents" else cents.toString()

private const val MIN_CENTS = -50f
private const val MAX_CENTS = 50f
