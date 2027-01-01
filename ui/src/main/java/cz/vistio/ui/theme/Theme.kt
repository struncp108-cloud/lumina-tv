package cz.vistio.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import cz.vistio.ui.LocalTouchUi

object VistioColors {
    val Background = Color(0xFF06080F)
    val BackgroundElevated = Color(0xFF0B101D)
    val Surface = Color(0xFF101626)
    val Card = Color(0xFF141C2F)
    val CardFocused = Color(0xFF1E2942)
    val BorderSubtle = Color(0x1FFFFFFF)
    val Accent = Color(0xFF00E5C3)
    val AccentMuted = Color(0x2600E5C3)
    val Blue = Color(0xFF4F7DF3)
    val Live = Color(0xFFFF3B5C)
    val Gold = Color(0xFFFFC857)
    val Text = Color(0xFFF5F7FB)
    val TextSecondary = Color(0xFFC2CCE0)
    val TextMuted = Color(0xFF8896AE)
}

object VistioDimens {
    val ScreenHorizontal: Dp
        @Composable @ReadOnlyComposable get() = if (LocalTouchUi.current) 16.dp else 48.dp
    val ScreenVertical: Dp
        @Composable @ReadOnlyComposable get() = if (LocalTouchUi.current) 16.dp else 28.dp
    val CardCorner = 14.dp
    val Gap = 16.dp
}

@Composable
fun VistioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = VistioColors.Accent,
            secondary = VistioColors.Blue,
            background = VistioColors.Background,
            surface = VistioColors.Surface,
            onBackground = VistioColors.Text,
            onSurface = VistioColors.Text,
        ),
    ) {
        // Výchozí barva textu i mimo ovládací prvky (jinak by byla černá).
        CompositionLocalProvider(LocalContentColor provides VistioColors.Text, content = content)
    }
}
