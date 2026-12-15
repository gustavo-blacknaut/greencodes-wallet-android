package labs.greencodes.wallet.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0A0A0A)
val SurfaceDark = Color(0xFF141414)
val SurfaceAlt = Color(0xFF1C1C1C)
val BorderDark = Color(0xFF262626)
val GreenAccent = Color(0xFF22C55E)
val GreenDim = Color(0xFF16A34A)
val TextPrimary = Color(0xFFF5F5F5)
val TextMuted = Color(0xFF9CA3AF)
val DangerRed = Color(0xFFEF4444)
val WarnAmber = Color(0xFFF59E0B)

private val DarkColors = darkColorScheme(
    primary = GreenAccent,
    onPrimary = Color(0xFF052E16),
    secondary = SurfaceAlt,
    onSecondary = TextPrimary,
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceAlt,
    onSurfaceVariant = TextMuted,
    outline = BorderDark,
    error = DangerRed,
    onError = Color.White
)

@Composable
fun GreenCodesTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
