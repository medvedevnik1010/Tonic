package com.tonic.app.feature.tonic.presentation.viewmodel

import com.tonic.app.core.audio.AudioFrame
import com.tonic.app.core.audio.AudioFrameSource
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/**
 * Controllable [AudioFrameSource] used with the real analysis use case.
 *
 * Tracks how many times capture was started/active so restarts and cancellation (background,
 * reference change, ViewModel clear) can be asserted. Supports failing either when the stream
 * starts or after frames have already been emitted.
 */
internal class ControllableAudioFrameSource : AudioFrameSource {
    private val frames = MutableSharedFlow<AudioFrame>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.SUSPEND,
    )
    private val midStreamFailures = MutableSharedFlow<Throwable>(extraBufferCapacity = 1)

    var failure: Throwable? = null
    var totalCollections: Int = 0
        private set
    var activeCollectors: Int = 0
        private set

    override fun frames(): Flow<AudioFrame> = flow {
        totalCollections++
        activeCollectors++
        try {
            failure?.let { throw it }
            emitAll(
                merge(
                    frames,
                    midStreamFailures.map { error -> throw error },
                ),
            )
        } finally {
            activeCollectors--
        }
    }

    fun emit(frame: AudioFrame) {
        check(activeCollectors > 0) { "No active capture collector to receive a frame" }
        check(frames.tryEmit(frame)) { "Unable to buffer frame" }
    }

    fun failActiveCapture(error: Throwable) {
        check(activeCollectors > 0) { "No active capture collector to fail" }
        check(midStreamFailures.tryEmit(error)) { "Unable to buffer failure" }
    }
}
