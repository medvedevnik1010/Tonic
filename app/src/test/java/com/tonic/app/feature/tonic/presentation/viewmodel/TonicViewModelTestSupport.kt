@file:OptIn(ExperimentalCoroutinesApi::class)

package com.tonic.app.feature.tonic.presentation.viewmodel

import com.tonic.app.core.audio.AudioFrame
import com.tonic.app.core.audio.AudioFrameSource
import com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCase
import com.tonic.app.feature.tonic.domain.usecase.TEST_SAMPLE_RATE
import com.tonic.app.feature.tonic.domain.usecase.sineFrame
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** Creates a [TonicViewModel] wired to a real use case backed by [source]. */
internal fun TestScope.newViewModel(
    source: AudioFrameSource,
    dispatcher: CoroutineDispatcher = Dispatchers.Main,
): TonicViewModel = TonicViewModel(
    ObserveTonicAnalysisUseCase(
        audioFrameSource = source,
        analysisDispatcher = dispatcher,
    ),
)

/** Emits [frames] sine frames at [frequencyHz] and drains the test dispatcher after each. */
internal fun TestScope.emitTone(
    source: ControllableAudioFrameSource,
    frames: Int = 2,
    frequencyHz: Double = 440.0,
) {
    repeat(frames) {
        source.emit(AudioFrame(sineFrame(frequencyHz), TEST_SAMPLE_RATE))
        advanceUntilIdle()
    }
}

/**
 * Grants permission while the app is inactive, then brings the app to the foreground so the
 * ViewModel starts listening automatically without emitting a permission request.
 */
internal fun TestScope.startListening(
    viewModel: TonicViewModel,
    source: ControllableAudioFrameSource,
) {
    viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
    viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
    advanceUntilIdle()
    assertTrue(
        "Expected listening after activation with granted permission",
        viewModel.state.value.isListening,
    )
    assertEquals(1, source.activeCollectors)
}
