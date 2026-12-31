package com.tonic.app.feature.tonic.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import app.cash.turbine.test
import com.tonic.app.R
import com.tonic.app.core.audio.AudioCaptureException
import com.tonic.app.core.audio.AudioFrame
import com.tonic.app.core.audio.AudioFrameSource
import com.tonic.app.core.testing.MainDispatcherRule
import com.tonic.app.core.ui.UiText
import com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCase
import com.tonic.app.feature.tonic.domain.usecase.TEST_SAMPLE_RATE
import com.tonic.app.feature.tonic.domain.usecase.sineFrame
import com.tonic.app.feature.tonic.domain.usecase.triadFrame
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEffect
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.model.ChordQualityUi
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

@OptIn(ExperimentalCoroutinesApi::class)
class TonicViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    /**
     * Controllable [AudioFrameSource] used with the real [ObserveTonicAnalysisUseCase].
     *
     * Tracks how many times capture was started/active so restarts and cancellation (background,
     * reference change, ViewModel clear) can be asserted. Supports failing either when the stream
     * starts or after frames have already been emitted.
     */
    private class ControllableAudioFrameSource : AudioFrameSource {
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

    private fun TestScope.newViewModel(
        source: AudioFrameSource,
        dispatcher: CoroutineDispatcher = mainDispatcherRule.dispatcher,
    ): TonicViewModel = TonicViewModel(
        ObserveTonicAnalysisUseCase(
            audioFrameSource = source,
            analysisDispatcher = dispatcher,
        ),
    )

    private fun TestScope.emitTone(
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
    private fun TestScope.startListening(
        viewModel: TonicViewModel,
        source: ControllableAudioFrameSource,
    ) {
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()
        assertTrue("Expected listening after activation with granted permission", viewModel.state.value.isListening)
        assertEquals(1, source.activeCollectors)
    }

    // --- Initial state ------------------------------------------------------

    @Test
    fun `initial state is idle with 440 Hz reference and unknown permission`() = runTest {
        val viewModel = newViewModel(ControllableAudioFrameSource())

        val state = viewModel.state.value
        assertFalse(state.isListening)
        assertNull(state.note)
        assertNull(state.chord)
        assertEquals(0f, state.inputLevel, 0f)
        assertEquals(440, state.referenceA4Hz)
        assertEquals(PermissionStatusUi.UNKNOWN, state.permission)
        assertNull(state.error)
        assertFalse(state.isDetecting)
        assertFalse(state.isWaiting)
        assertTrue(state.canIncreaseReference)
        assertTrue(state.canDecreaseReference)
        assertEquals(0, state.inputLevelPercent)
    }

    // --- Foreground / background lifecycle and permission flow --------------

    @Test
    fun `AppActiveChanged true with UNKNOWN permission emits RequestMicrophonePermission once and repeats are deduped`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
            expectNoEvents()
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = false))
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isListening)
        assertEquals(PermissionStatusUi.UNKNOWN, state.permission)
        assertNull(state.note)
        assertNull(state.error)
        assertEquals(0, source.totalCollections)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `AppActiveChanged true with DENIED_CAN_ASK_AGAIN does not auto request or listen`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = true))
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, viewModel.state.value.permission)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, state.permission)
        assertFalse(state.isListening)
        assertNull(state.error)
        assertEquals(0, source.totalCollections)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `AppActiveChanged true with DENIED_PERMANENTLY does not auto request or listen`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = false))
        assertEquals(PermissionStatusUi.DENIED_PERMANENTLY, viewModel.state.value.permission)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.DENIED_PERMANENTLY, state.permission)
        assertFalse(state.isListening)
        assertNull(state.error)
        assertEquals(0, source.totalCollections)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `PermissionResult granted while active auto starts listening`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, state.permission)
        assertTrue(state.isListening)
        assertTrue(state.isWaiting)
        assertNull(state.note)
        assertNull(state.chord)
        assertNull(state.error)
        assertEquals(1, source.totalCollections)
        assertEquals(1, source.activeCollectors)
    }

    @Test
    fun `PermissionResult granted while inactive sets GRANTED without starting capture`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, state.permission)
        assertFalse(state.isListening)
        assertNull(state.error)
        assertEquals(0, source.totalCollections)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `AppActiveChanged true with GRANTED permission auto starts listening`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, state.permission)
        assertTrue(state.isListening)
        assertTrue(state.isWaiting)
        assertNull(state.note)
        assertNull(state.chord)
        assertNull(state.error)
        assertEquals(1, source.totalCollections)
        assertEquals(1, source.activeCollectors)
    }

    @Test
    fun `analysis frames flow into state with sanitized note chord and input level`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)

        emitTone(source, frames = 2, frequencyHz = 440.0)

        val state = viewModel.state.value
        assertTrue(state.isListening)
        assertTrue(state.isDetecting)
        val note = state.note
        assertNotNull(note)
        note!!
        assertEquals("A", note.noteName)
        assertEquals(4, note.octave)
        assertEquals("440.0", note.frequencyText)
        assertTrue("Expected |cents| <= 2 but was ${note.cents}", abs(note.cents) <= 2)
        assertTrue(note.isInTune)
        assertEquals(if (note.cents > 0) "+${note.cents}" else note.cents.toString(), note.centsText)
        assertTrue(note.confidencePercent in 0..100)
        assertNull(state.chord)
        assertTrue("inputLevel must be finite", state.inputLevel.isFinite())
        assertTrue("inputLevel must be in 0..1", state.inputLevel in 0f..1f)
        assertTrue("inputLevel should be positive for a tone", state.inputLevel > 0f)
        assertTrue(state.inputLevelPercent in 0..100)
        assertNull(state.error)
    }

    @Test
    fun `chord frames update chord state with symbol quality and confidence`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)

        val frame = triadFrame(rootMidi = 57, thirdMidi = 60, fifthMidi = 64) // A3 C4 E4
        repeat(2) {
            source.emit(AudioFrame(frame, TEST_SAMPLE_RATE))
            advanceUntilIdle()
        }

        val chord = viewModel.state.value.chord
        assertNotNull("Expected chord after two consistent frames", chord)
        chord!!
        assertEquals("Am", chord.symbol)
        assertEquals(ChordQualityUi.MINOR, chord.quality)
        assertTrue(chord.confidencePercent in 0..100)
        assertTrue(viewModel.state.value.isListening)
    }

    @Test
    fun `PermissionResult denied with canAskAgain true sets DENIED_CAN_ASK_AGAIN`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = true))

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, state.permission)
        assertFalse(state.isListening)
        assertNull(state.error)
        assertEquals(0, source.totalCollections)
    }

    @Test
    fun `PermissionResult denied with canAskAgain false sets DENIED_PERMANENTLY`() = runTest {
        val viewModel = newViewModel(ControllableAudioFrameSource())

        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = false))

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.DENIED_PERMANENTLY, state.permission)
        assertFalse(state.isListening)
        assertNull(state.error)
    }

    @Test
    fun `OpenSettingsClicked emits OpenAppSettings effect`() = runTest {
        val viewModel = newViewModel(ControllableAudioFrameSource())

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.OpenSettingsClicked)
            assertEquals(TonicUiEffect.OpenAppSettings, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(PermissionStatusUi.UNKNOWN, viewModel.state.value.permission)
        assertFalse(viewModel.state.value.isListening)
    }

    @Test
    fun `PermissionStateChecked true while active auto starts listening`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, state.permission)
        assertTrue(state.isListening)
        assertNull(state.error)
        assertEquals(1, source.totalCollections)
        assertEquals(1, source.activeCollectors)
    }

    @Test
    fun `PermissionStateChecked true while inactive sets GRANTED without starting capture`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.effects.test {
            expectNoEvents()
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, state.permission)
        assertFalse(state.isListening)
        assertNull(state.error)
        assertEquals(0, source.totalCollections)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `PermissionStateChecked true after settings grant clears PermissionDenied error and starts listening`() = runTest {
        val source = ControllableAudioFrameSource().apply {
            failure = SecurityException("recording permission missing")
        }
        val viewModel = newViewModel(source)

        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, failed.permission)
        assertEquals(
            UiText.Resource(R.string.tonic_error_permission_denied),
            failed.error,
        )
        assertFalse(failed.isListening)
        assertEquals(0, source.activeCollectors)

        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
        advanceUntilIdle()
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, viewModel.state.value.permission)

        source.failure = null
        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = true))
        advanceUntilIdle()

        val synced = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, synced.permission)
        assertNull(synced.error)
        assertTrue(synced.isListening)
        assertEquals(2, source.totalCollections)
        assertEquals(1, source.activeCollectors)

        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
    }

    @Test
    fun `PermissionStateChecked false while GRANTED stops capture clears note chord and level and sets DENIED_CAN_ASK_AGAIN`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
        assertTrue(viewModel.state.value.inputLevel > 0f)

        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, state.permission)
        assertFalse(state.isListening)
        assertNull(state.note)
        assertNull(state.chord)
        assertEquals(0f, state.inputLevel, 0f)
        assertNull(state.error)
        assertEquals(0, source.activeCollectors)
        assertEquals(1, source.totalCollections)
    }

    @Test
    fun `PermissionStateChecked false while UNKNOWN and active does not duplicate the initial permission request`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        assertEquals(PermissionStatusUi.UNKNOWN, viewModel.state.value.permission)
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.totalCollections)
    }

    @Test
    fun `PermissionStateChecked false while UNKNOWN and inactive emits nothing until activation requests once`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
            expectNoEvents()
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        assertEquals(PermissionStatusUi.UNKNOWN, viewModel.state.value.permission)
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.totalCollections)
    }

    @Test
    fun `PermissionStateChecked false leaves UNKNOWN and denied states unchanged`() = runTest {
        val viewModel = newViewModel(ControllableAudioFrameSource())

        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
        assertEquals(PermissionStatusUi.UNKNOWN, viewModel.state.value.permission)

        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, viewModel.state.value.permission)

        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = false))
        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
        assertEquals(PermissionStatusUi.DENIED_PERMANENTLY, viewModel.state.value.permission)
    }

    // --- Background / foreground capture lifecycle --------------------------

    @Test
    fun `AppActiveChanged false cancels active capture clears state and does not restart while inactive`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
        assertTrue(viewModel.state.value.inputLevel > 0f)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = false))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val stopped = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, stopped.permission)
        assertFalse(stopped.isListening)
        assertNull(stopped.note)
        assertNull(stopped.chord)
        assertEquals(0f, stopped.inputLevel, 0f)
        assertNull(stopped.error)
        assertEquals(0, source.activeCollectors)
        assertEquals(1, source.totalCollections)

        // The app is still in the background: a permission state sync must not restart capture.
        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = true))
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.activeCollectors)
        assertEquals(1, source.totalCollections)
    }

    @Test
    fun `background then foreground cancels and restarts capture repeatedly`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)

        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = false))
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.activeCollectors)

        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()
        val restarted = viewModel.state.value
        assertTrue(restarted.isListening)
        assertNull("Restart must clear the previous note", restarted.note)
        assertNull(restarted.chord)
        assertEquals(0f, restarted.inputLevel, 0f)
        assertEquals(2, source.totalCollections)
        assertEquals(1, source.activeCollectors)

        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)

        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = false))
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.activeCollectors)
        assertNull(viewModel.state.value.note)

        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isListening)
        assertEquals(3, source.totalCollections)
        assertEquals(1, source.activeCollectors)
    }

    @Test
    fun `background then foreground after an error restarts listening and clears the error`() = runTest {
        val source = ControllableAudioFrameSource().apply {
            failure = AudioCaptureException("capture failed")
        }
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertEquals(UiText.Resource(R.string.tonic_error_audio_unavailable), failed.error)
        assertFalse(failed.isListening)
        assertEquals(0, source.activeCollectors)

        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = false))
        advanceUntilIdle()
        assertEquals(0, source.activeCollectors)
        assertEquals(1, source.totalCollections)

        source.failure = null
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val restarted = viewModel.state.value
        assertTrue(restarted.isListening)
        assertNull(restarted.error)
        assertEquals(2, source.totalCollections)
        assertEquals(1, source.activeCollectors)

        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
    }

    // --- Reference A4 -------------------------------------------------------

    @Test
    fun `reference steps clamp to 415 and 466 and flags reflect the bounds`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        repeat(26) { viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked) }
        assertEquals(466, viewModel.state.value.referenceA4Hz)
        assertFalse(viewModel.state.value.canIncreaseReference)
        assertTrue(viewModel.state.value.canDecreaseReference)

        viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked)
        assertEquals(466, viewModel.state.value.referenceA4Hz)

        repeat(60) { viewModel.onEvent(TonicUiEvent.DecreaseReferenceClicked) }
        assertEquals(415, viewModel.state.value.referenceA4Hz)
        assertFalse(viewModel.state.value.canDecreaseReference)
        assertTrue(viewModel.state.value.canIncreaseReference)

        viewModel.onEvent(TonicUiEvent.DecreaseReferenceClicked)
        assertEquals(415, viewModel.state.value.referenceA4Hz)

        advanceUntilIdle()
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.totalCollections)
    }

    @Test
    fun `reference step while idle does not start capture`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked)
        advanceUntilIdle()

        assertEquals(441, viewModel.state.value.referenceA4Hz)
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.totalCollections)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `reference step while listening restarts stream with new reference and stays listening`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        emitTone(source, frames = 2, frequencyHz = 440.0)
        assertEquals("A", viewModel.state.value.note?.noteName)
        assertEquals(0, viewModel.state.value.note?.cents)

        viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked)
        viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked)
        advanceUntilIdle()

        val restarted = viewModel.state.value
        assertEquals(442, restarted.referenceA4Hz)
        assertTrue(restarted.isListening)
        assertNull("Restart must clear the previous note", restarted.note)
        assertNull(restarted.chord)
        assertEquals(0f, restarted.inputLevel, 0f)
        assertEquals(2, source.totalCollections)
        assertEquals(1, source.activeCollectors)

        emitTone(source, frames = 2, frequencyHz = 440.0)
        val note = viewModel.state.value.note
        assertNotNull(note)
        note!!
        assertEquals("A", note.noteName)
        assertEquals(4, note.octave)
        assertEquals(-8, note.cents)
        assertEquals("-8", note.centsText)
        assertFalse(note.isInTune)
        assertTrue(viewModel.state.value.isListening)
    }

    @Test
    fun `reference step at bound while listening does not restart capture`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        repeat(26) { viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked) }
        assertEquals(466, viewModel.state.value.referenceA4Hz)

        startListening(viewModel, source)
        assertEquals(1, source.totalCollections)
        assertEquals(1, source.activeCollectors)

        viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked)
        advanceUntilIdle()

        assertEquals(466, viewModel.state.value.referenceA4Hz)
        assertTrue(viewModel.state.value.isListening)
        assertEquals(1, source.totalCollections)
        assertEquals(1, source.activeCollectors)
    }

    // --- Settings navigation ------------------------------------------------

    @Test
    fun `SettingsMenuClicked while idle emits OpenSettingsScreen and preserves state`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        repeat(3) { viewModel.onEvent(TonicUiEvent.IncreaseReferenceClicked) }
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = true))
        advanceUntilIdle()

        val before = viewModel.state.value
        assertEquals(443, before.referenceA4Hz)
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, before.permission)
        assertFalse(before.isListening)
        assertNull(before.error)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            assertEquals(TonicUiEffect.OpenSettingsScreen, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        assertEquals(before, viewModel.state.value)
        assertFalse(viewModel.state.value.isListening)
        assertEquals(443, viewModel.state.value.referenceA4Hz)
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, viewModel.state.value.permission)
        assertEquals(0, source.totalCollections)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `SettingsMenuClicked while idle preserves an existing error`() = runTest {
        val source = ControllableAudioFrameSource().apply {
            failure = SecurityException("recording permission missing")
        }
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val before = viewModel.state.value
        assertFalse(before.isListening)
        assertEquals(UiText.Resource(R.string.tonic_error_permission_denied), before.error)
        assertEquals(0, source.activeCollectors)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            assertEquals(TonicUiEffect.OpenSettingsScreen, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        assertEquals(before, viewModel.state.value)
        assertFalse(viewModel.state.value.isListening)
        assertEquals(UiText.Resource(R.string.tonic_error_permission_denied), viewModel.state.value.error)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `SettingsMenuClicked while listening keeps capture active and emits OpenSettingsScreen`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
        assertTrue(viewModel.state.value.inputLevel > 0f)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            assertEquals(TonicUiEffect.OpenSettingsScreen, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, state.permission)
        assertTrue("Opening settings must keep listening active", state.isListening)
        assertNotNull("Detected note must be preserved while navigating", state.note)
        assertTrue(state.inputLevel > 0f)
        assertNull(state.error)
        assertEquals(440, state.referenceA4Hz)
        assertEquals(1, source.activeCollectors)
        assertEquals(1, source.totalCollections)

        // Frames continue to be processed while the settings destination is shown.
        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
    }

    @Test
    fun `repeated SettingsMenuClicked while navigation pending emits only one OpenSettingsScreen and keeps capture active`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            assertEquals(TonicUiEffect.OpenSettingsScreen, awaitItem())
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.isListening)
        assertNotNull(state.note)
        assertNull(state.error)
        assertEquals(1, source.activeCollectors)
        assertEquals(1, source.totalCollections)
    }

    @Test
    fun `SettingsScreenClosed clears pending guard so SettingsMenuClicked emits OpenSettingsScreen again`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            assertEquals(TonicUiEffect.OpenSettingsScreen, awaitItem())
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            expectNoEvents()
            viewModel.onEvent(TonicUiEvent.SettingsScreenClosed)
            viewModel.onEvent(TonicUiEvent.SettingsMenuClicked)
            assertEquals(TonicUiEffect.OpenSettingsScreen, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isListening)
        assertEquals(1, source.activeCollectors)
        assertEquals(1, source.totalCollections)
    }

    // --- Failures and retry -------------------------------------------------

    @Test
    fun `PermissionDenied failure stops listening clears state and Retry requests permission`() = runTest {
        val source = ControllableAudioFrameSource().apply {
            failure = SecurityException("missing RECORD_AUDIO")
        }
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, failed.permission)
        assertFalse(failed.isListening)
        assertNull(failed.note)
        assertNull(failed.chord)
        assertEquals(0f, failed.inputLevel, 0f)
        assertEquals(UiText.Resource(R.string.tonic_error_permission_denied), failed.error)
        assertEquals(0, source.activeCollectors)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.RetryClicked)
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isListening)
        assertEquals(1, source.totalCollections)
    }

    @Test
    fun `AudioUnavailable failure stops listening and Retry restarts clearing the error`() = runTest {
        val source = ControllableAudioFrameSource().apply {
            failure = AudioCaptureException("capture failed")
        }
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, failed.permission)
        assertFalse(failed.isListening)
        assertNull(failed.note)
        assertNull(failed.chord)
        assertEquals(0f, failed.inputLevel, 0f)
        assertEquals(UiText.Resource(R.string.tonic_error_audio_unavailable), failed.error)
        assertEquals(0, source.activeCollectors)

        source.failure = null
        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.RetryClicked)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val retried = viewModel.state.value
        assertTrue(retried.isListening)
        assertNull(retried.error)
        assertEquals(2, source.totalCollections)
        assertEquals(1, source.activeCollectors)

        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
    }

    @Test
    fun `UnknownError failure stops listening and Retry restarts clearing the error`() = runTest {
        val source = ControllableAudioFrameSource().apply {
            failure = IllegalStateException("unexpected failure")
        }
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertFalse(failed.isListening)
        assertNull(failed.note)
        assertNull(failed.chord)
        assertEquals(0f, failed.inputLevel, 0f)
        assertEquals(UiText.Resource(R.string.tonic_error_unknown), failed.error)
        assertEquals(0, source.activeCollectors)

        source.failure = null
        viewModel.onEvent(TonicUiEvent.RetryClicked)
        advanceUntilIdle()

        val retried = viewModel.state.value
        assertTrue(retried.isListening)
        assertNull(retried.error)
        assertEquals(2, source.totalCollections)
        assertEquals(1, source.activeCollectors)
    }

    @Test
    fun `failure while listening clears a previously detected note chord and input level`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
        assertTrue(viewModel.state.value.inputLevel > 0f)

        source.failActiveCapture(AudioCaptureException("recording failed"))
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertFalse(failed.isListening)
        assertNull(failed.note)
        assertNull(failed.chord)
        assertEquals(0f, failed.inputLevel, 0f)
        assertEquals(UiText.Resource(R.string.tonic_error_audio_unavailable), failed.error)
        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `RetryClicked with DENIED_PERMANENTLY emits OpenAppSettings`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = false, canAskAgain = false))

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.RetryClicked)
            assertEquals(TonicUiEffect.OpenAppSettings, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.totalCollections)
    }

    @Test
    fun `RetryClicked with UNKNOWN permission emits RequestMicrophonePermission`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.RetryClicked)
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isListening)
        assertEquals(0, source.totalCollections)
    }

    @Test
    fun `clearing the ViewModel cancels active capture`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        startListening(viewModel, source)
        assertEquals(1, source.activeCollectors)

        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = viewModel as T
        }
        val stored = ViewModelProvider(store, factory)[TonicViewModel::class.java]
        assertTrue(stored === viewModel)

        store.clear()
        advanceUntilIdle()

        assertEquals(0, source.activeCollectors)
    }

    @Test
    fun `state never carries an effect and effects are delivered through the channel`() = runTest {
        val source = ControllableAudioFrameSource()
        val viewModel = newViewModel(source)
        val initial: TonicUiState = viewModel.state.value

        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
            assertEquals(TonicUiEffect.RequestMicrophonePermission, awaitItem())
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }

        // State is unchanged by an effect-only event; the effect came only through the channel.
        assertEquals(initial, viewModel.state.value)
    }
}
