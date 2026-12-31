package com.tonic.app.feature.tonic.presentation.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tonic.app.R
import com.tonic.app.core.ui.UiText
import com.tonic.app.core.ui.asString
import com.tonic.app.core.ui.theme.AppTheme
import com.tonic.app.core.ui.theme.Spacing
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiEvent
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.model.PermissionStatusUi
import com.tonic.app.feature.tonic.presentation.ui.component.ChordCard
import com.tonic.app.feature.tonic.presentation.ui.component.NoteHeroPanel
import com.tonic.app.feature.tonic.presentation.ui.component.TonicNoticeCard

/**
 * Stateless Tonic screen: renders [state] and forwards user intents through [onEvent].
 */
@Composable
fun TonicView(
    state: TonicUiState,
    onEvent: (TonicUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val error = state.error
    Column(
        modifier = modifier
            .fillMaxSize()
            .keepScreenOn()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.lg, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        TonicHeader(
            onSettingsClick = { onEvent(TonicUiEvent.SettingsMenuClicked) },
            modifier = Modifier.fillMaxWidth(),
        )

        when {
            error != null -> TonicNoticeCard(
                title = stringResource(R.string.tonic_error_title),
                message = error.asString(),
                icon = Icons.Rounded.Warning,
                actionLabel = stringResource(R.string.tonic_retry_action),
                onAction = { onEvent(TonicUiEvent.RetryClicked) },
                modifier = Modifier.fillMaxWidth(),
            )

            state.permission == PermissionStatusUi.DENIED_CAN_ASK_AGAIN -> TonicNoticeCard(
                title = stringResource(R.string.tonic_permission_denied_title),
                message = stringResource(R.string.tonic_permission_denied_message),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = Icons.Rounded.MicOff,
                modifier = Modifier.fillMaxWidth(),
            )

            state.permission == PermissionStatusUi.DENIED_PERMANENTLY -> TonicNoticeCard(
                title = stringResource(R.string.tonic_permission_permanently_denied_title),
                message = stringResource(R.string.tonic_permission_permanently_denied_message),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = Icons.Rounded.Lock,
                actionLabel = stringResource(R.string.tonic_open_settings_action),
                onAction = { onEvent(TonicUiEvent.OpenSettingsClicked) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        NoteHeroPanel(state = state, modifier = Modifier.fillMaxWidth())
        ChordCard(chord = state.chord, modifier = Modifier.fillMaxWidth())
        PrimaryActionArea(
            state = state,
            onEvent = onEvent,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.sm))
    }
}

@Composable
private fun TonicHeader(
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.tonic_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onSettingsClick) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.tonic_settings_open_description),
            )
        }
    }
}

@Composable
private fun PrimaryActionArea(
    state: TonicUiState,
    onEvent: (TonicUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Button(
            onClick = {
                if (state.isListening) {
                    onEvent(TonicUiEvent.StopClicked)
                } else {
                    onEvent(TonicUiEvent.StartClicked)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(18.dp),
            colors = if (state.isListening) {
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                )
            } else {
                ButtonDefaults.buttonColors()
            },
        ) {
            Icon(
                imageVector = if (state.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(Spacing.sm))
            Text(
                text = stringResource(
                    if (state.isListening) R.string.tonic_stop_action else R.string.tonic_listen_action,
                ),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        if (state.permission == PermissionStatusUi.UNKNOWN && state.error == null) {
            Spacer(Modifier.height(Spacing.sm))
            Text(
                text = stringResource(R.string.tonic_permission_required_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Preview(name = "Tonic light — detecting", showBackground = true, widthDp = 400)
@Composable
private fun TonicViewLightPreview() {
    AppTheme(darkTheme = false) {
        TonicView(state = sampleTonicUiState(), onEvent = {})
    }
}

@Preview(
    name = "Tonic dark — detecting",
    showBackground = true,
    widthDp = 400,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TonicViewDarkPreview() {
    AppTheme(darkTheme = true) {
        TonicView(state = sampleTonicUiState(), onEvent = {})
    }
}

@Preview(name = "Tonic light — waiting", showBackground = true, widthDp = 400)
@Composable
private fun TonicViewWaitingPreview() {
    AppTheme(darkTheme = false) {
        TonicView(
            state = sampleTonicUiState(
                note = null,
                chord = null,
                inputLevel = 0.08f,
            ),
            onEvent = {},
        )
    }
}

@Preview(
    name = "Tonic dark — error",
    showBackground = true,
    widthDp = 400,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TonicViewErrorPreview() {
    AppTheme(darkTheme = true) {
        TonicView(
            state = sampleTonicUiState(
                isListening = false,
                note = null,
                chord = null,
                inputLevel = 0f,
                error = UiText.Resource(R.string.tonic_error_audio_unavailable),
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Tonic light — permission blocked", showBackground = true, widthDp = 400)
@Composable
private fun TonicViewPermissionBlockedPreview() {
    AppTheme(darkTheme = false) {
        TonicView(
            state = sampleTonicUiState(
                isListening = false,
                note = null,
                chord = null,
                inputLevel = 0f,
                permission = PermissionStatusUi.DENIED_PERMANENTLY,
            ),
            onEvent = {},
        )
    }
}

@Preview(name = "Tonic light — large font", showBackground = true, widthDp = 360, fontScale = 1.3f)
@Composable
private fun TonicViewLargeFontPreview() {
    AppTheme(darkTheme = false) {
        TonicView(
            state = sampleTonicUiState(
                note = sampleNoteUi(
                    noteName = "F#",
                    octave = 3,
                    frequencyText = "185.0",
                    cents = -14,
                    centsText = "-14",
                    isInTune = false,
                ),
                chord = null,
                inputLevel = 0.64f,
            ),
            onEvent = {},
        )
    }
}
