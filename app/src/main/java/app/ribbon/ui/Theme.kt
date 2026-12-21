package app.ribbon.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

@Immutable
class JournalTheme(
    val dark: Boolean,
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val moods: List<Color>
) {
    /** Calendar heat: mix(surface, accent, 12/30/50/75%) for 1, 2, 3, 4+ entries. */
    fun heat(n: Int): Color =
        if (n <= 0) surface else lerp(surface, accent, listOf(0.12f, 0.30f, if (dark) 0.40f else 0.50f, 0.75f)[min(n, 4) - 1])

    private fun contrast(a: Color, b: Color): Float {
        val l1 = a.luminance(); val l2 = b.luminance()
        return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
    }

    /** Whichever of ink and onAccent has higher contrast on the fill. */
    fun onFill(bg: Color): Color = if (contrast(ink, bg) >= contrast(onAccent, bg)) ink else onAccent
}

val Chalk = JournalTheme(
    dark = false,
    background = Color(0xFFF6F7F4), surface = Color(0xFFFFFFFF), ink = Color(0xFF1E2321),
    muted = Color(0xFF5B635F), line = Color(0xFFDDE1DC), accent = Color(0xFF1F6F6B),
    onAccent = Color(0xFFFFFFFF), danger = Color(0xFFB3261E),
    moods = listOf(0xFF4C5FD0, 0xFF93A2EA, 0xFFB8B8B8, 0xFFF2B84B, 0xFFE8871E).map { Color(it) }
)

val Ink = JournalTheme(
    dark = true,
    background = Color(0xFF11141C), surface = Color(0xFF1A1F2B), ink = Color(0xFFDDE2EE),
    muted = Color(0xFF9AA3B5), line = lerp(Color(0xFF11141C), Color(0xFFDDE2EE), 0.12f),
    accent = Color(0xFF9DB4FF), onAccent = Color(0xFF0E1630), danger = Color(0xFFF2B8B5),
    moods = listOf(0xFF6F82F0, 0xFF9AA9F2, 0xFF8A8A8A, 0xFFF0B650, 0xFFF29A3C).map { Color(it) }
)

val LocalTheme = staticCompositionLocalOf { Chalk }

val MoodLabels = listOf("Rough", "Low", "Okay", "Good", "Great")

/** Reading face (Literata when bundled; serif fallback keeps per-character Devanagari fallback). */
fun serif(size: Int, color: Color, weight: FontWeight = FontWeight.Normal, lh: Float = 0f) = TextStyle(
    fontFamily = Literata, fontSize = size.sp, fontWeight = weight, color = color,
    lineHeight = if (lh > 0f) (size * lh).sp else TextUnit.Unspecified,
    // Large numerals and titles sit tighter; body keeps default tracking.
    letterSpacing = when { size >= 60 -> (-2).sp; size >= 30 -> (-0.6).sp; size >= 18 && weight == FontWeight.SemiBold -> (-0.2).sp; else -> 0.sp },
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
)

/** App chrome. Plain zero and tabular figures so dates like 10, 20, 30 never read as struck through. */
fun chrome(size: Int, color: Color, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = Atkinson, fontSize = size.sp, fontWeight = weight, color = color,
    fontFeatureSettings = "zero 0, tnum", letterSpacing = if (size <= 13) 0.2.sp else 0.sp
)

@Composable
fun RibbonTheme(content: @Composable () -> Unit) {
    val t = if (isSystemInDarkTheme()) Ink else Chalk
    val scheme = if (t.dark) {
        darkColorScheme(
            primary = t.accent, onPrimary = t.onAccent, background = t.background, onBackground = t.ink,
            surface = t.surface, onSurface = t.ink, onSurfaceVariant = t.muted, outlineVariant = t.line,
            error = t.danger, surfaceContainerHigh = t.surface, surfaceContainerHighest = t.surface
        )
    } else {
        lightColorScheme(
            primary = t.accent, onPrimary = t.onAccent, background = t.background, onBackground = t.ink,
            surface = t.surface, onSurface = t.ink, onSurfaceVariant = t.muted, outlineVariant = t.line,
            error = t.danger, surfaceContainerHigh = t.surface, surfaceContainerHighest = t.surface
        )
    }
    CompositionLocalProvider(LocalTheme provides t) { MaterialTheme(colorScheme = scheme, content = content) }
}
