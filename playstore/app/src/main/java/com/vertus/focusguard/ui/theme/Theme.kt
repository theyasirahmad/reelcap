package com.vertus.focusguard.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary         = Color(0xFF7C3AED),
    onPrimary       = Color.White,
    secondary       = Color(0xFF059669),
    surface         = Color(0xFF0F0F0F),
    surfaceVariant  = Color(0xFF1A1A2E),
    background      = Color(0xFF0D0D0D),
    onBackground    = Color(0xFFE5E5E5),
    onSurface       = Color(0xFFE5E5E5),
    error           = Color(0xFFEF4444)
)

@Composable
fun FocusGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = Typography(),
        content     = content
    )
}
