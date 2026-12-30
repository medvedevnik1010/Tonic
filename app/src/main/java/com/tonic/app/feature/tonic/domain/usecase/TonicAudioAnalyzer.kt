package com.tonic.app.feature.tonic.domain.usecase

import com.tonic.app.feature.tonic.domain.model.DetectedChord
import com.tonic.app.feature.tonic.domain.model.TonicAnalysis
import kotlin.math.sqrt

private const val FULL_SCALE = 32768.0
private const val INPUT_LEVEL_GAIN = 3.0
private const val CHORD_STABLE_FRAMES = 2

/**
 * Stateful per-stream audio analyzer.
 *
 * Create one instance per collected audio stream: it holds pitch/chord smoothing state for that
 * stream only and must never be shared between collections.
 */
internal class TonicAudioAnalyzer(referenceA4Hz: Float) {

    private val referenceA4Hz: Float = NoteMath.sanitizeReferenceA4(referenceA4Hz)
    private val pitchDetector = PitchDetector()
    private val pitchSmoother = PitchSmoother(this.referenceA4Hz)
    private val chordDetector = ChordDetector()

    private var pendingChord: DetectedChord? = null
    private var pendingChordFrames = 0

    fun analyze(samples: ShortArray, sampleRate: Int): TonicAnalysis {
        if (samples.isEmpty() || sampleRate <= 0) {
            pendingChord = null
            pendingChordFrames = 0
            return TonicAnalysis(note = null, chord = null, inputLevel = 0f)
        }

        val rms = rmsNormalized(samples)
        val rawLevel = (rms * INPUT_LEVEL_GAIN).coerceIn(0.0, 1.0)
        val inputLevel = if (rawLevel.isFinite()) rawLevel.toFloat() else 0f
        val durationMillis = samples.size * 1000.0 / sampleRate.toDouble()

        val estimate = pitchDetector.detect(samples, sampleRate)
        val note = pitchSmoother.update(estimate, durationMillis)

        val chordCandidate = chordDetector.detect(samples, sampleRate, referenceA4Hz)
        val chord = updateChord(chordCandidate)

        return TonicAnalysis(
            note = note,
            chord = chord,
            inputLevel = inputLevel,
        )
    }

    private fun updateChord(candidate: DetectedChord?): DetectedChord? {
        if (candidate == null) {
            pendingChord = null
            pendingChordFrames = 0
            return null
        }
        val pending = pendingChord
        if (pending != null && pending.root == candidate.root && pending.quality == candidate.quality) {
            pendingChordFrames++
        } else {
            pendingChordFrames = 1
        }
        pendingChord = candidate
        return if (pendingChordFrames >= CHORD_STABLE_FRAMES) candidate else null
    }

    private fun rmsNormalized(samples: ShortArray): Double {
        var sumSquares = 0.0
        for (sample in samples) {
            val value = sample / FULL_SCALE
            sumSquares += value * value
        }
        val rms = sqrt(sumSquares / samples.size)
        return if (rms.isFinite()) rms else 0.0
    }
}
