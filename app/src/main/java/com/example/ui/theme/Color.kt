package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// --- Spider AI v2.9.3 Canonical Color Tokens ---
val SpiderStageDark = Color(0xFF010407)
val SpiderSplashDark = Color(0xFF02080B)
val SpiderPanelDark = Color(0xFF05090C)
val SpiderModalDark = Color(0xFF07100C)
val SpiderPopupDark = Color(0xFF0C110D)
val SpiderHudStudioBg = Color(0xFF060E0C)
val SpiderCodeBlockBg = Color(0xFF04080A)
val SpiderToastTealBg = Color(0xFF06121A)
val SpiderErrorSurfaceDark = Color(0xFF160A10)
val SpiderAmberNoticeBg = Color(0xFF0A140F)
val SpiderDarkInk = Color(0xFF02080B)

// Porcelain Liquid-Glass light surfaces
val SpiderStageLight = Color(0xFFEEF1EF)
val SpiderPanelLight = Color(0xFFE8ECE9)
val SpiderPopupLight = Color(0xFFF0F3F1)
val SpiderLightInk = Color(0xFF0B1713)

// Semantic state colors
val SpiderEmerald300 = Color(0xFF6EE7B7)
val SpiderEmerald400 = Color(0xFF34D399)
val SpiderEmerald500 = Color(0xFF10B981)
val SpiderEmerald600 = Color(0xFF059669)
val SpiderEmerald700 = Color(0xFF047857)
val SpiderEmeraldLightText = Color(0xFF047857)

val SpiderTeal200 = Color(0xFF99F6E4)
val SpiderTeal300 = Color(0xFF5EEAD4)
val SpiderTeal400 = Color(0xFF2DD4BF)
val SpiderTeal500 = Color(0xFF14B8A6)
val SpiderTeal700 = Color(0xFF0F766E)
val SpiderTeal800 = Color(0xFF115E59)

val SpiderCyan200 = Color(0xFFA5F3FC)
val SpiderCyan300 = Color(0xFF67E8F9)
val SpiderCyan400 = Color(0xFF22D3EE)
val SpiderCyan500 = Color(0xFF06B6D4)
val SpiderCyan600 = Color(0xFF0891B2)
val SpiderCyan700 = Color(0xFF0E7490)

val SpiderLime400 = Color(0xFFA3E635)
val SpiderGold = Color(0xFFFACC14)

val SpiderViolet300 = Color(0xFFC4B5FD)
val SpiderViolet400 = Color(0xFFA78BFA)
val SpiderViolet500 = Color(0xFF8B5CF6)
val SpiderVioletLightText = Color(0xFF6D28D9)

val SpiderAmber100 = Color(0xFFFEF3C7)
val SpiderAmber300 = Color(0xFFFCD34D)
val SpiderAmber400 = Color(0xFFFBBF24)
val SpiderAmber500 = Color(0xFFF59E0B)
val SpiderAmberLightText = Color(0xFFB45309)

val SpiderOrange400 = Color(0xFFFB923C)
val SpiderPink400 = Color(0xFFF472B6)
val SpiderPink500 = Color(0xFFEC4899)
val SpiderIndigo600 = Color(0xFF4F46E5)

val SpiderRose100 = Color(0xFFFFE4E6)
val SpiderRose300 = Color(0xFFFDA4AF)
val SpiderRose400 = Color(0xFFFB7185)
val SpiderRose500 = Color(0xFFF43F5E)
val SpiderRose950 = Color(0xFF4C0519)
val SpiderRoseLightText = Color(0xFFBE123C)

val SpiderOrbGreen = Color(0xFF4ADE80)
val SpiderGreenSplashStart = Color(0xFFBBF7D0)

data class SpiderAccent(
    val id: String,
    val label: String,
    val primary: Color,
    val partner: Color,
    val primaryHex: String,
    val partnerHex: String
)

val SpiderAccents: List<SpiderAccent> = listOf(
    SpiderAccent("emerald", "Emerald", Color(0xFF10B981), Color(0xFF14B8A6), "#10b981", "#14b8a6"),
    SpiderAccent("teal", "Teal", Color(0xFF14B8A6), Color(0xFF22D3EE), "#14b8a6", "#22d3ee"),
    SpiderAccent("cyan", "Cyan", Color(0xFF06B6D4), Color(0xFF38BDF8), "#06b6d4", "#38bdf8"),
    SpiderAccent("violet", "Violet", Color(0xFF8B5CF6), Color(0xFFD946EF), "#8b5cf6", "#d946ef"),
    SpiderAccent("amber", "Amber", Color(0xFFF59E0B), Color(0xFFFB923C), "#f59e0b", "#fb923c"),
    SpiderAccent("rose", "Rose", Color(0xFFF43F5E), Color(0xFFEC4899), "#f43f5e", "#ec4899")
)

fun findSpiderAccent(id: String): SpiderAccent =
    SpiderAccents.firstOrNull { it.id == id } ?: SpiderAccents.first()

fun parseHexColor(hex: String, fallback: Color): Color = runCatching {
    val cleaned = hex.trim().removePrefix("#")
    val longValue = when (cleaned.length) {
        3 -> {
            val r = cleaned[0].toString().repeat(2)
            val g = cleaned[1].toString().repeat(2)
            val b = cleaned[2].toString().repeat(2)
            "FF$r$g$b".toLong(16)
        }
        6 -> "FF$cleaned".toLong(16)
        8 -> cleaned.toLong(16)
        else -> return fallback
    }
    Color(longValue)
}.getOrDefault(fallback)

fun colorToHex(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format("#%02x%02x%02x", r, g, b)
}
