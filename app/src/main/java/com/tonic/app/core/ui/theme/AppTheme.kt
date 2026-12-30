package com.tonic.app.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Root theme of the Tonic app.
 *
 * Provides the custom light/dark Material 3 color scheme, the Tonic type scale and an opaque
 * background surface so screens inherit the app canvas without extra wrappers.
 */
@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) TonicDarkColorScheme else TonicLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TonicTypography,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}
