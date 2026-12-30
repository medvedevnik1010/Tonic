package com.tonic.app.core.audio

/**
 * One chunk of mono 16-bit PCM audio captured from the device microphone.
 *
 * [samples] holds signed PCM values in the range -32768..32767.
 */
class AudioFrame(
    val samples: ShortArray,
    val sampleRate: Int,
)
