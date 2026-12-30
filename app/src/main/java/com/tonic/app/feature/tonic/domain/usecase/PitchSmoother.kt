package com.tonic.app.feature.tonic.domain.usecase

import com.tonic.app.feature.tonic.domain.model.DetectedNote

private const val NO_MIDI = -1
private const val STABLE_FRAME_COUNT = 2
private const val SMOOTHING_WINDOW = 3
private const val HOLD_TIMEOUT_MILLIS = 500.0
private const val DEFAULT_FRAME_MILLIS = 170.667

/**
 * Per-stream note stabilizer: requires consecutive frames on the same nearest note before
 * exposing it, smooths its frequency over a short window and holds a stable note for at most
 * [HOLD_TIMEOUT_MILLIS] of missing pitch before clearing it.
 */
internal class PitchSmoother(private val referenceA4Hz: Float) {

    private var stableMidi: Int = NO_MIDI
    private val frequencyWindow = DoubleArray(SMOOTHING_WINDOW)
    private val confidenceWindow = FloatArray(SMOOTHING_WINDOW)
    private var windowCount = 0
    private var windowIndex = 0
    private var stableGapMillis = 0.0

    private var pendingMidi: Int = NO_MIDI
    private var pendingCount = 0
    private var pendingFrequencySum = 0.0
    private var pendingConfidenceSum = 0.0

    fun update(estimate: PitchEstimate?, frameDurationMillis: Double): DetectedNote? {
        val duration = if (frameDurationMillis.isFinite() && frameDurationMillis > 0.0) {
            frameDurationMillis
        } else {
            DEFAULT_FRAME_MILLIS
        }
        val candidate = validEstimate(estimate)
        val frequency = candidate?.frequencyHz?.toDouble()
        val midi = if (frequency != null) {
            NoteMath.nearestMidi(frequency, referenceA4Hz.toDouble())
        } else {
            null
        }
        if (candidate == null || frequency == null || midi == null) {
            clearPending()
            return handleMissingPitch(duration)
        }

        if (stableMidi == midi) {
            stableGapMillis = 0.0
            clearPending()
            addToWindow(frequency, candidate.confidence)
            return buildStableNote()
        }

        if (pendingMidi == midi) {
            pendingCount++
            pendingFrequencySum += frequency
            pendingConfidenceSum += candidate.confidence
        } else {
            pendingMidi = midi
            pendingCount = 1
            pendingFrequencySum = frequency
            pendingConfidenceSum = candidate.confidence.toDouble()
        }
        if (stableMidi != NO_MIDI) {
            stableGapMillis += duration
        }

        if (pendingCount >= STABLE_FRAME_COUNT) {
            val averageFrequency = pendingFrequencySum / pendingCount
            val averageConfidence = (pendingConfidenceSum / pendingCount).toFloat()
            resetWindow()
            addToWindow(averageFrequency, averageConfidence.coerceIn(0f, 1f))
            stableMidi = pendingMidi
            stableGapMillis = 0.0
            clearPending()
            return buildStableNote()
        }

        if (stableMidi != NO_MIDI && stableGapMillis < HOLD_TIMEOUT_MILLIS) {
            return buildStableNote()
        }
        clearStable()
        return null
    }

    private fun validEstimate(estimate: PitchEstimate?): PitchEstimate? {
        if (estimate == null) return null
        val frequency = estimate.frequencyHz
        if (!frequency.isFinite() || frequency <= 0f) return null
        val confidence = if (estimate.confidence.isFinite()) {
            estimate.confidence.coerceIn(0f, 1f)
        } else {
            0f
        }
        return PitchEstimate(frequencyHz = frequency, confidence = confidence)
    }

    private fun handleMissingPitch(durationMillis: Double): DetectedNote? {
        if (stableMidi == NO_MIDI) return null
        stableGapMillis += durationMillis
        if (stableGapMillis >= HOLD_TIMEOUT_MILLIS) {
            clearStable()
            return null
        }
        return buildStableNote()
    }

    private fun addToWindow(frequencyHz: Double, confidence: Float) {
        frequencyWindow[windowIndex] = frequencyHz
        confidenceWindow[windowIndex] = confidence
        windowIndex = (windowIndex + 1) % SMOOTHING_WINDOW
        if (windowCount < SMOOTHING_WINDOW) windowCount++
    }

    private fun resetWindow() {
        windowCount = 0
        windowIndex = 0
    }

    private fun clearPending() {
        pendingMidi = NO_MIDI
        pendingCount = 0
        pendingFrequencySum = 0.0
        pendingConfidenceSum = 0.0
    }

    private fun clearStable() {
        stableMidi = NO_MIDI
        stableGapMillis = 0.0
        resetWindow()
    }

    private fun buildStableNote(): DetectedNote? {
        if (stableMidi == NO_MIDI || windowCount == 0) return null
        var frequencySum = 0.0
        var confidenceSum = 0.0
        for (i in 0 until windowCount) {
            frequencySum += frequencyWindow[i]
            confidenceSum += confidenceWindow[i]
        }
        val averageFrequency = frequencySum / windowCount
        val averageConfidence = (confidenceSum / windowCount).toFloat()
        return NoteMath.detectedNote(averageFrequency, referenceA4Hz, averageConfidence)
    }
}
