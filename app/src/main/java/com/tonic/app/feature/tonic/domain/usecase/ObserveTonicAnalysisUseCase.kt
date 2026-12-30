package com.tonic.app.feature.tonic.domain.usecase

import com.tonic.app.core.audio.AudioCaptureException
import com.tonic.app.core.audio.AudioFrameSource
import com.tonic.app.feature.tonic.domain.error.TonicError
import com.tonic.app.feature.tonic.domain.model.TonicAnalysis
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

private const val DEFAULT_REFERENCE_A4_HZ = 440f

/**
 * Streams [TonicAnalysis] snapshots from raw microphone frames.
 *
 * A fresh [TonicAudioAnalyzer] is created per collection, so smoothing state never leaks between
 * restarts or A4 reference changes. Failures inside the stream are emitted as [Result.failure]
 * carrying [TonicError]; [CancellationException] is always rethrown before mapping.
 */
class ObserveTonicAnalysisUseCase(
    private val audioFrameSource: AudioFrameSource,
    private val analysisDispatcher: CoroutineDispatcher,
) {

    suspend operator fun invoke(
        referenceA4Hz: Float = DEFAULT_REFERENCE_A4_HZ,
    ): Flow<Result<TonicAnalysis>> {
        val safeReference = NoteMath.sanitizeReferenceA4(referenceA4Hz)
        return flow {
            val analyzer = TonicAudioAnalyzer(safeReference)
            audioFrameSource.frames().collect { frame ->
                val analysis = analyzer.analyze(frame.samples, frame.sampleRate)
                emit(Result.success(analysis))
            }
        }
            .flowOn(analysisDispatcher)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(Result.failure(error.toTonicError()))
            }
    }
}

private fun Throwable.toTonicError(): TonicError = when (this) {
    is SecurityException -> TonicError.PermissionDenied
    is AudioCaptureException -> TonicError.AudioUnavailable
    else -> TonicError.UnknownError(this)
}
