package com.tonic.app.core.audio

import kotlinx.coroutines.flow.Flow

/**
 * Cold stream of microphone frames.
 *
 * Collecting the flow starts capture; cancelling collection stops it and releases the microphone.
 * Capture failures are signalled by throwing [SecurityException] (permission missing) or
 * [AudioCaptureException] (hardware/configuration failure) from the flow.
 */
interface AudioFrameSource {
    fun frames(): Flow<AudioFrame>
}
