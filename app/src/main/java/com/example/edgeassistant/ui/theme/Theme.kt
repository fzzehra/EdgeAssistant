package com.example.edgeassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun EdgeAssistantTheme(
    darkTheme: Boolean,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor,
            background = Color(0xFF121212),
            surface = Color(0xFF1C1C1C),
            surfaceVariant = Color(0xFF2A2A2A),
            onBackground = Color(0xFFEDEDED),
            onSurface = Color(0xFFEDEDED)
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = accentColor,
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF1F1F1),
            onBackground = Color(0xFF1C1C1C),
            onSurface = Color(0xFF1C1C1C)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}