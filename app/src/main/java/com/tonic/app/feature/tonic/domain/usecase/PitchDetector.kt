package com.tonic.app.feature.tonic.domain.usecase

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.sqrt

private const val FULL_SCALE = 32768.0
private const val MIN_FRAME_SAMPLES = 512
private const val MIN_WINDOW_SAMPLES = 128
private const val MIN_RMS = 0.004
private const val MIN_FREQ_HZ = 78.0
private const val MAX_FREQ_HZ = 1120.0
private const val DIP_THRESHOLD = 0.20
private const val MAX_APERIODICITY = 0.35
private const val EPSILON = 1e-12
private const val ENERGY_BLOCKS = 8

/**
 * YIN-style fundamental-frequency estimator with cumulative-mean normalized difference,
 * parabolic interpolation and RMS/sustain gating.
 *
 * Supports mono PCM frames and estimates pitch in the E2..C6 range (with margin for detuning).
 */
internal class PitchDetector {

    fun detect(samples: ShortArray, sampleRate: Int): PitchEstimate? {
        val n = samples.size
        if (n < MIN_FRAME_SAMPLES || sampleRate <= 0) return null

        val x = DoubleArray(n)
        var sumSquares = 0.0
        for (i in 0 until n) {
            val value = samples[i] / FULL_SCALE
            x[i] = value
            sumSquares += value * value
        }
        val rms = sqrt(sumSquares / n)
        if (!rms.isFinite() || rms < MIN_RMS) return null
        if (!hasSustainedEnergy(x, rms)) return null

        val maxLagCapacity = ceil(sampleRate / MIN_FREQ_HZ).toInt() + 2
        val maxLag = minOf(maxLagCapacity, n / 2)
        val window = n - maxLag
        if (maxLag < 4 || window < MIN_WINDOW_SAMPLES) return null

        val difference = DoubleArray(maxLag + 1)
        for (tau in 1..maxLag) {
            var sum = 0.0
            var j = 0
            while (j < window) {
                val delta = x[j] - x[j + tau]
                sum += delta * delta
                j++
            }
            difference[tau] = sum
        }

        val normalized = DoubleArray(maxLag + 1)
        normalized[0] = 1.0
        var cumulative = 0.0
        for (tau in 1..maxLag) {
            cumulative += difference[tau]
            normalized[tau] = if (cumulative > EPSILON) {
                difference[tau] * tau / cumulative
            } else {
                1.0
            }
        }

        var tau0 = -1
        var tau = 2
        while (tau < maxLag) {
            val value = normalized[tau]
            if (value < DIP_THRESHOLD &&
                value <= normalized[tau - 1] &&
                value <= normalized[tau + 1]
            ) {
                tau0 = tau
                break
            }
            tau++
        }

        if (tau0 < 0) {
            var bestIndex = 2
            var bestValue = normalized[2]
            var index = 3
            while (index < maxLag) {
                val value = normalized[index]
                if (value < bestValue) {
                    bestValue = value
                    bestIndex = index
                }
                index++
            }
            if (!bestValue.isFinite() || bestValue > MAX_APERIODICITY) return null
            tau0 = bestIndex
        }

        while (tau0 > 2 && normalized[tau0 - 1] < normalized[tau0]) tau0--
        while (tau0 < maxLag - 1 && normalized[tau0 + 1] < normalized[tau0]) tau0++
        if (tau0 <= 1 || tau0 >= maxLag) return null

        val s0 = difference[tau0 - 1]
        val s1 = difference[tau0]
        val s2 = difference[tau0 + 1]
        val denominator = 2.0 * (s0 - 2.0 * s1 + s2)
        val rawOffset = if (abs(denominator) > EPSILON) (s0 - s2) / denominator else 0.0
        val offset = if (rawOffset.isFinite()) rawOffset.coerceIn(-0.5, 0.5) else 0.0
        val refinedTau = tau0 + offset
        if (!refinedTau.isFinite() || refinedTau <= 0.0) return null

        val frequency = sampleRate / refinedTau
        if (!frequency.isFinite() || frequency < MIN_FREQ_HZ || frequency > MAX_FREQ_HZ) return null

        val aperiodicity = normalized[tau0]
        val confidence = if (aperiodicity.isFinite()) {
            (1.0 - aperiodicity).coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        return PitchEstimate(
            frequencyHz = frequency.toFloat(),
            confidence = confidence.toFloat(),
        )
    }

    private fun hasSustainedEnergy(x: DoubleArray, rms: Double): Boolean {
        val blockSize = x.size / ENERGY_BLOCKS
        if (blockSize < 16) return true
        val threshold = maxOf(MIN_RMS * 0.5, rms * 0.25)
        var loudBlocks = 0
        for (block in 0 until ENERGY_BLOCKS) {
            val start = block * blockSize
            var sum = 0.0
            var i = start
            val end = start + blockSize
            while (i < end) {
                sum += x[i] * x[i]
                i++
            }
            val blockRms = sqrt(sum / blockSize)
            if (blockRms >= threshold) loudBlocks++
        }
        return loudBlocks >= ENERGY_BLOCKS / 2
    }
}
