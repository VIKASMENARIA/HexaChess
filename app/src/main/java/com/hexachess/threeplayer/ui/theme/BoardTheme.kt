package com.hexachess.threeplayer.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Selectable Board Themes for CheckMate : Kings.
 */
enum class BoardTheme(
    val displayName: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val frameBorder: Color,
    val goldAccent: Color,
    val lastMoveHighlight: Color,
    val selectedHighlight: Color
) {
    CLASSIC_WOOD(
        displayName = "Classic Wood",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        frameBorder = Color(0xFF4A3525),
        goldAccent = Color(0xFFD4AF37),
        lastMoveHighlight = Color(0x66CDD26A),
        selectedHighlight = Color(0x88F7EC74)
    ),
    TOURNAMENT_GREEN(
        displayName = "Tournament Green",
        lightSquare = Color(0xFFFFFFDD),
        darkSquare = Color(0xFF86A666),
        frameBorder = Color(0xFF2E4022),
        goldAccent = Color(0xFFE5C158),
        lastMoveHighlight = Color(0x66BACA44),
        selectedHighlight = Color(0x88F7EC74)
    ),
    EMERALD(
        displayName = "Ashoka Emerald",
        lightSquare = Color(0xFFE8EDF9),
        darkSquare = Color(0xFF10B981),
        frameBorder = Color(0xFF064E3B),
        goldAccent = Color(0xFFFFD700),
        lastMoveHighlight = Color(0x6634D399),
        selectedHighlight = Color(0x886EE7B7)
    ),
    SLATE_MODERN(
        displayName = "Slate Modern",
        lightSquare = Color(0xFFDEE3E6),
        darkSquare = Color(0xFF8CA2AD),
        frameBorder = Color(0xFF1E293B),
        goldAccent = Color(0xFF38BDF8),
        lastMoveHighlight = Color(0x6660A5FA),
        selectedHighlight = Color(0x8893C5FD)
    ),
    INDIAN_ROYAL(
        displayName = "Royal Saffron",
        lightSquare = Color(0xFFFFF7ED),
        darkSquare = Color(0xFF9A3412),
        frameBorder = Color(0xFF431407),
        goldAccent = Color(0xFFFFB74D),
        lastMoveHighlight = Color(0x66F97316),
        selectedHighlight = Color(0x88FDBA74)
    )
}

