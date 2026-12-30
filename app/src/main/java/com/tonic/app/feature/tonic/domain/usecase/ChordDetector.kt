package com.tonic.app.feature.tonic.domain.usecase

import com.tonic.app.feature.tonic.domain.model.ChordQuality
import com.tonic.app.feature.tonic.domain.model.DetectedChord
import com.tonic.app.feature.tonic.domain.model.PitchClass
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.round
import kotlin.math.sqrt

private const val FULL_SCALE = 32768.0
private const val MIN_SAMPLES = 256
private const val MIN_RMS = 0.004
private const val MIN_NOTE_FREQ_HZ = 78.0
private const val MAX_NOTE_FREQ_HZ = 2200.0
private const val MAX_PEAK_FREQ_HZ = 3500.0
private const val MIN_PEAK_RELATIVE = 0.04
private const val PEAK_MEDIAN_MULTIPLIER = 6.0
private const val HARMONIC_TOLERANCE_CENTS = 25.0
private const val MAX_HARMONIC = 16
private const val MIN_CHORD_CONFIDENCE = 0.55
private const val EPSILON = 1e-12

/**
 * Spectral chord estimator for the 24 major/minor triads (roots C..B).
 *
 * Peaks are extracted from a Hann-windowed FFT and harmonic-series peaks of lower fundamentals
 * are explained away before matching triads. This keeps a single harmonic-rich note from being
 * reported as a chord: its harmonics are suppressed as multiples of its own fundamental.
 */
internal class ChordDetector {

    private var cachedFftSize = 0
    private var cachedFft: Fft? = null

    fun detect(samples: ShortArray, sampleRate: Int, referenceA4Hz: Float): DetectedChord? {
        val n = samples.size
        if (n < MIN_SAMPLES || sampleRate <= 0) return null
        val reference = NoteMath.sanitizeReferenceA4(referenceA4Hz).toDouble()
        val fftSize = nextPowerOfTwo(n)
        if (fftSize <= 0) return null

        val input = DoubleArray(fftSize)
        var sumSquares = 0.0
        val denominator = (n - 1).toDouble()
        for (i in 0 until n) {
            val value = samples[i] / FULL_SCALE
            sumSquares += value * value
            val window = 0.5 - 0.5 * cos(2.0 * PI * i / denominator)
            input[i] = value * window
        }
        val rms = sqrt(sumSquares / n)
        if (!rms.isFinite() || rms < MIN_RMS) return null

        val fft = obtainFft(fftSize) ?: return null
        val magnitudes = fft.magnitudeSpectrum(input)
        val peaks = extractPeaks(magnitudes, sampleRate, fftSize)
        if (peaks.size < 3) return null
        val fundamentals = suppressHarmonics(peaks)
        if (fundamentals.size < 3) return null
        return matchTriad(fundamentals, reference)
    }

    private fun obtainFft(fftSize: Int): Fft? {
        if (fftSize != cachedFftSize) {
            cachedFft = Fft(fftSize)
            cachedFftSize = fftSize
        }
        return cachedFft
    }

    private fun extractPeaks(
        magnitudes: DoubleArray,
        sampleRate: Int,
        fftSize: Int,
    ): List<SpectralPeak> {
        if (magnitudes.size < 5) return emptyList()
        val binHz = sampleRate.toDouble() / fftSize.toDouble()
        if (!binHz.isFinite() || binHz <= 0.0) return emptyList()
        val maxBin = minOf((MAX_PEAK_FREQ_HZ / binHz).toInt(), magnitudes.size - 2)
        val startBin = 2
        if (maxBin <= startBin) return emptyList()

        val band = DoubleArray(maxBin - startBin) { magnitudes[startBin + it] }
        band.sort()
        val middle = band.size / 2
        val median = if (band.size % 2 == 1) {
            band[middle]
        } else {
            0.5 * (band[middle - 1] + band[middle])
        }
        var maxMagnitude = 0.0
        for (value in band) {
            if (value > maxMagnitude) maxMagnitude = value
        }
        if (!maxMagnitude.isFinite() || maxMagnitude <= 0.0) return emptyList()

        val relativeThreshold = maxMagnitude * MIN_PEAK_RELATIVE
        val medianThreshold = if (median.isFinite()) median * PEAK_MEDIAN_MULTIPLIER else 0.0
        val peaks = ArrayList<SpectralPeak>()
        var k = startBin
        while (k < maxBin) {
            val magnitude = magnitudes[k]
            if (magnitude > magnitudes[k - 1] &&
                magnitude >= magnitudes[k + 1] &&
                magnitude >= relativeThreshold &&
                magnitude >= medianThreshold
            ) {
                val a = ln(magnitudes[k - 1].coerceAtLeast(EPSILON))
                val b = ln(magnitude.coerceAtLeast(EPSILON))
                val c = ln(magnitudes[k + 1].coerceAtLeast(EPSILON))
                val logDenominator = a - 2.0 * b + c
                val rawDelta = if (abs(logDenominator) > EPSILON) {
                    0.5 * (a - c) / logDenominator
                } else {
                    0.0
                }
                val delta = if (rawDelta.isFinite()) rawDelta.coerceIn(-0.5, 0.5) else 0.0
                val frequency = (k + delta) * binHz
                if (frequency.isFinite() && frequency > 0.0) {
                    peaks.add(
                        SpectralPeak(
                            frequencyHz = frequency,
                            amplitude = magnitude / maxMagnitude,
                        ),
                    )
                }
            }
            k++
        }
        return peaks
    }

    private fun suppressHarmonics(peaks: List<SpectralPeak>): List<SpectralPeak> {
        val sorted = peaks.sortedBy { it.frequencyHz }
        val fundamentals = ArrayList<SpectralPeak>()
        for (peak in sorted) {
            var explained = false
            for (fundamental in fundamentals) {
                val ratio = peak.frequencyHz / fundamental.frequencyHz
                if (!ratio.isFinite() || ratio < 1.5) continue
                val harmonic = round(ratio).toInt()
                if (harmonic in 2..MAX_HARMONIC) {
                    val expected = fundamental.frequencyHz * harmonic
                    val cents = 1200.0 * log2(peak.frequencyHz / expected)
                    if (cents.isFinite() && abs(cents) <= HARMONIC_TOLERANCE_CENTS) {
                        explained = true
                        break
                    }
                }
            }
            if (explained) continue
            if (peak.frequencyHz >= MIN_NOTE_FREQ_HZ && peak.frequencyHz <= MAX_NOTE_FREQ_HZ) {
                fundamentals.add(peak)
            }
        }
        return fundamentals
    }

    private fun matchTriad(
        fundamentals: List<SpectralPeak>,
        referenceA4Hz: Double,
    ): DetectedChord? {
        val weights = DoubleArray(12)
        for (peak in fundamentals) {
            val midiExact = NoteMath.midiExact(peak.frequencyHz, referenceA4Hz) ?: continue
            val midi = floor(midiExact + 0.5).toInt()
            val pitchClassIndex = ((midi % 12) + 12) % 12
            val weight = if (peak.amplitude.isFinite() && peak.amplitude > 0.0) {
                peak.amplitude
            } else {
                0.0
            }
            weights[pitchClassIndex] += weight
        }
        var total = 0.0
        for (weight in weights) {
            total += weight
        }
        if (!total.isFinite() || total <= 0.0) return null

        var bestRoot = -1
        var bestQualityIndex = -1
        var bestConfidence = 0.0
        for (root in 0 until 12) {
            for (qualityIndex in 0..1) {
                val thirdInterval = if (qualityIndex == 0) 4 else 3
                val third = (root + thirdInterval) % 12
                val fifth = (root + 7) % 12
                val rootWeight = weights[root]
                val thirdWeight = weights[third]
                val fifthWeight = weights[fifth]
                if (rootWeight <= 0.0 || thirdWeight <= 0.0 || fifthWeight <= 0.0) continue
                val toneSum = rootWeight + thirdWeight + fifthWeight
                val coverage = (toneSum / total).coerceIn(0.0, 1.0)
                val maxWeight = maxOf(rootWeight, thirdWeight, fifthWeight)
                val minWeight = minOf(rootWeight, thirdWeight, fifthWeight)
                val balance = if (maxWeight > 0.0) {
                    (minWeight / maxWeight).coerceIn(0.0, 1.0)
                } else {
                    0.0
                }
                val confidence = 0.6 * coverage + 0.4 * balance
                if (confidence > bestConfidence) {
                    bestConfidence = confidence
                    bestRoot = root
                    bestQualityIndex = qualityIndex
                }
            }
        }
        if (bestRoot < 0 || bestQualityIndex < 0) return null
        if (!bestConfidence.isFinite() || bestConfidence < MIN_CHORD_CONFIDENCE) return null
        val confidence = bestConfidence.toFloat()
        if (!confidence.isFinite()) return null
        return DetectedChord(
            root = PitchClass.entries[bestRoot],
            quality = if (bestQualityIndex == 0) ChordQuality.MAJOR else ChordQuality.MINOR,
            confidence = confidence.coerceIn(0f, 1f),
        )
    }
}

private fun nextPowerOfTwo(value: Int): Int {
    if (value <= 1) return 1
    var result = 1
    while (result < value) {
        val next = result shl 1
        if (next <= 0) return 0
        result = next
    }
    return result
}
