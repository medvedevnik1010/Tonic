package com.tonic.app.feature.tonic.presentation.mapper

import com.tonic.app.R
import com.tonic.app.core.ui.UiText
import com.tonic.app.feature.tonic.domain.error.TonicError
import com.tonic.app.feature.tonic.domain.model.ChordQuality
import com.tonic.app.feature.tonic.domain.model.DetectedChord
import com.tonic.app.feature.tonic.domain.model.DetectedNote
import com.tonic.app.feature.tonic.domain.model.PitchClass
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_DEFAULT_REFERENCE_A4_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_MAX_REFERENCE_A4_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_MIN_REFERENCE_A4_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_REFERENCE_STEP_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.model.ChordQualityUi
import com.tonic.app.feature.tonic.presentation.model.NoteUi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TonicUiMapperTest {

    // --- Error mapping ------------------------------------------------------

    @Test
    fun `toUiText maps each TonicError to its localized resource`() {
        assertEquals(
            UiText.Resource(R.string.tonic_error_permission_denied),
            TonicError.PermissionDenied.toUiText(),
        )
        assertEquals(
            UiText.Resource(R.string.tonic_error_audio_unavailable),
            TonicError.AudioUnavailable.toUiText(),
        )
        assertEquals(
            UiText.Resource(R.string.tonic_error_unknown),
            TonicError.UnknownError(IllegalStateException("boom")).toUiText(),
        )
    }

    // --- Note mapping -------------------------------------------------------

    @Test
    fun `toNoteUi formats note frequency cents and in-tune flag`() {
        val ui = DetectedNote(
            pitchClass = PitchClass.A,
            octave = 4,
            frequencyHz = 440.0f,
            cents = 0f,
            confidence = 0.96f,
        ).toNoteUi()

        assertEquals("A", ui.noteName)
        assertEquals(4, ui.octave)
        assertEquals("440.0", ui.frequencyText)
        assertEquals(0, ui.cents)
        assertEquals("0", ui.centsText)
        assertTrue(ui.isInTune)
        assertEquals(96, ui.confidencePercent)
    }

    @Test
    fun `toNoteUi formats signed cents and marks out of tune beyond 5 cents`() {
        val sharp = DetectedNote(PitchClass.F_SHARP, 3, 185.0f, 12.4f, 0.8f).toNoteUi()
        assertEquals("F#", sharp.noteName)
        assertEquals(3, sharp.octave)
        assertEquals("185.0", sharp.frequencyText)
        assertEquals(12, sharp.cents)
        assertEquals("+12", sharp.centsText)
        assertFalse(sharp.isInTune)
        assertEquals(80, sharp.confidencePercent)

        val flat = DetectedNote(PitchClass.E, 2, 82.41f, -7.4f, 0.5f).toNoteUi()
        assertEquals(-7, flat.cents)
        assertEquals("-7", flat.centsText)
        assertFalse(flat.isInTune)
    }

    @Test
    fun `toNoteUi treats exactly 5 cents as in tune and rounds beyond as out of tune`() {
        assertTrue(DetectedNote(PitchClass.A, 4, 440f, 5.0f, 1f).toNoteUi().isInTune)
        assertTrue(DetectedNote(PitchClass.A, 4, 440f, -5.0f, 1f).toNoteUi().isInTune)
        assertFalse(DetectedNote(PitchClass.A, 4, 440f, 5.6f, 1f).toNoteUi().isInTune)
        assertFalse(DetectedNote(PitchClass.A, 4, 440f, -5.6f, 1f).toNoteUi().isInTune)
    }

    @Test
    fun `toNoteUi clamps cents into minus 50 to 50`() {
        val high = DetectedNote(PitchClass.A, 4, 440f, 120f, 1f).toNoteUi()
        assertEquals(50, high.cents)
        assertEquals("+50", high.centsText)

        val low = DetectedNote(PitchClass.A, 4, 440f, -120f, 1f).toNoteUi()
        assertEquals(-50, low.cents)
        assertEquals("-50", low.centsText)
    }

    @Test
    fun `toNoteUi sanitizes non finite and out of range values`() {
        val ui = DetectedNote(
            pitchClass = PitchClass.C_SHARP,
            octave = 5,
            frequencyHz = Float.NaN,
            cents = Float.POSITIVE_INFINITY,
            confidence = Float.NaN,
        ).toNoteUi()

        assertEquals("C#", ui.noteName)
        assertEquals(5, ui.octave)
        assertEquals("0.0", ui.frequencyText)
        assertEquals(0, ui.cents)
        assertEquals("0", ui.centsText)
        assertTrue(ui.isInTune)
        assertEquals(0, ui.confidencePercent)

        val negativeFrequency = DetectedNote(PitchClass.A, 4, -440f, 0f, 2.5f).toNoteUi()
        assertEquals("0.0", negativeFrequency.frequencyText)
        assertEquals(100, negativeFrequency.confidencePercent)

        val infiniteFrequency = DetectedNote(PitchClass.A, 4, Float.POSITIVE_INFINITY, 0f, -1f).toNoteUi()
        assertEquals("0.0", infiniteFrequency.frequencyText)
        assertEquals(0, infiniteFrequency.confidencePercent)
    }

    // --- Pitch class and chord mapping --------------------------------------

    @Test
    fun `pitch classes map to sharp spelling`() {
        val expected = mapOf(
            PitchClass.C to "C",
            PitchClass.C_SHARP to "C#",
            PitchClass.D to "D",
            PitchClass.D_SHARP to "D#",
            PitchClass.E to "E",
            PitchClass.F to "F",
            PitchClass.F_SHARP to "F#",
            PitchClass.G to "G",
            PitchClass.G_SHARP to "G#",
            PitchClass.A to "A",
            PitchClass.A_SHARP to "A#",
            PitchClass.B to "B",
        )
        assertEquals(PitchClass.entries.toSet(), expected.keys)
        for ((pitchClass, symbol) in expected) {
            assertEquals(symbol, pitchClass.toSymbol())
        }
    }

    @Test
    fun `buildChordSymbol uses sharp roots with m suffix for minor`() {
        assertEquals("C", buildChordSymbol(PitchClass.C, ChordQuality.MAJOR))
        assertEquals("Am", buildChordSymbol(PitchClass.A, ChordQuality.MINOR))
        assertEquals("F#m", buildChordSymbol(PitchClass.F_SHARP, ChordQuality.MINOR))
        assertEquals("A#", buildChordSymbol(PitchClass.A_SHARP, ChordQuality.MAJOR))
    }

    @Test
    fun `toChordUi formats symbol quality and confidence`() {
        val minor = DetectedChord(PitchClass.A, ChordQuality.MINOR, 0.84f).toChordUi()
        assertEquals("Am", minor.symbol)
        assertEquals(ChordQualityUi.MINOR, minor.quality)
        assertEquals(84, minor.confidencePercent)

        val major = DetectedChord(PitchClass.C, ChordQuality.MAJOR, 0.999f).toChordUi()
        assertEquals("C", major.symbol)
        assertEquals(ChordQualityUi.MAJOR, major.quality)
        assertEquals(100, major.confidencePercent)
    }

    @Test
    fun `toChordUi sanitizes non finite and out of range confidence`() {
        val nan = DetectedChord(PitchClass.E, ChordQuality.MINOR, Float.NaN).toChordUi()
        assertEquals(0, nan.confidencePercent)

        val infinite = DetectedChord(PitchClass.E, ChordQuality.MINOR, Float.POSITIVE_INFINITY).toChordUi()
        assertEquals(0, infinite.confidencePercent)

        val over = DetectedChord(PitchClass.E, ChordQuality.MINOR, 1.8f).toChordUi()
        assertEquals(100, over.confidencePercent)

        val under = DetectedChord(PitchClass.E, ChordQuality.MINOR, -0.4f).toChordUi()
        assertEquals(0, under.confidencePercent)
    }

    // --- Input level and state helpers --------------------------------------

    @Test
    fun `sanitizeInputLevel clamps and replaces non finite values`() {
        assertEquals(0f, sanitizeInputLevel(Float.NaN), 0f)
        assertEquals(0f, sanitizeInputLevel(Float.POSITIVE_INFINITY), 0f)
        assertEquals(0f, sanitizeInputLevel(Float.NEGATIVE_INFINITY), 0f)
        assertEquals(0f, sanitizeInputLevel(-0.5f), 0f)
        assertEquals(1f, sanitizeInputLevel(1.5f), 0f)
        assertEquals(0.42f, sanitizeInputLevel(0.42f), 0.0001f)
    }

    @Test
    fun `inputLevelPercent rounds and clamps`() {
        assertEquals(42, TonicUiState(inputLevel = 0.424f).inputLevelPercent)
        assertEquals(0, TonicUiState(inputLevel = 0f).inputLevelPercent)
        assertEquals(100, TonicUiState(inputLevel = 1f).inputLevelPercent)
        assertEquals(100, TonicUiState(inputLevel = 2f).inputLevelPercent)
        assertEquals(0, TonicUiState(inputLevel = -1f).inputLevelPercent)
    }

    @Test
    fun `reference bounds drive canIncrease and canDecrease flags`() {
        assertEquals(440, TONIC_DEFAULT_REFERENCE_A4_HZ)
        assertEquals(415, TONIC_MIN_REFERENCE_A4_HZ)
        assertEquals(466, TONIC_MAX_REFERENCE_A4_HZ)
        assertEquals(1, TONIC_REFERENCE_STEP_HZ)

        val atMin = TonicUiState(referenceA4Hz = TONIC_MIN_REFERENCE_A4_HZ)
        assertFalse(atMin.canDecreaseReference)
        assertTrue(atMin.canIncreaseReference)

        val atMax = TonicUiState(referenceA4Hz = TONIC_MAX_REFERENCE_A4_HZ)
        assertTrue(atMax.canDecreaseReference)
        assertFalse(atMax.canIncreaseReference)

        val middle = TonicUiState(referenceA4Hz = TONIC_DEFAULT_REFERENCE_A4_HZ)
        assertTrue(middle.canDecreaseReference)
        assertTrue(middle.canIncreaseReference)
    }

    @Test
    fun `derived detecting and waiting flags follow listening and note presence`() {
        val idle = TonicUiState()
        assertFalse(idle.isDetecting)
        assertFalse(idle.isWaiting)

        val waiting = TonicUiState(isListening = true)
        assertFalse(waiting.isDetecting)
        assertTrue(waiting.isWaiting)

        val note = NoteUi(
            noteName = "A",
            octave = 4,
            frequencyText = "440.0",
            cents = 0,
            centsText = "0",
            isInTune = true,
            confidencePercent = 95,
        )
        val detecting = TonicUiState(isListening = true, note = note)
        assertTrue(detecting.isDetecting)
        assertFalse(detecting.isWaiting)

        val notListeningWithNote = TonicUiState(isListening = false, note = note)
        assertFalse(notListeningWithNote.isDetecting)
        assertFalse(notListeningWithNote.isWaiting)
        assertTrue(abs(notListeningWithNote.inputLevel) < 1e-6f)
    }
}
