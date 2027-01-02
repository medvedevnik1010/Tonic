package com.tonic.app.feature.tonic.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tonic.app.feature.tonic.domain.error.TonicError
import com.tonic.app.feature.tonic.domain.usecase.ObserveTonicAnalysisUseCase
import com.tonic.app.feature.tonic.presentation.mapper.sanitizeInputLevel
import com.tonic.app.feature.tonic.presentation.mapper.toChordUi
import com.tonic.app.feature.tonic.presentation.mapper.toNoteUi
import com.tonic.app.feature.tonic.presentation.mapper.toUiText
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_MAX_REFERENCE_A4_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_MIN_REFERENCE_A4_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TONIC_REFERENCE_STEP_HZ
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEffect
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns the Tonic screen state.
 *
 * Depends only on [ObserveTonicAnalysisUseCase]. Permission UI state lives here, while the
 * actual system permission request / settings intent are one-time effects handled by the Screen.
 */
class TonicViewModel(
    private val observeTonicAnalysisUseCase: ObserveTonicAnalysisUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(TonicUiState())
    val state: StateFlow<TonicUiState> = _state.asStateFlow()

    private val _effects = Channel<TonicUiEffect>(Channel.BUFFERED)
    val effects: Flow<TonicUiEffect> = _effects.receiveAsFlow()

    private var captureJob: Job? = null
    private var captureGeneration: Long = 0L
    private var lastError: TonicError? = null
    private var settingsNavigationPending: Boolean = false
    private var isAppActive: Boolean = false
    private var initialPermissionRequestSent: Boolean = false

    fun onEvent(event: TonicUiEvent) {
        when (event) {
            is TonicUiEvent.AppActiveChanged -> onAppActiveChanged(event.isActive)
            TonicUiEvent.RetryClicked -> onRetryClicked()
            TonicUiEvent.IncreaseReferenceClicked -> onReferenceStep(TONIC_REFERENCE_STEP_HZ)
            TonicUiEvent.DecreaseReferenceClicked -> onReferenceStep(-TONIC_REFERENCE_STEP_HZ)
            TonicUiEvent.OpenSettingsClicked -> _effects.trySend(TonicUiEffect.OpenAppSettings)
            TonicUiEvent.SettingsMenuClicked -> onSettingsMenuClicked()
            TonicUiEvent.SettingsScreenClosed -> settingsNavigationPending = false
            is TonicUiEvent.PermissionResult -> onPermissionResult(event)
            is TonicUiEvent.PermissionStateChecked -> onPermissionStateChecked(event.granted)
        }
    }

    private fun onAppActiveChanged(active: Boolean) {
        if (isAppActive == active) return
        isAppActive = active
        if (active) {
            when (_state.value.permission) {
                PermissionStatusUi.GRANTED -> {
                    if (!_state.value.isListening) startListening()
                }
                PermissionStatusUi.UNKNOWN -> requestInitialPermissionIfNeeded()
                PermissionStatusUi.DENIED_CAN_ASK_AGAIN,
                PermissionStatusUi.DENIED_PERMANENTLY,
                -> Unit
            }
        } else if (_state.value.isListening) {
            stopListening()
        }
    }

    private fun onPermissionResult(result: TonicUiEvent.PermissionResult) {
        if (result.granted) {
            lastError = null
            initialPermissionRequestSent = true
            _state.update {
                it.copy(
                    permission = PermissionStatusUi.GRANTED,
                    error = null,
                )
            }
            if (isAppActive && !_state.value.isListening) {
                startListening()
            }
        } else {
            val status = if (result.canAskAgain) {
                PermissionStatusUi.DENIED_CAN_ASK_AGAIN
            } else {
                PermissionStatusUi.DENIED_PERMANENTLY
            }
            _state.update {
                it.copy(
                    permission = status,
                    error = null,
                )
            }
        }
    }

    private fun onPermissionStateChecked(granted: Boolean) {
        val current = _state.value
        if (granted) {
            val clearsPermissionError = lastError is TonicError.PermissionDenied
            if (clearsPermissionError) {
                lastError = null
            }
            if (current.permission != PermissionStatusUi.GRANTED || clearsPermissionError) {
                _state.update {
                    it.copy(
                        permission = PermissionStatusUi.GRANTED,
                        error = if (clearsPermissionError) null else it.error,
                    )
                }
            }
            if (isAppActive && !_state.value.isListening) {
                startListening()
            }
        } else if (current.permission == PermissionStatusUi.GRANTED) {
            if (_state.value.isListening) {
                stopListening()
            }
            lastError = null
            _state.update {
                it.copy(
                    permission = PermissionStatusUi.DENIED_CAN_ASK_AGAIN,
                    note = null,
                    chord = null,
                    inputLevel = 0f,
                    error = null,
                )
            }
        } else if (
            current.permission == PermissionStatusUi.UNKNOWN &&
            isAppActive
        ) {
            requestInitialPermissionIfNeeded()
        }
    }

    private fun requestInitialPermissionIfNeeded() {
        if (initialPermissionRequestSent) return
        initialPermissionRequestSent = true
        val sent = _effects.trySend(TonicUiEffect.RequestMicrophonePermission).isSuccess
        if (!sent) {
            initialPermissionRequestSent = false
        }
    }

    private fun onSettingsMenuClicked() {
        if (settingsNavigationPending) return
        settingsNavigationPending = true
        val sent = _effects.trySend(TonicUiEffect.OpenSettingsScreen).isSuccess
        if (!sent) {
            settingsNavigationPending = false
        }
    }

    private fun onReferenceStep(deltaHz: Int) {
        val current = _state.value
        val next = (current.referenceA4Hz + deltaHz).coerceIn(
            TONIC_MIN_REFERENCE_A4_HZ,
            TONIC_MAX_REFERENCE_A4_HZ,
        )
        if (next == current.referenceA4Hz) return
        _state.update { it.copy(referenceA4Hz = next) }
        if (current.isListening) {
            startListening()
        }
    }

    private fun onRetryClicked() {
        val failure = lastError
        val permission = _state.value.permission
        when {
            permission == PermissionStatusUi.DENIED_PERMANENTLY ->
                _effects.trySend(TonicUiEffect.OpenAppSettings)

            permission == PermissionStatusUi.GRANTED && failure !is TonicError.PermissionDenied ->
                startListening()

            else -> _effects.trySend(TonicUiEffect.RequestMicrophonePermission)
        }
    }

    private fun startListening() {
        cancelCapture()
        lastError = null
        _state.update {
            it.copy(
                isListening = true,
                note = null,
                chord = null,
                inputLevel = 0f,
                error = null,
            )
        }
        val referenceA4Hz = _state.value.referenceA4Hz.toFloat()
        val generation = captureGeneration
        captureJob = viewModelScope.launch {
            observeTonicAnalysisUseCase(referenceA4Hz = referenceA4Hz).collect { result ->
                if (generation != captureGeneration) return@collect
                result
                    .onSuccess { analysis ->
                        _state.update { current ->
                            current.copy(
                                note = analysis.note?.toNoteUi(),
                                chord = analysis.chord?.toChordUi(),
                                inputLevel = sanitizeInputLevel(analysis.inputLevel),
                            )
                        }
                    }
                    .onFailure { error ->
                        if (error is CancellationException) throw error
                        handleFailure(error)
                    }
            }
        }
    }

    private fun stopListening() {
        cancelCapture()
        lastError = null
        _state.update {
            it.copy(
                isListening = false,
                note = null,
                chord = null,
                inputLevel = 0f,
                error = null,
            )
        }
    }

    private fun cancelCapture() {
        captureJob?.cancel()
        captureJob = null
        captureGeneration++
    }

    private fun handleFailure(error: Throwable) {
        val tonicError = error as? TonicError ?: TonicError.UnknownError(error)
        lastError = tonicError
        captureJob = null
        captureGeneration++
        _state.update {
            it.copy(
                isListening = false,
                note = null,
                chord = null,
                inputLevel = 0f,
                error = tonicError.toUiText(),
            )
        }
    }
}
