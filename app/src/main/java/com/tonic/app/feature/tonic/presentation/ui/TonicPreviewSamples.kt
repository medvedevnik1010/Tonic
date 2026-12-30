package com.tonic.app.feature.tonic.presentation.ui

import com.tonic.app.core.ui.UiText
import com.tonic.app.feature.tonic.presentation.model.ChordQualityUi
import com.tonic.app.feature.tonic.presentation.model.ChordUi
import com.tonic.app.feature.tonic.presentation.model.NoteUi
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_DEFAULT_REFERENCE_A4_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState

/**
 * Sample data helpers used only by `@Preview` composables. Literal display values live here so
 * production composables never hardcode user-visible text.
 */
internal fun sampleNoteUi(
    noteName: String = "A",
    octave: Int = 4,
    frequencyText: String = "440.0",
    cents: Int = 0,
    centsText: String = "0",
    isInTune: Boolean = true,
    confidencePercent: Int = 96,
): NoteUi = NoteUi(
    noteName = noteName,
    octave = octave,
    frequencyText = frequencyText,
    cents = cents,
    centsText = centsText,
    isInTune = isInTune,
    confidencePercent = confidencePercent,
)

internal fun sampleChordUi(
    symbol: String = "Am",
    quality: ChordQualityUi = ChordQualityUi.MINOR,
    confidencePercent: Int = 84,
): ChordUi = ChordUi(
    symbol = symbol,
    quality = quality,
    confidencePercent = confidencePercent,
)

internal fun sampleTonicUiState(
    isListening: Boolean = true,
    note: NoteUi? = sampleNoteUi(),
    chord: ChordUi? = sampleChordUi(),
    inputLevel: Float = 0.42f,
    referenceA4Hz: Int = TONIC_DEFAULT_REFERENCE_A4_HZ,
    permission: PermissionStatusUi = PermissionStatusUi.GRANTED,
    error: UiText? = null,
): TonicUiState = TonicUiState(
    isListening = isListening,
    note = note,
    chord = chord,
    inputLevel = inputLevel,
    referenceA4Hz = referenceA4Hz,
    permission = permission,
    error = error,
)
