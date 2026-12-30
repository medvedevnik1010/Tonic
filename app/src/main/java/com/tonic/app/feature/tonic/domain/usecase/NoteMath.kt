package com.tonic.app.feature.tonic.domain.usecase

import com.tonic.app.feature.tonic.domain.model.DetectedNote
import com.tonic.app.feature.tonic.domain.model.PitchClass
import kotlin.math.floor
import kotlin.math.log2

/**
 * Equal-tempered note math in scientific pitch notation (C4 = middle C, A4 = MIDI 69).
 *
 * All conversions are relative to the supplied A4 reference frequency in Hz.
 */
internal object NoteMath {

    const val DEFAULT_REFERENCE_A4_HZ = 440f

    fun sanitizeReferenceA4(referenceA4Hz: Float): Float =
        if (referenceA4Hz.isFinite() && referenceA4Hz > 0f) {
            referenceA4Hz
        } else {
            DEFAULT_REFERENCE_A4_HZ
        }

    fun midiExact(frequencyHz: Double, referenceA4Hz: Double): Double? {
        if (!frequencyHz.isFinite() || frequencyHz <= 0.0) return null
        if (!referenceA4Hz.isFinite() || referenceA4Hz <= 0.0) return null
        val midi = 69.0 + 12.0 * log2(frequencyHz / referenceA4Hz)
        return if (midi.isFinite()) midi else null
    }

    fun nearestMidi(frequencyHz: Double, referenceA4Hz: Double): Int? {
        val exact = midiExact(frequencyHz, referenceA4Hz) ?: return null
        val rounded = floor(exact + 0.5)
        if (!rounded.isFinite()) return null
        if (rounded < Int.MIN_VALUE.toDouble() || rounded > Int.MAX_VALUE.toDouble()) return null
        return rounded.toInt()
    }

    fun pitchClassForMidi(midi: Int): PitchClass {
        val semitone = ((midi % 12) + 12) % 12
        return PitchClass.entries[semitone]
    }

    fun octaveForMidi(midi: Int, pitchClass: PitchClass): Int =
        (midi - pitchClass.semitone) / 12 - 1

    fun detectedNote(frequencyHz: Double, referenceA4Hz: Float, confidence: Float): DetectedNote? {
        val reference = sanitizeReferenceA4(referenceA4Hz).toDouble()
        val exact = midiExact(frequencyHz, reference) ?: return null
        val midiValue = floor(exact + 0.5)
        if (!midiValue.isFinite()) return null
        if (midiValue < Int.MIN_VALUE.toDouble() || midiValue > Int.MAX_VALUE.toDouble()) return null
        val midi = midiValue.toInt()
        val pitchClass = pitchClassForMidi(midi)
        val octave = octaveForMidi(midi, pitchClass)
        val rawCents = (exact - midiValue) * 100.0
        val cents = if (rawCents.isFinite()) rawCents.coerceIn(-50.0, 50.0) else 0.0
        val frequency = frequencyHz.toFloat()
        if (!frequency.isFinite() || frequency <= 0f) return null
        val safeConfidence = if (confidence.isFinite()) confidence.coerceIn(0f, 1f) else 0f
        return DetectedNote(
            pitchClass = pitchClass,
            octave = octave,
            frequencyHz = frequency,
            cents = cents.toFloat(),
            confidence = safeConfidence,
        )
    }
}
