package br.com.leobasilio.ptzapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AppColorScheme = darkColorScheme(
    primary = AccentColor,
    background = ContentBg,
    surface = SidebarBg,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    outline = DividerColor,
)

@Composable
fun PTZAPPTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = Typography,
        content = content,
    )
}
