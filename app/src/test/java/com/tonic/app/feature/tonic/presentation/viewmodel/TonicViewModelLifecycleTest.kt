package com.tonic.app.feature.tonic.presentation.viewmodel

import app.cash.turbine.test
import com.tonic.app.R
import com.tonic.app.core.audio.AudioCaptureException
import com.tonic.app.core.testing.MainDispatcherRule
import com.tonic.app.core.ui.UiText
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEffect
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TonicViewModelLifecycleTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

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
    fun `PermissionStateChecked false after a permission failure clears stale error and lastError`() = runTest {
        val source = ControllableAudioFrameSource().apply {
            failure = SecurityException("recording permission missing")
        }
        val viewModel = newViewModel(source)
        viewModel.onEvent(TonicUiEvent.PermissionResult(granted = true, canAskAgain = true))
        viewModel.onEvent(TonicUiEvent.AppActiveChanged(isActive = true))
        advanceUntilIdle()

        val failed = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, failed.permission)
        assertEquals(UiText.Resource(R.string.tonic_error_permission_denied), failed.error)
        assertFalse(failed.isListening)
        assertEquals(0, source.activeCollectors)

        // Permission is revoked while capture is already stopped: the stale error must clear.
        viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = false))
        advanceUntilIdle()

        val denied = viewModel.state.value
        assertEquals(PermissionStatusUi.DENIED_CAN_ASK_AGAIN, denied.permission)
        assertNull("Stale PermissionDenied error must be cleared on granted-to-denied sync", denied.error)
        assertFalse(denied.isListening)
        assertEquals(0, source.activeCollectors)
        assertEquals(1, source.totalCollections)

        // Granting again afterwards starts listening cleanly with no leftover error state.
        source.failure = null
        viewModel.effects.test {
            viewModel.onEvent(TonicUiEvent.PermissionStateChecked(granted = true))
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
        advanceUntilIdle()

        val restored = viewModel.state.value
        assertEquals(PermissionStatusUi.GRANTED, restored.permission)
        assertNull(restored.error)
        assertTrue(restored.isListening)
        assertEquals(2, source.totalCollections)
        assertEquals(1, source.activeCollectors)

        emitTone(source, frames = 2)
        assertNotNull(viewModel.state.value.note)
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
}
