package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class PlazaThemeOption(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean
) {
    CLASSIC_CLEAN("classic_clean", "Classic Navy", "Pure White & Crisp Navy Ink", false),
    MIDNIGHT_NEON("midnight_neon", "Midnight Neon", "Deep Slate & Electric Cyan", true),
    EMERALD_INK("emerald_ink", "Emerald Ink", "Mint Paper & Deep Forest", false),
    SOLAR_PAPER("solar_paper", "Solar Paper", "Warm Cream & Tangerine Ink", false),
    SAKURA_PLUM("sakura_plum", "Sakura Dusk", "Velvet Plum & Rose Glow", true);

    companion object {
        fun fromId(id: String?): PlazaThemeOption =
            entries.firstOrNull { it.id == id } ?: CLASSIC_CLEAN
    }
}

@Immutable
data class PlazaColorPalette(
    val option: PlazaThemeOption,
    val bgColor: Color,
    val bgSubtle: Color,
    val surfaceCard: Color,
    val pillSurface: Color,
    val pillBorder: Color,
    val primaryBlue: Color,
    val onPrimary: Color,
    val arrowStroke: Color,
    val arrowActive: Color,
    val arrowActiveGlow: Color,
    val arrowError: Color,
    val dotColor: Color,
    val guideLineColor: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color,
    val heartRed: Color,
    val heartEmpty: Color,
    val coinGold: Color,
    val sunburstLight: Color,
    val sunburstDark: Color
)

fun paletteFor(option: PlazaThemeOption): PlazaColorPalette = when (option) {
    PlazaThemeOption.CLASSIC_CLEAN -> PlazaColorPalette(
        option = option,
        bgColor = Color(0xFFFFFFFF),
        bgSubtle = Color(0xFFF8FAFC),
        surfaceCard = Color(0xFFFFFFFF),
        pillSurface = Color(0xFFF1F5F9),
        pillBorder = Color(0xFFE2E8F0),
        primaryBlue = Color(0xFF0D99FF),
        onPrimary = Color(0xFFFFFFFF),
        arrowStroke = Color(0xFF0B1636),
        arrowActive = Color(0xFF0D99FF),
        arrowActiveGlow = Color(0x590D99FF),
        arrowError = Color(0xFFFF2442),
        dotColor = Color(0xFFCFD6E1),
        guideLineColor = Color(0x2E0D99FF),
        onBackground = Color(0xFF0F172A),
        onSurfaceMuted = Color(0xFF64748B),
        heartRed = Color(0xFFFF2442),
        heartEmpty = Color(0xFFE2E8F0),
        coinGold = Color(0xFFF59E0B),
        sunburstLight = Color(0xFF28A9FF),
        sunburstDark = Color(0xFF0B8AE8)
    )

    PlazaThemeOption.MIDNIGHT_NEON -> PlazaColorPalette(
        option = option,
        bgColor = Color(0xFF0B1120),
        bgSubtle = Color(0xFF111A2E),
        surfaceCard = Color(0xFF17223B),
        pillSurface = Color(0xFF1E293B),
        pillBorder = Color(0xFF334155),
        primaryBlue = Color(0xFF22D3EE),
        onPrimary = Color(0xFF06202B),
        arrowStroke = Color(0xFFE2E8F0),
        arrowActive = Color(0xFF22D3EE),
        arrowActiveGlow = Color(0x6622D3EE),
        arrowError = Color(0xFFFF4D6D),
        dotColor = Color(0xFF334155),
        guideLineColor = Color(0x3822D3EE),
        onBackground = Color(0xFFF8FAFC),
        onSurfaceMuted = Color(0xFF94A3B8),
        heartRed = Color(0xFFFF4D6D),
        heartEmpty = Color(0xFF334155),
        coinGold = Color(0xFFFFD54F),
        sunburstLight = Color(0xFF0EA5E9),
        sunburstDark = Color(0xFF0369A1)
    )

    PlazaThemeOption.EMERALD_INK -> PlazaColorPalette(
        option = option,
        bgColor = Color(0xFFF5FBF7),
        bgSubtle = Color(0xFFEAF7EF),
        surfaceCard = Color(0xFFFFFFFF),
        pillSurface = Color(0xFFE2F3E9),
        pillBorder = Color(0xFFC4E6D3),
        primaryBlue = Color(0xFF059669),
        onPrimary = Color(0xFFFFFFFF),
        arrowStroke = Color(0xFF082E22),
        arrowActive = Color(0xFF10B981),
        arrowActiveGlow = Color(0x5510B981),
        arrowError = Color(0xFFE11D48),
        dotColor = Color(0xFFBDD8C9),
        guideLineColor = Color(0x3310B981),
        onBackground = Color(0xFF062C20),
        onSurfaceMuted = Color(0xFF4D7265),
        heartRed = Color(0xFFE11D48),
        heartEmpty = Color(0xFFCDE2D6),
        coinGold = Color(0xFFD97706),
        sunburstLight = Color(0xFF10B981),
        sunburstDark = Color(0xFF059669)
    )

    PlazaThemeOption.SOLAR_PAPER -> PlazaColorPalette(
        option = option,
        bgColor = Color(0xFFFFFCF5),
        bgSubtle = Color(0xFFFFF5E2),
        surfaceCard = Color(0xFFFFFFFF),
        pillSurface = Color(0xFFF7EBD5),
        pillBorder = Color(0xFFE8D5B5),
        primaryBlue = Color(0xFFFF6B35),
        onPrimary = Color(0xFFFFFFFF),
        arrowStroke = Color(0xFF2B190E),
        arrowActive = Color(0xFFFF6B35),
        arrowActiveGlow = Color(0x59FF6B35),
        arrowError = Color(0xFFDC2626),
        dotColor = Color(0xFFD9C5A8),
        guideLineColor = Color(0x33FF6B35),
        onBackground = Color(0xFF2B190E),
        onSurfaceMuted = Color(0xFF7D634E),
        heartRed = Color(0xFFE11D48),
        heartEmpty = Color(0xFFE3D2BA),
        coinGold = Color(0xFFD97706),
        sunburstLight = Color(0xFFFF8547),
        sunburstDark = Color(0xFFEA580C)
    )

    PlazaThemeOption.SAKURA_PLUM -> PlazaColorPalette(
        option = option,
        bgColor = Color(0xFF190E24),
        bgSubtle = Color(0xFF251536),
        surfaceCard = Color(0xFF2B1840),
        pillSurface = Color(0xFF361F50),
        pillBorder = Color(0xFF523177),
        primaryBlue = Color(0xFFFF5C93),
        onPrimary = Color(0xFFFFFFFF),
        arrowStroke = Color(0xFFFDF2F8),
        arrowActive = Color(0xFFFF5C93),
        arrowActiveGlow = Color(0x66FF5C93),
        arrowError = Color(0xFFFF3358),
        dotColor = Color(0xFF4C2E6D),
        guideLineColor = Color(0x3BFF5C93),
        onBackground = Color(0xFFFDF2F8),
        onSurfaceMuted = Color(0xFFC4A3D9),
        heartRed = Color(0xFFFF4D79),
        heartEmpty = Color(0xFF4A2E66),
        coinGold = Color(0xFFFFD43B),
        sunburstLight = Color(0xFFEC4899),
        sunburstDark = Color(0xFFBE185D)
    )
}
