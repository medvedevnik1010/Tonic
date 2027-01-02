package com.tonic.app.feature.tonic.presentation.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.tonic.app.R
import com.tonic.app.core.ui.theme.AppTheme
import com.tonic.app.core.ui.theme.Spacing
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.ui.component.ReferenceStepperCard

/**
 * Stateless settings screen: renders [state] and forwards user intents through [onEvent].
 *
 * Currently hosts the A4 reference pitch setting that used to live on the main tuner screen.
 */
@Composable
fun SettingsView(
    state: TonicUiState,
    onEvent: (TonicUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        SettingsHeader(
            onBack = onBack,
            modifier = Modifier.fillMaxWidth(),
        )
        ReferenceStepperCard(
            referenceA4Hz = state.referenceA4Hz,
            canDecrease = state.canDecreaseReference,
            canIncrease = state.canIncreaseReference,
            onDecrease = { onEvent(TonicUiEvent.DecreaseReferenceClicked) },
            onIncrease = { onEvent(TonicUiEvent.IncreaseReferenceClicked) },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.tonic_settings_reference_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsHeader(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.tonic_settings_back_description),
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        Column {
            Text(
                text = stringResource(R.string.tonic_settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.tonic_settings_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Settings light", showBackground = true, widthDp = 400)
@Composable
private fun SettingsViewLightPreview() {
    AppTheme(darkTheme = false) {
        SettingsView(
            state = sampleTonicUiState(
                isListening = false,
                note = null,
                chord = null,
                inputLevel = 0f,
            ),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(
    name = "Settings dark",
    showBackground = true,
    widthDp = 400,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SettingsViewDarkPreview() {
    AppTheme(darkTheme = true) {
        SettingsView(
            state = sampleTonicUiState(
                isListening = false,
                note = null,
                chord = null,
                inputLevel = 0f,
                referenceA4Hz = 442,
            ),
            onEvent = {},
            onBack = {},
        )
    }
}
