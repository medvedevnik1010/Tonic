package com.tonic.app.feature.tonic.domain.usecase

import app.cash.turbine.test
import com.tonic.app.core.audio.AudioCaptureException
import com.tonic.app.core.audio.AudioFrameSource
import com.tonic.app.feature.tonic.domain.error.TonicError
import com.tonic.app.feature.tonic.domain.model.ChordQuality
import com.tonic.app.feature.tonic.domain.model.DetectedChord
import com.tonic.app.feature.tonic.domain.model.DetectedNote
import com.tonic.app.feature.tonic.domain.model.PitchClass
import com.tonic.app.feature.tonic.domain.model.TonicAnalysis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlin.math.abs
import kotlin.math.max

class ObserveTonicAnalysisUseCaseTest {

    private fun useCase(
        source: AudioFrameSource,
        dispatcher: CoroutineDispatcher,
    ): ObserveTonicAnalysisUseCase = ObserveTonicAnalysisUseCase(source, dispatcher)

    private fun TestScope.useCaseFor(source: AudioFrameSource): ObserveTonicAnalysisUseCase =
        useCase(source, StandardTestDispatcher(testScheduler))

    private suspend fun collectAll(
        useCase: ObserveTonicAnalysisUseCase,
        expectedResults: Int,
        referenceA4Hz: Float = 440f,
    ): List<Result<TonicAnalysis>> {
        val results = ArrayList<Result<TonicAnalysis>>(expectedResults)
        useCase(referenceA4Hz).test {
            repeat(expectedResults) { results += awaitItem() }
            awaitComplete()
        }
        return results
    }

    private fun assertSanitized(analysis: TonicAnalysis) {
        assertTrue("inputLevel must be finite", analysis.inputLevel.isFinite())
        assertTrue("inputLevel must be in 0..1", analysis.inputLevel in 0f..1f)
        analysis.note?.let { note ->
            assertTrue("frequencyHz must be finite", note.frequencyHz.isFinite())
            assertTrue("frequencyHz must be positive", note.frequencyHz > 0f)
            assertTrue("cents must be finite", note.cents.isFinite())
            assertTrue("cents must be within -50..50", note.cents in -50f..50f)
            assertTrue("confidence must be finite", note.confidence.isFinite())
            assertTrue("confidence must be in 0..1", note.confidence in 0f..1f)
        }
        analysis.chord?.let { chord ->
            assertTrue("chord confidence must be finite", chord.confidence.isFinite())
            assertTrue("chord confidence must be in 0..1", chord.confidence in 0f..1f)
        }
    }

    private fun assertNote(
        note: DetectedNote?,
        expectedPitchClass: PitchClass,
        expectedOctave: Int,
        targetFrequencyHz: Double,
        maxCents: Float = 10f,
    ) {
        assertNotNull("Expected a stable note", note)
        note!!
        assertEquals(expectedPitchClass, note.pitchClass)
        assertEquals(expectedOctave, note.octave)
        assertTrue(
            "Expected |cents| <= $maxCents but was ${note.cents}",
            abs(note.cents) <= maxCents,
        )
        val toleranceHz = max(0.5, targetFrequencyHz * 0.005)
        assertTrue(
            "Frequency ${note.frequencyHz} is too far from $targetFrequencyHz",
            abs(note.frequencyHz - targetFrequencyHz) <= toleranceHz,
        )
        assertTrue(note.confidence in 0f..1f)
    }

    // --- Note detection -----------------------------------------------------

    @Test
    fun `440 Hz tone is detected as A4 with zero cents`() = runTest {
        val source = ListAudioFrameSource(listOf(sineFrame(440.0), sineFrame(440.0), sineFrame(440.0)))
        val results = collectAll(useCaseFor(source), expectedResults = 3)
        val analyses = results.map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)

        assertNull("Unstable first frame must not expose a note", analyses[0].note)
        assertNote(analyses[1].note, PitchClass.A, 4, 440.0, maxCents = 2f)
        assertNote(analyses[2].note, PitchClass.A, 4, 440.0, maxCents = 2f)
        assertNull(analyses[2].chord)
    }

    @Test
    fun `329_63 Hz tone is detected as E4`() = runTest {
        val frequency = 329.63
        val source = ListAudioFrameSource(listOf(sineFrame(frequency), sineFrame(frequency)))
        val analyses = collectAll(useCaseFor(source), expectedResults = 2).map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)
        assertNote(analyses.last().note, PitchClass.E, 4, frequency)
        assertNull(analyses.last().chord)
    }

    @Test
    fun `82_41 Hz tone is detected as E2`() = runTest {
        val frequency = 82.41
        val source = ListAudioFrameSource(listOf(sineFrame(frequency), sineFrame(frequency)))
        val analyses = collectAll(useCaseFor(source), expectedResults = 2).map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)
        assertNote(analyses.last().note, PitchClass.E, 2, frequency)
    }

    @Test
    fun `clean equal tempered tones from E2 to C6 are detected with accurate cents`() = runTest {
        data class Case(val label: String, val hz: Double, val pitchClass: PitchClass, val octave: Int)

        val cases = listOf(
            Case("E2", 82.41, PitchClass.E, 2),
            Case("A2", 110.00, PitchClass.A, 2),
            Case("C3", 130.81, PitchClass.C, 3),
            Case("E3", 164.81, PitchClass.E, 3),
            Case("A3", 220.00, PitchClass.A, 3),
            Case("C4", 261.63, PitchClass.C, 4),
            Case("E4", 329.63, PitchClass.E, 4),
            Case("F#4", 369.99, PitchClass.F_SHARP, 4),
            Case("A4", 440.00, PitchClass.A, 4),
            Case("C#5", 554.37, PitchClass.C_SHARP, 5),
            Case("A5", 880.00, PitchClass.A, 5),
            Case("C6", 1046.50, PitchClass.C, 6),
        )

        for (case in cases) {
            val frame = sineFrame(case.hz)
            val source = ListAudioFrameSource(listOf(frame, frame))
            val analyses = collectAll(useCaseFor(source), expectedResults = 2).map { it.getOrThrow() }
            analyses.forEach(::assertSanitized)
            try {
                assertNote(analyses.last().note, case.pitchClass, case.octave, case.hz)
            } catch (error: AssertionError) {
                throw AssertionError("${case.label}: ${error.message}", error)
            }
            assertNull("${case.label} should not be reported as a chord", analyses.last().chord)
        }
    }

    @Test
    fun `sharp notes are detected with sharp spelling`() = runTest {
        val sharpCases = listOf(
            Triple(369.99, PitchClass.F_SHARP, 4),
            Triple(554.37, PitchClass.C_SHARP, 5),
            Triple(311.13, PitchClass.D_SHARP, 4),
            Triple(415.30, PitchClass.G_SHARP, 4),
            Triple(466.16, PitchClass.A_SHARP, 4),
        )
        for ((hz, pitchClass, octave) in sharpCases) {
            val frame = sineFrame(hz)
            val analyses = collectAll(useCaseFor(ListAudioFrameSource(listOf(frame, frame))), 2)
                .map { it.getOrThrow() }
            analyses.forEach(::assertSanitized)
            assertNote(analyses.last().note, pitchClass, octave, hz)
        }
    }

    // --- A4 reference and state freshness -----------------------------------

    @Test
    fun `same 440 Hz tone changes cents and note with different A4 references`() = runTest {
        suspend fun collectAt(referenceA4Hz: Float): DetectedNote {
            val tone = sineFrame(440.0)
            val source = ListAudioFrameSource(listOf(tone, tone, tone))
            val results = collectAll(
                useCaseFor(source),
                expectedResults = 3,
                referenceA4Hz = referenceA4Hz,
            )
            val analyses = results.map { it.getOrThrow() }
            analyses.forEach(::assertSanitized)
            return analyses.last().note ?: error("Expected a stable note at $referenceA4Hz Hz")
        }

        val at440 = collectAt(440f)
        assertEquals(PitchClass.A, at440.pitchClass)
        assertEquals(4, at440.octave)
        assertEquals(0f, at440.cents, 2.0f)

        val at442 = collectAt(442f)
        assertEquals(PitchClass.A, at442.pitchClass)
        assertEquals(4, at442.octave)
        assertEquals(-7.85f, at442.cents, 0.75f)

        val at415 = collectAt(415f)
        assertEquals(PitchClass.A_SHARP, at415.pitchClass)
        assertEquals(4, at415.octave)
        assertEquals(1.28f, at415.cents, 1.0f)

        val at466 = collectAt(466f)
        assertEquals(PitchClass.G_SHARP, at466.pitchClass)
        assertEquals(4, at466.octave)
        assertEquals(0.61f, at466.cents, 1.0f)
    }

    @Test
    fun `each invoke collection starts fresh without leaking previous note state`() = runTest {
        val source = SequentialAudioFrameSource(
            listOf(
                listOf(sineFrame(440.0), sineFrame(440.0)),
                listOf(sineFrame(329.63), sineFrame(329.63)),
            ),
        )
        val useCase = useCaseFor(source)

        val first = collectAll(useCase, expectedResults = 2).map { it.getOrThrow() }
        assertNull(first[0].note)
        assertNote(first[1].note, PitchClass.A, 4, 440.0)

        val second = collectAll(useCase, expectedResults = 2).map { it.getOrThrow() }
        second.forEach(::assertSanitized)
        assertNull("Second collection must not start with stale A4 state", second[0].note)
        assertNote(second[1].note, PitchClass.E, 4, 329.63)
        assertNull(second[1].chord)
    }

    @Test
    fun `non finite reference falls back to 440 Hz`() = runTest {
        val tone = sineFrame(440.0)
        val results = collectAll(
            useCaseFor(ListAudioFrameSource(listOf(tone, tone))),
            expectedResults = 2,
            referenceA4Hz = Float.NaN,
        )
        val note = results.last().getOrThrow().note
        assertNote(note, PitchClass.A, 4, 440.0)
        assertEquals(0f, note!!.cents, 2.0f)
    }

    // --- Silence, noise and transients --------------------------------------

    @Test
    fun `silence clears a stable note within one second`() = runTest {
        val frames = listOf(
            sineFrame(440.0),
            sineFrame(440.0),
            silenceFrame(),
            silenceFrame(),
            silenceFrame(),
            silenceFrame(),
        )
        val analyses = collectAll(useCaseFor(ListAudioFrameSource(frames)), frames.size)
            .map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)

        assertNull(analyses[0].note)
        assertNotNull("Tone should become stable on the second frame", analyses[1].note)
        val clearedIndex = (2 until analyses.size).firstOrNull { analyses[it].note == null }
        assertNotNull("Stable note was never cleared after silence", clearedIndex)
        val elapsedMillis = (clearedIndex!! - 2 + 1) * TEST_FRAME_DURATION_MS
        assertTrue("Note was held for $elapsedMillis ms (> 1000 ms)", elapsedMillis <= 1000.0)
        assertEquals(0f, analyses.last().inputLevel, 0.0001f)
    }

    @Test
    fun `noise clears a stable note within one second and never emits non finite values`() = runTest {
        val frames = listOf(
            sineFrame(440.0),
            sineFrame(440.0),
            noiseFrame(seed = 1),
            noiseFrame(seed = 2),
            noiseFrame(seed = 3),
            noiseFrame(seed = 4),
            noiseFrame(seed = 5),
            noiseFrame(seed = 6),
        )
        val analyses = collectAll(useCaseFor(ListAudioFrameSource(frames)), frames.size)
            .map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)

        assertNotNull(analyses[1].note)
        val clearedIndex = (2 until analyses.size).firstOrNull { analyses[it].note == null }
        assertNotNull("Stable note was never cleared after noise", clearedIndex)
        val elapsedMillis = (clearedIndex!! - 2 + 1) * TEST_FRAME_DURATION_MS
        assertTrue("Note was held for $elapsedMillis ms (> 1000 ms)", elapsedMillis <= 1000.0)
    }

    @Test
    fun `single transient frame does not produce a stable note`() = runTest {
        val frames = listOf(
            silenceFrame(),
            sineFrame(440.0),
            silenceFrame(),
            silenceFrame(),
            silenceFrame(),
        )
        val analyses = collectAll(useCaseFor(ListAudioFrameSource(frames)), frames.size)
            .map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)
        assertTrue("Transient frame must not expose a note", analyses.all { it.note == null })
        assertTrue(analyses.all { it.chord == null })
        assertTrue(analyses[1].inputLevel > 0.1f)
        assertEquals(0f, analyses.last().inputLevel, 0.0001f)
    }

    @Test
    fun `empty source completes without emitting`() = runTest {
        useCaseFor(ListAudioFrameSource(emptyList()))(440f).test {
            expectNoEvents()
            awaitComplete()
        }
    }

    // --- Chord detection ----------------------------------------------------

    private suspend fun TestScope.detectTriad(
        rootMidi: Int,
        quality: ChordQuality,
    ): List<TonicAnalysis> {
        val thirdMidi = rootMidi + if (quality == ChordQuality.MINOR) 3 else 4
        val fifthMidi = rootMidi + 7
        val frame = triadFrame(rootMidi, thirdMidi, fifthMidi)
        val source = ListAudioFrameSource(listOf(frame, frame))
        return collectAll(useCaseFor(source), expectedResults = 2).map { it.getOrThrow() }
    }

    private fun assertChord(
        analyses: List<TonicAnalysis>,
        expectedRoot: PitchClass,
        expectedQuality: ChordQuality,
    ) {
        analyses.forEach(::assertSanitized)
        assertNull("Chord must need two consecutive consistent frames", analyses[0].chord)
        val chord: DetectedChord? = analyses[1].chord
        assertNotNull("Expected a chord on the second frame", chord)
        assertEquals(expectedRoot, chord!!.root)
        assertEquals(expectedQuality, chord.quality)
        assertTrue(chord.confidence in 0f..1f)
        val elapsedMillis = 2 * TEST_FRAME_DURATION_MS
        assertTrue("Chord detection took $elapsedMillis ms (> 2000 ms)", elapsedMillis <= 2000.0)
    }

    @Test
    fun `A3 C4 E4 triad is detected as A minor within two frames`() = runTest {
        val analyses = detectTriad(rootMidi = 57, quality = ChordQuality.MINOR)
        assertChord(analyses, PitchClass.A, ChordQuality.MINOR)
    }

    @Test
    fun `C4 E4 G4 triad is detected as C major within two frames`() = runTest {
        val analyses = detectTriad(rootMidi = 60, quality = ChordQuality.MAJOR)
        assertChord(analyses, PitchClass.C, ChordQuality.MAJOR)
    }

    @Test
    fun `E3 G3 B3 triad is detected as E minor within two frames`() = runTest {
        val analyses = detectTriad(rootMidi = 52, quality = ChordQuality.MINOR)
        assertChord(analyses, PitchClass.E, ChordQuality.MINOR)
    }

    @Test
    fun `additional triads Dm F G F sharp minor and B major are detected`() = runTest {
        val cases = listOf(
            Triple(50, ChordQuality.MINOR, PitchClass.D),
            Triple(53, ChordQuality.MAJOR, PitchClass.F),
            Triple(55, ChordQuality.MAJOR, PitchClass.G),
            Triple(54, ChordQuality.MINOR, PitchClass.F_SHARP),
            Triple(59, ChordQuality.MAJOR, PitchClass.B),
        )
        for ((rootMidi, quality, expectedRoot) in cases) {
            val analyses = detectTriad(rootMidi, quality)
            try {
                assertChord(analyses, expectedRoot, quality)
            } catch (error: AssertionError) {
                throw AssertionError(
                    "Triad midi=$rootMidi quality=$quality: ${error.message}",
                    error,
                )
            }
        }
    }

    @Test
    fun `all 24 major and minor triads from C to B are detected within two frames`() = runTest {
        val roots = listOf(
            PitchClass.C,
            PitchClass.C_SHARP,
            PitchClass.D,
            PitchClass.D_SHARP,
            PitchClass.E,
            PitchClass.F,
            PitchClass.F_SHARP,
            PitchClass.G,
            PitchClass.G_SHARP,
            PitchClass.A,
            PitchClass.A_SHARP,
            PitchClass.B,
        )
        for ((index, rootPitchClass) in roots.withIndex()) {
            val rootMidi = 48 + index // C3..B3
            for (quality in ChordQuality.entries) {
                val analyses = detectTriad(rootMidi, quality)
                try {
                    assertChord(analyses, rootPitchClass, quality)
                } catch (error: AssertionError) {
                    throw AssertionError(
                        "Triad root=$rootPitchClass quality=$quality: ${error.message}",
                        error,
                    )
                }
            }
        }
    }

    @Test
    fun `harmonic rich single note keeps chord null while note is detected`() = runTest {
        val frame = harmonicRichFrame(midiToFrequency(60)) // C4 with harmonics 2..6
        val source = ListAudioFrameSource(listOf(frame, frame, frame))
        val analyses = collectAll(useCaseFor(source), expectedResults = 3).map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)

        assertTrue("Single harmonic note must not report a chord", analyses.all { it.chord == null })
        assertNote(analyses.last().note, PitchClass.C, 4, midiToFrequency(60), maxCents = 10f)
    }

    @Test
    fun `detected triad chord is cleared by silence frames`() = runTest {
        val triad = triadFrame(rootMidi = 60, thirdMidi = 64, fifthMidi = 67) // C4 E4 G4
        val frames = listOf(
            triad,
            triad,
            silenceFrame(),
            silenceFrame(),
        )
        val analyses = collectAll(useCaseFor(ListAudioFrameSource(frames)), frames.size)
            .map { it.getOrThrow() }
        analyses.forEach(::assertSanitized)

        assertNull("Chord must need two consecutive consistent frames", analyses[0].chord)
        val detected = analyses[1].chord
        assertNotNull("Expected C major on the second triad frame", detected)
        assertEquals(PitchClass.C, detected!!.root)
        assertEquals(ChordQuality.MAJOR, detected.quality)
        assertNull("Silence must clear the detected chord on the first silent frame", analyses[2].chord)
        assertNull(analyses[3].chord)
    }

    // --- Error mapping ------------------------------------------------------

    @Test
    fun `SecurityException maps to PermissionDenied failure`() = runTest {
        val results = collectAll(
            useCaseFor(FailingAudioFrameSource(SecurityException("missing RECORD_AUDIO"))),
            expectedResults = 1,
        )
        val result = results.single()
        assertTrue(result.isFailure)
        assertEquals(TonicError.PermissionDenied, result.exceptionOrNull())
    }

    @Test
    fun `AudioCaptureException maps to AudioUnavailable failure`() = runTest {
        val results = collectAll(
            useCaseFor(FailingAudioFrameSource(AudioCaptureException("capture failed"))),
            expectedResults = 1,
        )
        val result = results.single()
        assertTrue(result.isFailure)
        assertEquals(TonicError.AudioUnavailable, result.exceptionOrNull())
    }

    @Test
    fun `RuntimeException maps to UnknownError carrying the cause`() = runTest {
        val failure = IllegalStateException("boom")
        val results = collectAll(
            useCaseFor(FailingAudioFrameSource(failure)),
            expectedResults = 1,
        )
        val result = results.single()
        assertTrue(result.isFailure)
        val error = result.exceptionOrNull()
        assertTrue(error is TonicError.UnknownError)
        val cause = (error as TonicError.UnknownError).throwable
        assertTrue("Unexpected cause type ${cause::class.qualifiedName}", cause is IllegalStateException)
        assertEquals("boom", cause.message)
    }

    @Test
    fun `mid stream failure emits a failure result after earlier successes`() = runTest {
        val source = ListAudioFrameSource(
            frames = listOf(sineFrame(440.0), sineFrame(440.0)),
            failureAfterFrames = AudioCaptureException("read failed"),
        )
        val results = collectAll(useCaseFor(source), expectedResults = 3)
        assertTrue(results[0].isSuccess)
        assertTrue(results[1].isSuccess)
        assertTrue(results[2].isFailure)
        assertEquals(TonicError.AudioUnavailable, results[2].exceptionOrNull())
    }

    @Test
    fun `CancellationException from source is rethrown and not wrapped in Result`() = runTest {
        val cancellation = CancellationException("capture cancelled")
        val useCase = useCaseFor(FailingAudioFrameSource(cancellation))

        var caught: Throwable? = null
        try {
            useCase(440f).collect { result ->
                fail("Expected cancellation but collected $result")
            }
        } catch (error: Throwable) {
            caught = error
        }

        assertNotNull("CancellationException must propagate to the collector", caught)
        assertTrue(
            "Expected CancellationException but was ${caught!!::class.qualifiedName}",
            caught is CancellationException,
        )
    }
}
