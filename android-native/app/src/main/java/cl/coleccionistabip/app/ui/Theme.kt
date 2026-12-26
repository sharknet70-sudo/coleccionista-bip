package cl.coleccionistabip.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import cl.coleccionistabip.app.data.FontPreset

data class BipPalette(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val headerBg: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val primary: Color,
    val primarySoft: Color,
    val success: Color,
    val successSoft: Color,
    val amber: Color,
    val amberText: Color,
    val danger: Color
)

val LightPalette = BipPalette(
    isDark = false,
    bg = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF1F5F9),
    headerBg = Color(0xFF0052CC),
    border = Color(0xFFE2E8F0),
    textPrimary = Color(0xFF1E293B),
    textSecondary = Color(0xFF64748B),
    textMuted = Color(0xFF94A3B8),
    primary = Color(0xFF0052CC),
    primarySoft = Color(0x59DBEAFE),
    success = Color(0xFF22C55E),
    successSoft = Color(0x0D22C55E),
    amber = Color(0xFFB45309),
    amberText = Color(0xFF92400E),
    danger = Color(0xFFEF4444)
)

val DarkPalette = BipPalette(
    isDark = true,
    bg = Color(0xFF0A0A0A),
    surface = Color(0xFF141414),
    surfaceAlt = Color(0xFF1A1A1A),
    headerBg = Color(0xFF0A1628),
    border = Color(0xFF2A2A2A),
    textPrimary = Color(0xFFF0F0F0),
    textSecondary = Color(0xFFA0A0A0),
    textMuted = Color(0xFF666666),
    primary = Color(0xFF3B82F6),
    primarySoft = Color(0x801A2A4A),
    success = Color(0xFF22C55E),
    successSoft = Color(0x1422C55E),
    amber = Color(0xFFFBBF24),
    amberText = Color(0xFFFBBF24),
    danger = Color(0xFFEF4444)
)

val LocalBipPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun BipTheme(
    darkMode: Boolean,
    fontPreset: FontPreset,
    content: @Composable () -> Unit
) {
    val palette = if (darkMode) DarkPalette else LightPalette
    val density = LocalDensity.current
    val scaledDensity = Density(
        density = density.density,
        fontScale = density.fontScale * fontPreset.scale
    )
    CompositionLocalProvider(
        LocalBipPalette provides palette,
        LocalDensity provides scaledDensity
    ) {
        androidx.compose.material3.MaterialTheme(
            content = content
        )
    }
}
