package com.tonic.app.feature.tonic.presentation.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tonic.app.R
import com.tonic.app.core.ui.theme.Spacing
import com.tonic.app.feature.tonic.presentation.mvi.TonicUiState
import com.tonic.app.feature.tonic.presentation.model.NoteUi

/**
 * Central hero panel: status chip, large note readout with octave, frequency and cents readout,
 * tuning gauge and input-level meter.
 */
@Composable
fun NoteHeroPanel(
    state: TonicUiState,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HeroStatusChip(state = state)
            Spacer(Modifier.height(Spacing.lg))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 128.dp),
                contentAlignment = Alignment.Center,
            ) {
                val note = state.note
                if (note != null) {
                    NoteReadout(note = note)
                } else {
                    NotePlaceholder(isListening = state.isListening)
                }
            }
            Spacer(Modifier.height(Spacing.lg))
            TuningGauge(
                cents = state.note?.cents ?: 0,
                centsText = state.note?.centsText.orEmpty(),
                isInTune = state.note?.isInTune == true,
                active = state.note != null,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Spacing.xl))
            InputLevelMeter(
                level = state.inputLevel,
                levelPercent = state.inputLevelPercent,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HeroStatusChip(
    state: TonicUiState,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.colorScheme
    val note = state.note
    val text: String
    val containerColor: Color
    val contentColor: Color
    val icon: ImageVector?
    when {
        note != null && note.isInTune -> {
            text = stringResource(R.string.tonic_status_in_tune)
            containerColor = palette.secondaryContainer
            contentColor = palette.onSecondaryContainer
            icon = Icons.Rounded.Check
        }
        note != null -> {
            text = stringResource(R.string.tonic_status_out_of_tune)
            containerColor = palette.tertiaryContainer
            contentColor = palette.onTertiaryContainer
            icon = Icons.Rounded.Tune
        }
        state.isListening -> {
            text = stringResource(R.string.tonic_status_waiting)
            containerColor = palette.primaryContainer
            contentColor = palette.onPrimaryContainer
            icon = Icons.Rounded.GraphicEq
        }
        else -> {
            text = stringResource(R.string.tonic_status_idle)
            containerColor = palette.surfaceVariant
            contentColor = palette.onSurfaceVariant
            icon = null
        }
    }
    TonicStatusChip(
        text = text,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
        icon = icon,
    )
}

@Composable
private fun NoteReadout(
    note: NoteUi,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = note.noteName,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.width(Spacing.xs))
            Text(
                text = note.octave.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        Spacer(Modifier.height(Spacing.sm))
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.tonic_frequency_format, note.frequencyText),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = CircleShape,
                color = if (note.isInTune) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                contentColor = if (note.isInTune) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            ) {
                Text(
                    text = stringResource(R.string.tonic_cents_format, note.centsText),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(
                        horizontal = Spacing.md,
                        vertical = Spacing.xs,
                    ),
                )
            }
        }
    }
}

@Composable
private fun NotePlaceholder(
    isListening: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.tonic_note_placeholder),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(
                if (isListening) R.string.tonic_waiting_hint else R.string.tonic_idle_hint,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
