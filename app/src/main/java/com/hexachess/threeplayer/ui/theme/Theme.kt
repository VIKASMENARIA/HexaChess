package com.hexachess.threeplayer.ui.theme

import android.app.Activity
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ══════════════════════════════════════════════════════════════════
// ── CHECKMATE KING ROYAL PALETTE (Dark & Light Grandmaster) ───────
// ══════════════════════════════════════════════════════════════════

// ── Dark Backdrops ──────────────────────────────────────────────
val ObsidianDeep = Color(0xFF070A0F)        // Deepest celestial black
val ObsidianSurface = Color(0xFF0F1522)     // Polished slate surface
val ObsidianCard = Color(0xFF172033)        // Elevated glassmorphic card
val ObsidianBorder = Color(0xFF26334D)      // Subtle metallic border

// ── Light Mode Backdrops ────────────────────────────────────────
val LightBackground = Color(0xFFF8F9FC)     // Crisp warm pearl background
val LightSurface = Color(0xFFFFFFFF)        // Clean white cards
val LightCard = Color(0xFFF1F5F9)           // Soft elevated parchment
val LightBorder = Color(0xFFE2E8F0)         // Subtle crisp border

// ── Imperial Saffron / Kesari ───────────────────────────────────
val KesariGold = Color(0xFFFF9933)          // Sacred saffron
val KesariVibrant = Color(0xFFFF6F00)       // Radiant amber-orange
val KesariGlow = Color(0xFFFFB74D)          // Golden warm glow
val KesariDark = Color(0xFFB7410E)          // Deep carnelian

// ── Mayura Peacock Blue ─────────────────────────────────────────
val MayuraMidnight = Color(0xFF0A192F)      // Deep sea navy
val MayuraRoyal = Color(0xFF0284C7)         // Peacock vibrant cyan-blue
val MayuraAqua = Color(0xFF38BDF8)          // Luminescent electric blue
val MayuraTeal = Color(0xFF0D9488)          // Royal peacock plumage teal

// ── Temple Gold / Swarna ────────────────────────────────────────
val SwarnaGold = Color(0xFFD4AF37)          // 24K temple gold
val SwarnaBright = Color(0xFFFFD700)        // Pure bright gold
val SwarnaChampagne = Color(0xFFFDE68A)     // Ivory gold leaf
val SwarnaBorder = Color(0xFF996515)        // Antique brass gold

// ── Ashoka Emerald ──────────────────────────────────────────────
val AshokaEmerald = Color(0xFF10B981)       // Vibrant royal emerald
val AshokaDeep = Color(0xFF065F46)          // Deep forest jade
val AshokaGlow = Color(0xFF34D399)          // Luminous path marker

// ── Sindoor Ruby ────────────────────────────────────────────────
val SindoorRuby = Color(0xFFE11D48)         // Royal crimson
val SindoorGlow = Color(0xFFFB7185)         // Check beacon red

// ── Ivory / Marble ──────────────────────────────────────────────
val IvoryWhite = Color(0xFFFBFBF9)          // Natural marble ivory
val IvoryWarm = Color(0xFFF5EBE1)           // Warm sandalwood ivory
val IvoryMuted = Color(0xFFCBD5E1)          // Slate reflection

// ── Classic Tournament Board Colors (Normal Black & White) ──────
// Standard tournament boards: Crisp light buff & deep dark walnut
val ClassicSquareLight = Color(0xFFEDE0C8)  // Clean natural ivory square
val ClassicSquareDark = Color(0xFF4A3728)   // Warm rich walnut dark square
val ClassicPieceWhite = Color(0xFFFFFFFF)   // Crisp pure white piece
val ClassicPieceBlack = Color(0xFF18181B)   // Crisp pure black piece

// ── Player Colors ───────────────────────────────────────────────
val WhitePlayerColor = IvoryWhite
val BlackPlayerColor = Color(0xFF38BDF8)
val RedPlayerColor = KesariGold

// ── Hex Board Tile Tones ────────────────────────────────────────
val HexLightCell = Color(0xFF1E293B)
val HexMediumCell = Color(0xFF141D2D)
val HexDarkCell = Color(0xFF0B111D)

val HexSelectedCell = Color(0xFFD4AF37)
val HexValidMoveCell = Color(0xFF10B981)
val HexCaptureCell = Color(0xFFE11D48)
val HexLastMoveCell = Color(0xFFFF9933)
val HexCheckCell = Color(0xFFFF1744)

// ── Gradients ───────────────────────────────────────────────────
val RoyalGoldGradient = Brush.linearGradient(
    colors = listOf(SwarnaBright, SwarnaGold, SwarnaBorder)
)

val KesariSunsetGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFF7A00), Color(0xFFFF3D00), Color(0xFFE11D48))
)

val MayuraPeacockGradient = Brush.linearGradient(
    colors = listOf(MayuraAqua, MayuraRoyal, MayuraTeal)
)

// Legacy aliases
val HexDarkPrimary = KesariGold
val HexDarkSecondary = SwarnaGold
val HexDarkTertiary = MayuraRoyal
val HexDarkBackground = ObsidianDeep
val HexDarkSurface = ObsidianSurface
val HexDarkSurfaceVariant = ObsidianCard
val HexDarkOutline = ObsidianBorder
val GoldPlayerColor = SwarnaGold

private val DarkColorScheme = darkColorScheme(
    primary = KesariGold,
    secondary = SwarnaGold,
    tertiary = MayuraRoyal,
    background = ObsidianDeep,
    surface = ObsidianSurface,
    surfaceVariant = ObsidianCard,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = IvoryWhite,
    onSurface = IvoryWhite,
    outline = ObsidianBorder
)

private val LightColorScheme = lightColorScheme(
    primary = KesariVibrant,
    secondary = SwarnaGold,
    tertiary = MayuraRoyal,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = LightCard,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    outline = LightBorder
)

val HexaChessTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        letterSpacing = 0.5.sp
    ),
    displayMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        letterSpacing = 0.3.sp
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 0.15.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = 0.15.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.3.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        letterSpacing = 1.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun HexaChessTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HexaChessTypography,
        content = content
    )
}
