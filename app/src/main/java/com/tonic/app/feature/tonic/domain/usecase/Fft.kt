package com.tonic.app.feature.tonic.domain.usecase

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * In-place radix-2 Cooley-Tukey FFT of a fixed power-of-two [size].
 *
 * [magnitudeSpectrum] zero-pads or truncates the input to [size] and returns the non-negative
 * frequency magnitudes for bins 0..size/2.
 */
internal class Fft(val size: Int) {

    private val cosTable: DoubleArray
    private val sinTable: DoubleArray

    init {
        val half = size / 2
        cosTable = DoubleArray(half)
        sinTable = DoubleArray(half)
        if (half > 0 && size > 0) {
            for (k in 0 until half) {
                val angle = -2.0 * PI * k / size
                cosTable[k] = cos(angle)
                sinTable[k] = sin(angle)
            }
        }
    }

    fun magnitudeSpectrum(input: DoubleArray): DoubleArray {
        val n = size
        if (n <= 0) return DoubleArray(0)

        val re = DoubleArray(n)
        val im = DoubleArray(n)
        val limit = minOf(n, input.size)
        for (i in 0 until limit) {
            re[i] = input[i]
        }

        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val temporary = re[i]
                re[i] = re[j]
                re[j] = temporary
            }
        }

        var length = 2
        while (length <= n) {
            val half = length shr 1
            val step = n / length
            var start = 0
            while (start < n) {
                var k = 0
                while (k < half) {
                    val u = start + k
                    val v = u + half
                    val twiddle = k * step
                    val c = cosTable[twiddle]
                    val s = sinTable[twiddle]
                    val tRe = re[v] * c - im[v] * s
                    val tIm = re[v] * s + im[v] * c
                    re[v] = re[u] - tRe
                    im[v] = im[u] - tIm
                    re[u] += tRe
                    im[u] += tIm
                    k++
                }
                start += length
            }
            length = length shl 1
        }

        val outputSize = n / 2 + 1
        val magnitudes = DoubleArray(outputSize)
        for (k in 0 until outputSize) {
            magnitudes[k] = sqrt(re[k] * re[k] + im[k] * im[k])
        }
        return magnitudes
    }
}
