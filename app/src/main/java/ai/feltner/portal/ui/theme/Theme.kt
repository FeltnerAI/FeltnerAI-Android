package ai.feltner.portal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Resolved appearance mode for the app, derived from the user's saved preference. */
enum class AppTheme { LIGHT, DARK, SYSTEM }

private fun parseAccent(hex: String?): Color {
    val fallback = Color(0xFF6D5DFC)
    if (hex.isNullOrBlank()) return fallback
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        // Build a 0xAARRGGBB long. 3- and 6-digit forms are opaque; 8-digit is #RRGGBBAA.
        val argb: Long = when (cleaned.length) {
            3 -> {
                val r = cleaned[0].digitToInt(16) * 0x11
                val g = cleaned[1].digitToInt(16) * 0x11
                val b = cleaned[2].digitToInt(16) * 0x11
                0xFF000000L or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
            }
            6 -> 0xFF000000L or cleaned.toLong(16)
            8 -> {
                val rgb = cleaned.substring(0, 6).toLong(16)
                val alpha = cleaned.substring(6, 8).toLong(16)
                (alpha shl 24) or rgb
            }
            else -> return fallback
        }
        Color(argb)
    }.getOrDefault(fallback)
}

/** A readable on-color (black or white) for content placed over [background]. */
private fun onColor(background: Color): Color =
    if (background.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White

private fun lightScheme(accent: Color) = lightColorScheme(
    primary = accent,
    onPrimary = onColor(accent),
    primaryContainer = accent.copy(alpha = 0.16f),
    onPrimaryContainer = Color(0xFF1A1330),
    secondary = accent,
    onSecondary = onColor(accent),
    background = Color(0xFFF7F7FB),
    onBackground = Color(0xFF1A1A1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1F),
    surfaceVariant = Color(0xFFECECF2),
    onSurfaceVariant = Color(0xFF44454F),
    outline = Color(0xFFBFBFC9),
)

private fun darkScheme(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = onColor(accent),
    primaryContainer = accent.copy(alpha = 0.24f),
    onPrimaryContainer = Color(0xFFE7E0FF),
    secondary = accent,
    onSecondary = onColor(accent),
    background = Color(0xFF111114),
    onBackground = Color(0xFFE6E6EB),
    surface = Color(0xFF1A1A1F),
    onSurface = Color(0xFFE6E6EB),
    surfaceVariant = Color(0xFF2A2A31),
    onSurfaceVariant = Color(0xFFC4C4CE),
    outline = Color(0xFF55555F),
)

@Composable
fun FeltnerPortalTheme(
    appTheme: AppTheme,
    accentHex: String?,
    content: @Composable () -> Unit,
) {
    val dark = when (appTheme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }
    val accent = parseAccent(accentHex)
    val colors = if (dark) darkScheme(accent) else lightScheme(accent)
    MaterialTheme(
        colorScheme = colors,
        typography = Typography(),
        content = content,
    )
}
