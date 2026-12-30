package com.tonic.app.feature.tonic.presentation.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tonic.app.R
import com.tonic.app.core.ui.theme.Spacing
import kotlin.math.max

/** Horizontal input-level indicator with a percentage label and accessible description. */
@Composable
fun InputLevelMeter(
    level: Float,
    levelPercent: Int,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.tonic_input_level_description, levelPercent)
    val safeLevel = level.coerceIn(0f, 1f)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val barColor = MaterialTheme.colorScheme.secondary

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.tonic_input_level_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.tonic_percent_format, levelPercent),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(Spacing.xs))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .semantics { contentDescription = description },
        ) {
            val corner = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(color = trackColor, cornerRadius = corner)
            val filledWidth = size.width * safeLevel
            if (filledWidth > 0f) {
                drawRoundRect(
                    color = barColor,
                    size = Size(max(filledWidth, size.height), size.height),
                    cornerRadius = corner,
                )
            }
        }
    }
}
