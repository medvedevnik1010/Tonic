package com.tonic.app.feature.tonic.presentation.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Decorative brand mark for the Tonic header: a tuning fork inside a warm circular badge.
 *
 * The mark is intentionally silent for accessibility because the adjacent lowercase wordmark
 * already announces the app name.
 */
@Composable
fun TonicLogo(modifier: Modifier = Modifier) {
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val forkColor = MaterialTheme.colorScheme.onPrimaryContainer
    val accentColor = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val strokeWidth = size.minDimension * 0.085f

        drawCircle(color = containerColor)

        val fork = Path().apply {
            moveTo(width * 0.36f, height * 0.25f)
            lineTo(width * 0.36f, height * 0.49f)
            cubicTo(
                width * 0.36f,
                height * 0.63f,
                width * 0.42f,
                height * 0.68f,
                width * 0.50f,
                height * 0.68f,
            )
            cubicTo(
                width * 0.58f,
                height * 0.68f,
                width * 0.64f,
                height * 0.63f,
                width * 0.64f,
                height * 0.49f,
            )
            lineTo(width * 0.64f, height * 0.25f)
        }
        drawPath(
            path = fork,
            color = forkColor,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
        drawLine(
            color = forkColor,
            start = Offset(width * 0.50f, height * 0.68f),
            end = Offset(width * 0.50f, height * 0.81f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = accentColor,
            radius = width * 0.055f,
            center = Offset(width * 0.50f, height * 0.86f),
        )
    }
}
