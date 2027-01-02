package com.tonic.app.feature.tonic.presentation.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tonic.app.R
import com.tonic.app.core.ui.theme.Spacing
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val MIN_CENTS = -50
private const val MAX_CENTS = 50
private const val TICK_COUNT = 20
private const val MAJOR_TICK_EVERY = 5
private const val IN_TUNE_HALF_RANGE = 5f

/**
 * Semicircular tuning gauge covering -50..+50 cents with a needle.
 *
 * The needle snaps to the centre whenever [isInTune] is true (|cents| <= 5), so a well-tuned
 * note reads as centred. The Canvas exposes a localized content description for accessibility.
 */
@Composable
fun TuningGauge(
    cents: Int,
    centsText: String,
    isInTune: Boolean,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val description = if (active) {
        val tuneLabel = stringResource(
            if (isInTune) R.string.tonic_status_in_tune else R.string.tonic_status_out_of_tune,
        )
        stringResource(R.string.tonic_gauge_description, centsText, tuneLabel)
    } else {
        stringResource(R.string.tonic_gauge_description_empty)
    }

    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val zoneColor = MaterialTheme.colorScheme.secondary
    val needleColor = if (isInTune) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val effectiveCents = when {
        !active || isInTune -> 0f
        else -> cents.coerceIn(MIN_CENTS, MAX_CENTS).toFloat()
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .semantics { contentDescription = description },
        ) {
            val strokeWidth = 10.dp.toPx()
            val tickPadding = 16.dp.toPx()
            val bottomPadding = 10.dp.toPx()
            val majorTickLength = 8.dp.toPx()
            val minorTickLength = 4.dp.toPx()
            val tickGap = 3.dp.toPx()
            val majorTickStrokeHalf = 1.dp.toPx()
            val topTickOverhang = tickGap + majorTickStrokeHalf
            val radius = min(
                size.width / 2f - tickPadding,
                size.height - bottomPadding - strokeWidth / 2f - topTickOverhang,
            )
            if (radius <= 0f) return@Canvas
            val center = Offset(size.width / 2f, size.height - bottomPadding)
            val arcTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)

            drawArc(
                color = trackColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            val zoneStartFraction = 0.5f - (IN_TUNE_HALF_RANGE / (MAX_CENTS - MIN_CENTS))
            val zoneSweepFraction = (IN_TUNE_HALF_RANGE * 2f) / (MAX_CENTS - MIN_CENTS)
            drawArc(
                color = if (active) zoneColor else trackColor,
                startAngle = 180f + zoneStartFraction * 180f,
                sweepAngle = zoneSweepFraction * 180f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
            )

            val tickOuterRadius = radius + strokeWidth / 2f + tickGap
            for (index in 0..TICK_COUNT) {
                val fraction = index.toFloat() / TICK_COUNT
                val angleDeg = 180f + fraction * 180f
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val dirX = cos(angleRad).toFloat()
                val dirY = sin(angleRad).toFloat()
                val isMajor = index % MAJOR_TICK_EVERY == 0
                val tickLength = if (isMajor) majorTickLength else minorTickLength
                val outer = Offset(
                    center.x + dirX * tickOuterRadius,
                    center.y + dirY * tickOuterRadius,
                )
                val inner = Offset(
                    center.x + dirX * (tickOuterRadius - tickLength),
                    center.y + dirY * (tickOuterRadius - tickLength),
                )
                drawLine(
                    color = tickColor.copy(alpha = if (isMajor) 0.8f else 0.45f),
                    start = inner,
                    end = outer,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            val needleFraction = (effectiveCents - MIN_CENTS) / (MAX_CENTS - MIN_CENTS)
            val needleRad = Math.toRadians((180f + needleFraction * 180f).toDouble())
            val needleDir = Offset(cos(needleRad).toFloat(), sin(needleRad).toFloat())
            val needleLength = radius * 0.8f
            val needleTip = Offset(
                center.x + needleDir.x * needleLength,
                center.y + needleDir.y * needleLength,
            )
            val needleAlpha = if (active) 1f else 0.35f
            drawLine(
                color = if (active) needleColor else inactiveColor.copy(alpha = needleAlpha),
                start = center,
                end = needleTip,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = if (active) needleColor else inactiveColor.copy(alpha = needleAlpha),
                radius = 7.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = trackColor,
                radius = 3.dp.toPx(),
                center = center,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            GaugeLabel(stringResource(R.string.tonic_gauge_label_minus_50))
            GaugeLabel(stringResource(R.string.tonic_gauge_label_minus_25))
            GaugeLabel(stringResource(R.string.tonic_gauge_label_zero))
            GaugeLabel(stringResource(R.string.tonic_gauge_label_plus_25))
            GaugeLabel(stringResource(R.string.tonic_gauge_label_plus_50))
        }
    }
}

@Composable
private fun GaugeLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
