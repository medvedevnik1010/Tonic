package com.tonic.app.core.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Captures mono PCM audio from the microphone as 48 kHz / 8192-sample frames (~170 ms).
 * Audio processing is intentionally left to the domain layer.
 */
class AndroidAudioFrameSource(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : AudioFrameSource {

    @SuppressLint("MissingPermission")
    override fun frames(): Flow<AudioFrame> = flow {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("RECORD_AUDIO permission is not granted")
        }

        val minBufferSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_ENCODING,
        )
        if (minBufferSize <= 0) {
            throw AudioCaptureException("AudioRecord is unavailable on this device")
        }

        val bufferSizeBytes = maxOf(minBufferSize, FRAME_SIZE * Short.SIZE_BYTES * BUFFER_FRAMES)
        val record = buildRecord(bufferSizeBytes)
        if (record.state != AudioRecord.STATE_INITIALIZED) {
            record.release()
            throw AudioCaptureException("Unable to initialize audio input")
        }

        val buffer = ShortArray(FRAME_SIZE)
        try {
            try {
                record.startRecording()
            } catch (error: IllegalStateException) {
                throw AudioCaptureException("Unable to start audio capture", error)
            }
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                throw AudioCaptureException("Audio input did not start recording")
            }

            while (currentCoroutineContext().isActive) {
                val read = record.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING)
                currentCoroutineContext().ensureActive()
                when {
                    read > 0 -> emit(AudioFrame(buffer.copyOf(read), SAMPLE_RATE))
                    read == 0 -> Unit
                    else -> throw AudioCaptureException("Audio input read failed with code $read")
                }
            }
        } finally {
            try {
                if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    record.stop()
                }
            } catch (_: IllegalStateException) {
                // The recorder may already be released by the platform after a device error.
            }
            record.release()
        }
    }.flowOn(ioDispatcher)

    private fun buildRecord(bufferSizeBytes: Int): AudioRecord = try {
        AudioRecord.Builder()
            .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AUDIO_ENCODING)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(CHANNEL_CONFIG)
                    .build(),
            )
            .setBufferSizeInBytes(bufferSizeBytes)
            .build()
    } catch (error: IllegalArgumentException) {
        throw AudioCaptureException("Unable to configure audio input", error)
    } catch (error: UnsupportedOperationException) {
        throw AudioCaptureException("Unable to configure audio input", error)
    }

    private companion object {
        const val SAMPLE_RATE = 48_000
        const val FRAME_SIZE = 8_192
        const val BUFFER_FRAMES = 2
        const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        const val AUDIO_ENCODING = AudioFormat.ENCODING_PCM_16BIT
    }
}
