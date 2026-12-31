package com.tonic.app.feature.tonic.presentation.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.viewmodel.TonicViewModel

/**
 * Thin adapter between navigation and [SettingsView].
 *
 * Uses the same activity-scoped [TonicViewModel] as the tuner screen so the selected A4 reference
 * pitch is shared between both screens.
 */
@Composable
fun SettingsScreen(
    viewModel: TonicViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    DisposableEffect(viewModel) {
        onDispose {
            viewModel.onEvent(TonicUiEvent.SettingsScreenClosed)
        }
    }

    SettingsView(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onNavigateBack,
        modifier = modifier,
    )
}
