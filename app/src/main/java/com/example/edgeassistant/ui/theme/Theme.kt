package com.example.edgeassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun AssistaTheme(
    darkTheme: Boolean,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor.copy(alpha = 0.8f),
            background = Color(0xFF0F0F0F),
            surface = Color(0xFF161616),
            surfaceVariant = Color(0xFF222222),
            onBackground = Color(0xFFF0F0F0),
            onSurface = Color(0xFFF0F0F0),
            outline = accentColor.copy(alpha = 0.3f)
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor.copy(alpha = 0.8f),
            background = Color(0xFFFAFAFA),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF5F5F7),
            onBackground = Color(0xFF1C1C1E),
            onSurface = Color(0xFF1C1C1E),
            outline = accentColor.copy(alpha = 0.2f)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}