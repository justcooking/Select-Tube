package com.selecttube.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class SelectTubeThemeMode {
    CINEMA_DARK,
    OLED_BLACK,
    LIGHT,
}

@Immutable
data class SelectTubeExtendedColors(
    val surface0: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassSpecularTop: Color,
    val glassSpecularBottom: Color,
    val glassInnerSheen: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val destructive: Color,
    val warning: Color,
    val success: Color,
    val isLight: Boolean,
)

private val CinemaDarkExtended = SelectTubeExtendedColors(
    surface0            = Surface0,
    surface1            = Surface1,
    surface2            = Surface2,
    surface3            = Surface3,
    hairline            = Hairline,
    hairlineStrong      = HairlineStrong,
    glassSurface        = GlassSurface,
    glassSurfaceStrong  = GlassSurfaceStrong,
    glassSpecularTop    = GlassSpecularTop,
    glassSpecularBottom = GlassSpecularBottom,
    glassInnerSheen     = GlassInnerSheen,
    textPrimary         = TextPrimary,
    textSecondary       = TextSecondary,
    textMuted           = TextMuted,
    accent              = Accent,
    onAccent            = OnAccent,
    destructive         = DestructiveRed,
    warning             = WarmAmber,
    success             = SuccessGreen,
    isLight             = false,
)

private val OledBlackExtended = CinemaDarkExtended.copy(
    surface0           = OledSurface0,
    surface1           = OledSurface1,
    surface2           = OledSurface2,
    surface3           = OledSurface3,
    glassSurface       = Color(0xCC0A0A0D),
    glassSurfaceStrong = Color(0xE00E0E12),
)

private val WarmLightExtended = SelectTubeExtendedColors(
    surface0            = LightSurface0,
    surface1            = LightSurface1,
    surface2            = LightSurface2,
    surface3            = LightSurface3,
    hairline            = LightHairline,
    hairlineStrong      = LightHairlineStrong,
    glassSurface        = LightGlassSurface,
    glassSurfaceStrong  = LightGlassSurfaceStrong,
    glassSpecularTop    = LightGlassSpecularTop,
    glassSpecularBottom = LightGlassSpecularBottom,
    glassInnerSheen     = LightGlassInnerSheen,
    textPrimary         = LightTextPrimary,
    textSecondary       = LightTextSecondary,
    textMuted           = LightTextMuted,
    accent              = LightAccent,
    onAccent            = LightOnAccent,
    destructive         = DestructiveRed,
    warning             = WarmAmber,
    success             = SuccessGreen,
    isLight             = true,
)

val LocalSelectTubeColors = staticCompositionLocalOf { CinemaDarkExtended }

private val CinemaDarkColorScheme = darkColorScheme(
    background              = Surface0,
    surface                 = Surface1,
    surfaceVariant          = Surface2,
    surfaceContainerLowest  = Surface0,
    surfaceContainerLow     = Surface1,
    surfaceContainer        = Surface1,
    surfaceContainerHigh    = Surface2,
    surfaceContainerHighest = Surface3,

    primary                 = Accent,
    onPrimary               = OnAccent,
    primaryContainer        = AccentMuted,
    onPrimaryContainer      = TextPrimary,

    secondary               = TextSecondary,
    onSecondary             = Surface0,
    secondaryContainer      = Surface2,
    onSecondaryContainer    = TextPrimary,

    tertiary                = WarmAmber,
    onTertiary              = Surface0,
    tertiaryContainer       = Color(0xFF2B2112),
    onTertiaryContainer     = WarmAmber,

    onBackground            = TextPrimary,
    onSurface               = TextPrimary,
    onSurfaceVariant        = TextSecondary,

    error                   = DestructiveRed,
    onError                 = Color.White,
    errorContainer          = Color(0xFF331414),
    onErrorContainer        = Color(0xFFFFB4AB),

    outline                 = Hairline,
    outlineVariant          = HairlineStrong,
)

private val OledBlackColorScheme = CinemaDarkColorScheme.copy(
    background              = OledSurface0,
    surface                 = OledSurface1,
    surfaceVariant          = OledSurface2,
    surfaceContainerLowest  = OledSurface0,
    surfaceContainerLow     = OledSurface1,
    surfaceContainer        = OledSurface1,
    surfaceContainerHigh    = OledSurface2,
    surfaceContainerHighest = OledSurface3,
    onPrimary               = OledSurface0,
    onSecondary             = OledSurface0,
)

private val WarmLightColorScheme = lightColorScheme(
    background              = LightSurface0,
    surface                 = LightSurface1,
    surfaceVariant          = LightSurface2,
    surfaceContainerLowest  = LightSurface0,
    surfaceContainerLow     = LightSurface1,
    surfaceContainer        = LightSurface1,
    surfaceContainerHigh    = LightSurface2,
    surfaceContainerHighest = LightSurface3,

    primary                 = LightAccent,
    onPrimary               = LightOnAccent,
    primaryContainer        = LightAccentMuted,
    onPrimaryContainer      = LightTextPrimary,

    secondary               = LightTextSecondary,
    onSecondary             = LightSurface0,
    secondaryContainer      = LightSurface2,
    onSecondaryContainer    = LightTextPrimary,

    tertiary                = WarmAmber,
    onTertiary              = LightSurface0,
    tertiaryContainer       = Color(0xFFF5E6CC),
    onTertiaryContainer     = Color(0xFF5C3A06),

    onBackground            = LightTextPrimary,
    onSurface               = LightTextPrimary,
    onSurfaceVariant        = LightTextSecondary,

    error                   = DestructiveRed,
    onError                 = Color.White,
    errorContainer          = Color(0xFFFADAD8),
    onErrorContainer        = Color(0xFF5F1412),

    outline                 = LightHairline,
    outlineVariant          = LightHairlineStrong,
)

object SelectTubeTheme {
    val colors: SelectTubeExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSelectTubeColors.current
}

@Composable
fun SelectTubeTheme(
    themeMode: SelectTubeThemeMode = SelectTubeThemeMode.CINEMA_DARK,
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val resolvedMode = if (!darkTheme && themeMode == SelectTubeThemeMode.CINEMA_DARK) {
        SelectTubeThemeMode.LIGHT
    } else {
        themeMode
    }

    val (colorScheme, extendedColors) = when (resolvedMode) {
        SelectTubeThemeMode.CINEMA_DARK -> CinemaDarkColorScheme to CinemaDarkExtended
        SelectTubeThemeMode.OLED_BLACK  -> OledBlackColorScheme to OledBlackExtended
        SelectTubeThemeMode.LIGHT       -> WarmLightColorScheme to WarmLightExtended
    }

    CompositionLocalProvider(LocalSelectTubeColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography  = Typography,
            shapes      = SelectTubeShapes,
            content     = content,
        )
    }
}
