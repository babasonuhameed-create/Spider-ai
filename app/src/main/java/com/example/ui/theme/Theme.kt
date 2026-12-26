package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SpiderGlassTokens(
    val isDark: Boolean,
    val stageBg: Color,
    val panelBg: Color,
    val modalBg: Color,
    val popupBg: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkTertiary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassCardTop: Color,
    val glassCardBottom: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val accent: Color,
    val accentPartner: Color,
    val accentSoft: Color,
    val accentSofter: Color,
    val accentBorder: Color,
    val accentGlow: Color,
    val tealText: Color,
    val emeraldText: Color,
    val roseText: Color,
    val amberText: Color,
    val violetText: Color,
    val cyanText: Color,
    val errorSurface: Color,
    val hairline: Color
)

val LocalSpiderTokens = staticCompositionLocalOf {
    buildSpiderGlassTokens(isDark = true, accent = SpiderAccents.first())
}

fun buildSpiderGlassTokens(isDark: Boolean, accent: SpiderAccent): SpiderGlassTokens {
    return if (isDark) {
        SpiderGlassTokens(
            isDark = true,
            stageBg = SpiderStageDark,
            panelBg = SpiderPanelDark.copy(alpha = 0.96f),
            modalBg = SpiderModalDark,
            popupBg = SpiderPopupDark,
            inkPrimary = Color.White.copy(alpha = 0.94f),
            inkSecondary = Color.White.copy(alpha = 0.68f),
            inkTertiary = Color.White.copy(alpha = 0.40f),
            glassFillTop = Color.White.copy(alpha = 0.065f),
            glassFillBottom = Color.White.copy(alpha = 0.022f),
            glassCardTop = Color.White.copy(alpha = 0.055f),
            glassCardBottom = Color.White.copy(alpha = 0.016f),
            glassBorder = Color.White.copy(alpha = 0.10f),
            glassHighlight = Color.White.copy(alpha = 0.18f),
            accent = accent.primary,
            accentPartner = accent.partner,
            accentSoft = accent.primary.copy(alpha = 0.14f),
            accentSofter = accent.primary.copy(alpha = 0.08f),
            accentBorder = accent.primary.copy(alpha = 0.34f),
            accentGlow = accent.primary.copy(alpha = 0.30f),
            tealText = SpiderTeal300,
            emeraldText = SpiderEmerald300,
            roseText = SpiderRose300,
            amberText = SpiderAmber300,
            violetText = SpiderViolet300,
            cyanText = SpiderCyan300,
            errorSurface = SpiderErrorSurfaceDark.copy(alpha = 0.95f),
            hairline = Color.White.copy(alpha = 0.08f)
        )
    } else {
        SpiderGlassTokens(
            isDark = false,
            stageBg = SpiderStageLight,
            panelBg = SpiderPanelLight.copy(alpha = 0.94f),
            modalBg = SpiderPopupLight,
            popupBg = Color.White.copy(alpha = 0.92f),
            inkPrimary = SpiderLightInk,
            inkSecondary = SpiderLightInk.copy(alpha = 0.72f),
            inkTertiary = SpiderLightInk.copy(alpha = 0.46f),
            glassFillTop = Color.White.copy(alpha = 0.80f),
            glassFillBottom = Color.White.copy(alpha = 0.50f),
            glassCardTop = Color.White.copy(alpha = 0.76f),
            glassCardBottom = Color.White.copy(alpha = 0.44f),
            glassBorder = Color(0xFF0A1914).copy(alpha = 0.12f),
            glassHighlight = Color.White.copy(alpha = 0.90f),
            accent = accent.primary,
            accentPartner = accent.partner,
            accentSoft = accent.primary.copy(alpha = 0.14f),
            accentSofter = accent.primary.copy(alpha = 0.08f),
            accentBorder = accent.primary.copy(alpha = 0.40f),
            accentGlow = accent.primary.copy(alpha = 0.22f),
            tealText = SpiderTeal700,
            emeraldText = SpiderEmeraldLightText,
            roseText = SpiderRoseLightText,
            amberText = SpiderAmberLightText,
            violetText = SpiderVioletLightText,
            cyanText = SpiderCyan700,
            errorSurface = Color(0xFFFFF1F2),
            hairline = Color(0xFF0A1914).copy(alpha = 0.10f)
        )
    }
}

private val SpiderShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun SpiderAiTheme(
    themeMode: String = "DARK",
    accentId: String = "emerald",
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "SYSTEM" -> systemDark
        else -> true
    }
    val accent = findSpiderAccent(accentId)
    val tokens = buildSpiderGlassTokens(isDark = useDark, accent = accent)

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accent.primary,
            onPrimary = SpiderDarkInk,
            primaryContainer = accent.primary.copy(alpha = 0.16f),
            onPrimaryContainer = tokens.inkPrimary,
            secondary = accent.partner,
            onSecondary = SpiderDarkInk,
            tertiary = SpiderViolet400,
            background = SpiderStageDark,
            onBackground = tokens.inkPrimary,
            surface = SpiderPanelDark,
            onSurface = tokens.inkPrimary,
            surfaceVariant = Color.White.copy(alpha = 0.06f),
            onSurfaceVariant = tokens.inkSecondary,
            outline = tokens.glassBorder,
            error = SpiderRose400,
            onError = SpiderDarkInk,
            errorContainer = SpiderErrorSurfaceDark,
            onErrorContainer = SpiderRose100
        )
    } else {
        lightColorScheme(
            primary = accent.primary,
            onPrimary = Color.White,
            primaryContainer = accent.primary.copy(alpha = 0.16f),
            onPrimaryContainer = SpiderLightInk,
            secondary = accent.partner,
            onSecondary = SpiderLightInk,
            tertiary = SpiderVioletLightText,
            background = SpiderStageLight,
            onBackground = SpiderLightInk,
            surface = SpiderPanelLight,
            onSurface = SpiderLightInk,
            surfaceVariant = Color.White.copy(alpha = 0.68f),
            onSurfaceVariant = tokens.inkSecondary,
            outline = tokens.glassBorder,
            error = SpiderRoseLightText,
            onError = Color.White,
            errorContainer = Color(0xFFFFE4E6),
            onErrorContainer = SpiderRose950
        )
    }

    CompositionLocalProvider(LocalSpiderTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildSpiderTypography(fontScale),
            shapes = SpiderShapes,
            content = content
        )
    }
}
