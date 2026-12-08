package com.escaner3d.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Teal = Color(0xFF4FD1C5)
private val TealDark = Color(0xFF0B5650)

private val DarkColors = darkColorScheme(
    primary = Teal,
    onPrimary = Color(0xFF062925),
    primaryContainer = Color(0xFF1F3A38),
    onPrimaryContainer = Teal,
    background = Color(0xFF0F1216),
    onBackground = Color(0xFFE8ECF1),
    surface = Color(0xFF0F1216),
    onSurface = Color(0xFFE8ECF1),
    surfaceVariant = Color(0xFF1F242C),
    onSurfaceVariant = Color(0xFF9AA4B2),
    surfaceContainer = Color(0xFF171B21),
    surfaceContainerHigh = Color(0xFF1F242C),
    outline = Color(0xFF39414D),
    outlineVariant = Color(0xFF2C333D),
    error = Color(0xFFFF8A80),
)

private val LightColors = lightColorScheme(
    primary = TealDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDEFEB),
    onPrimaryContainer = TealDark,
    background = Color(0xFFF7F8FA),
    onBackground = Color(0xFF14181F),
    surface = Color(0xFFF7F8FA),
    onSurface = Color(0xFF14181F),
    surfaceVariant = Color(0xFFECEFF3),
    onSurfaceVariant = Color(0xFF5B6573),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFECEFF3),
    outline = Color(0xFFC9CFD8),
    outlineVariant = Color(0xFFE1E5EA),
)

/** Colores semánticos para el estado de una medida: validada, advertencia. */
@Immutable
data class StatusColors(val good: Color, val goodContainer: Color, val warn: Color, val warnContainer: Color)

private val DarkStatus = StatusColors(Color(0xFF6BD49A), Color(0xFF13291E), Color(0xFFF5B14C), Color(0xFF2E2414))
private val LightStatus = StatusColors(Color(0xFF17603A), Color(0xFFD7F2E1), Color(0xFF7A4A06), Color(0xFFFBE9CC))

val LocalStatusColors = staticCompositionLocalOf { DarkStatus }

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun Escaner3DTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalStatusColors provides if (dark) DarkStatus else LightStatus) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
