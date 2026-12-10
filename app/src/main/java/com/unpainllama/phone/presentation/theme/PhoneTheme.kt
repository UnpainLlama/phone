package com.unpainllama.phone.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val PhoneGreen = Color(0xFF2FAE60)

private val LightColors = lightColorScheme(
    primary = PhoneGreen,
    onPrimary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF151719),
    surface = Color(0xFFF8F8FA),
    onSurface = Color(0xFF151719),
    surfaceVariant = Color(0xFFF0F1F3),
    onSurfaceVariant = Color(0xFF5D6267)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4CD47C),
    onPrimary = Color(0xFF06210F),
    background = Color(0xFF101214),
    onBackground = Color(0xFFF4F5F6),
    surface = Color(0xFF181B1E),
    onSurface = Color(0xFFF4F5F6),
    surfaceVariant = Color(0xFF292D31),
    onSurfaceVariant = Color(0xFFB8BEC3)
)

@Composable
fun PhoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
