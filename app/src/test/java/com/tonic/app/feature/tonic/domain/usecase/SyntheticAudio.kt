package com.tonic.app.feature.tonic.domain.usecase

import com.tonic.app.core.audio.AudioFrame
import com.tonic.app.core.audio.AudioFrameSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal const val TEST_SAMPLE_RATE = 48_000
internal const val TEST_FRAME_SIZE = 8_192
internal const val TEST_FRAME_DURATION_MS = TEST_FRAME_SIZE * 1000.0 / TEST_SAMPLE_RATE

/** Equal-tempered frequency (A4 = 440 Hz) for a MIDI note number. */
internal fun midiToFrequency(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

/** Converts a list of (frequency Hz, amplitude 0..1) partials into one mono PCM16 frame. */
internal fun partialsFrame(
    partials: List<Pair<Double, Double>>,
    sampleRate: Int = TEST_SAMPLE_RATE,
    size: Int = TEST_FRAME_SIZE,
): ShortArray {
    val samples = ShortArray(size)
    for (i in 0 until size) {
        var sum = 0.0
        for ((frequencyHz, amplitude) in partials) {
            sum += amplitude * sin(2.0 * PI * frequencyHz * i / sampleRate)
        }
        samples[i] = (sum * Short.MAX_VALUE).roundToInt().coerceIn(-32768, 32767).toShort()
    }
    return samples
}

/** One clean sine frame at [frequencyHz] with linear [amplitude]. */
internal fun sineFrame(
    frequencyHz: Double,
    amplitude: Double = 0.5,
    sampleRate: Int = TEST_SAMPLE_RATE,
    size: Int = TEST_FRAME_SIZE,
): ShortArray = partialsFrame(listOf(frequencyHz to amplitude), sampleRate, size)

/** One triad frame built from three equal-amplitude sine partials at the given MIDI notes. */
internal fun triadFrame(
    rootMidi: Int,
    thirdMidi: Int,
    fifthMidi: Int,
    amplitude: Double = 0.22,
): ShortArray = partialsFrame(
    listOf(
        midiToFrequency(rootMidi) to amplitude,
        midiToFrequency(thirdMidi) to amplitude,
        midiToFrequency(fifthMidi) to amplitude,
    ),
)

/** One frame of a single harmonic-rich note (fundamental plus harmonics 2..[maxHarmonic]). */
internal fun harmonicRichFrame(
    fundamentalHz: Double,
    maxHarmonic: Int = 6,
    amplitude: Double = 0.45,
): ShortArray {
    val partials = ArrayList<Pair<Double, Double>>(maxHarmonic)
    partials += fundamentalHz to amplitude
    for (harmonic in 2..maxHarmonic) {
        partials += fundamentalHz * harmonic to amplitude / harmonic
    }
    return partialsFrame(partials)
}

/** One frame of digital silence. */
internal fun silenceFrame(
    sampleRate: Int = TEST_SAMPLE_RATE,
    size: Int = TEST_FRAME_SIZE,
): ShortArray = ShortArray(size)

/** One frame of deterministic pseudo-random white noise. */
internal fun noiseFrame(
    seed: Int,
    amplitude: Double = 0.3,
    sampleRate: Int = TEST_SAMPLE_RATE,
    size: Int = TEST_FRAME_SIZE,
): ShortArray {
    val random = Random(seed)
    val scale = amplitude * Short.MAX_VALUE
    return ShortArray(size) {
        ((random.nextDouble() * 2.0 - 1.0) * scale).roundToInt().coerceIn(-32768, 32767).toShort()
    }
}

/** Emits a fixed list of frames, optionally throwing [failureAfterFrames] after them. */
internal class ListAudioFrameSource(
    private val frames: List<ShortArray>,
    private val sampleRate: Int = TEST_SAMPLE_RATE,
    private val failureAfterFrames: Throwable? = null,
) : AudioFrameSource {
    override fun frames(): Flow<AudioFrame> = flow {
        for (frame in frames) {
            emit(AudioFrame(frame, sampleRate))
        }
        failureAfterFrames?.let { throw it }
    }
}

/** Emits the next frame batch on each `frames()` collection (for restart/fresh-state tests). */
internal class SequentialAudioFrameSource(
    private val batches: List<List<ShortArray>>,
    private val sampleRate: Int = TEST_SAMPLE_RATE,
) : AudioFrameSource {
    private var collections = 0

    override fun frames(): Flow<AudioFrame> = flow {
        val batch = batches.getOrElse(collections) { emptyList() }
        collections++
        for (frame in batch) {
            emit(AudioFrame(frame, sampleRate))
        }
    }
}

/** Immediately fails with [error] when collected. */
internal class FailingAudioFrameSource(
    private val error: Throwable,
) : AudioFrameSource {
    override fun frames(): Flow<AudioFrame> = flow {
        throw error
    }
}
