package com.hexachess.threeplayer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.hexachess.threeplayer.ai.AiDifficulty
import com.hexachess.threeplayer.classic.TimeControlPreset
import com.hexachess.threeplayer.ui.components.IndianChessHeroBanner
import com.hexachess.threeplayer.ui.theme.*

/**
 * CHECKMATE KING Main Menu.
 * Features:
 * - High-Quality Indian Royal Chess Hero Visual Banner.
 * - Light / Dark Theme Mode toggle button with Sun / Moon icon.
 * - Segmented Mode Switcher (3-Player Hex vs 2-Player Normal Chess).
 * - Floating gold dust particle animation.
 */
@Composable
fun MainMenuScreen(
    onPlayVsAi: (AiDifficulty) -> Unit,
    onPassAndPlay: () -> Unit,
    onLocalMultiplayer: () -> Unit,
    onPlayClassicVsAi: (AiDifficulty, TimeControlPreset) -> Unit,
    onPlayClassicPassAndPlay: (TimeControlPreset) -> Unit,
    onPlayClassicMultiplayer: () -> Unit,
    isDarkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = 3-Player Hex, 1 = 2-Player Classic
    var showDifficultyDialog by remember { mutableStateOf(false) }
    var isClassicalDifficulty by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var selectedTimeControl by remember { mutableStateOf(TimeControlPreset.RAPID_10_0) }

    // Floating particles
    val infiniteTransition = rememberInfiniteTransition(label = "particles")
    val particlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particlePhase"
    )

    val bgBrush = if (isDarkTheme) {
        Brush.verticalGradient(
            listOf(Color(0xFF060910), Color(0xFF0F1726), Color(0xFF070B14))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9), Color(0xFFE2E8F0))
        )
    }

    val primaryTextColor = if (isDarkTheme) IvoryWhite else Color(0xFF0F172A)
    val secondaryTextColor = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF475569)
    val cardBg = if (isDarkTheme) Color(0xFF101929) else Color(0xFFFFFFFF)
    val cardBorder = if (isDarkTheme) ObsidianBorder else Color(0xFFE2E8F0)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush = bgBrush)
    ) {
        // Floating Gold Particles (in dark mode)
        if (isDarkTheme) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                for (i in 0..16) {
                    val seed = i * 137.5f
                    val speed = 0.5f + (i % 5) * 0.2f
                    val y = (h - ((particlePhase * speed * h + seed * 10) % h))
                    val x = ((seed * 7f) % w) + kotlin.math.sin((particlePhase * 6.28f + i).toDouble()).toFloat() * 16f
                    val radius = 1.2f + (i % 3) * 1.0f
                    val alpha = (0.25f + (i % 4) * 0.15f) * (1f - (y / h))

                    drawCircle(
                        color = SwarnaBright.copy(alpha = alpha.coerceIn(0.1f, 0.7f)),
                        radius = radius,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Top Bar: Theme Mode Toggle Button & Title ──────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Title Tag
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "👑", fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CHECKMATE : KINGS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SwarnaGold,
                        letterSpacing = 1.5.sp
                    )
                }

                // Light / Dark Mode Toggle Pill Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isDarkTheme) Color(0xFF1E293B) else Color(0xFFE2E8F0))
                        .border(
                            1.dp,
                            if (isDarkTheme) SwarnaGold.copy(alpha = 0.5f) else Color(0xFFCBD5E1),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable(onClick = onToggleTheme)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isDarkTheme) "🌙 Dark" else "☀️ Light",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkTheme) SwarnaChampagne else Color(0xFF0F172A)
                        )
                    }
                }
            }

            // ── AI Generated Indian Royal Style Hero Artwork ───────────
            IndianChessHeroBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // ── Mode Switcher Segmented Tabs ───────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDarkTheme) Color(0xFF0E1624) else Color(0xFFE2E8F0))
                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Tab 0: 3-Player Hex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selectedTab == 0) {
                                Brush.linearGradient(listOf(KesariGold, KesariDark))
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable { selectedTab = 0 }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "⬢ 3-Player Hex",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (selectedTab == 0) Color.Black else secondaryTextColor
                    )
                }

                // Tab 1: Normal 2-Player Classic
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (selectedTab == 1) {
                                Brush.linearGradient(listOf(MayuraAqua, MayuraMidnight))
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .clickable { selectedTab = 1 }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "♟ Normal 2P Chess",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Medium,
                        color = if (selectedTab == 1) Color.White else secondaryTextColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ── Menu Cards for Selected Mode ───────────────────────────
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.96f))
                        .togetherWith(fadeOut(animationSpec = tween(160)))
                },
                label = "menuTabTransition"
            ) { tab ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    if (tab == 0) {
                        // ── 3-PLAYER HEXAGONAL ─────────────────────────
                        LuxuryMenuCard(
                            title = "Play vs AI Bots",
                            subtitle = "Command White against autonomous Mayura & Kesari bot engines",
                            badge = "3-WAY",
                            accentColor = KesariGold,
                            isDark = isDarkTheme,
                            onClick = {
                                isClassicalDifficulty = false
                                showDifficultyDialog = true
                            }
                        )

                        LuxuryMenuCard(
                            title = "Pass & Play (3 Players)",
                            subtitle = "Three players take sequential turns clockwise on one device",
                            badge = "HOTSEAT",
                            accentColor = SwarnaGold,
                            isDark = isDarkTheme,
                            onClick = onPassAndPlay
                        )

                        LuxuryMenuCard(
                            title = "Wireless Arena (P2P)",
                            subtitle = "RFCOMM Bluetooth or Wi-Fi Direct multi-device lobby",
                            badge = "WIRELESS",
                            accentColor = MayuraAqua,
                            isDark = isDarkTheme,
                            onClick = onLocalMultiplayer
                        )
                    } else {
                        // ── NORMAL 2-PLAYER BLACK & WHITE CHESS ────────
                        LuxuryMenuCard(
                            title = "Play vs Grandmaster AI",
                            subtitle = "FIDE-compliant 8x8 tournament chess with eval bar & hints",
                            badge = "SOLO BOT",
                            accentColor = if (isDarkTheme) MayuraAqua else Color(0xFF0284C7),
                            isDark = isDarkTheme,
                            onClick = {
                                isClassicalDifficulty = true
                                showDifficultyDialog = true
                            }
                        )

                        LuxuryMenuCard(
                            title = "Pass & Play (2 Players)",
                            subtitle = "Standard 8x8 tournament board with chess clocks & drag-and-drop",
                            badge = "HOTSEAT",
                            accentColor = SwarnaGold,
                            isDark = isDarkTheme,
                            onClick = { onPlayClassicPassAndPlay(selectedTimeControl) }
                        )

                        LuxuryMenuCard(
                            title = "Offline P2P Multiplayer",
                            subtitle = "Play nearby with Bluetooth RFCOMM or local Wi-Fi Direct",
                            badge = "OFFLINE P2P",
                            accentColor = AshokaEmerald,
                            isDark = isDarkTheme,
                            onClick = onPlayClassicMultiplayer
                        )
                    }

                    // Rules & Guide
                    LuxuryMenuCard(
                        title = "Rules & Movement Guide",
                        subtitle = "Castling, en passant, promotion, repetition, 50-move rule & hex",
                        badge = "RULES",
                        accentColor = Color(0xFF38BDF8),
                        isDark = isDarkTheme,
                        onClick = { showRulesDialog = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

            // ── Footer & Privacy Policy ─────────────────────────────────
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "CheckMate : Kings · Royal Indian Grandmaster Chess",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryTextColor
                )
                Text(
                    text = "Privacy Policy",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SwarnaGold,
                    modifier = Modifier
                        .clickable {
                            try {
                                uriHandler.openUri("https://htmlpreview.github.io/?https://raw.githubusercontent.com/VIKASMENARIA/HexaChess/main/PRIVACY_POLICY.html")
                            } catch (_: Exception) {}
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }

    // ── Difficulty Dialog ──────────────────────────────────────────────
    if (showDifficultyDialog) {
        Dialog(onDismissRequest = { showDifficultyDialog = false }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) Color(0xFF10192A) else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, SwarnaGold, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isClassicalDifficulty) "Normal Chess Bot Level" else "Hex Arena Bot Level",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose your AI adversary's tactical skill",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    if (isClassicalDifficulty) {
                        Text(
                            text = "Time Control: ${selectedTimeControl.title}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SwarnaGold,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                TimeControlPreset.BULLET_1_0 to "1m",
                                TimeControlPreset.BLITZ_3_2 to "3|2",
                                TimeControlPreset.RAPID_10_0 to "10m",
                                TimeControlPreset.CLASSICAL_30_0 to "30m",
                                TimeControlPreset.UNTIMED to "∞"
                            ).forEach { (preset, label) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selectedTimeControl == preset) SwarnaGold else Color(0xFF1E293B))
                                        .clickable { selectedTimeControl = preset }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selectedTimeControl == preset) Color.Black else Color.White
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    LuxuryDifficultyOption(
                        level = "Scholar (Easy)",
                        desc = "Casual play with basic capture priority",
                        badge = "Casual",
                        badgeColor = AshokaEmerald,
                        isDark = isDarkTheme,
                        onClick = {
                            showDifficultyDialog = false
                            if (isClassicalDifficulty) onPlayClassicVsAi(AiDifficulty.EASY, selectedTimeControl)
                            else onPlayVsAi(AiDifficulty.EASY)
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LuxuryDifficultyOption(
                        level = "Warrior (Medium)",
                        desc = "Minimax search with piece safety & center control",
                        badge = "Balanced",
                        badgeColor = KesariGold,
                        isDark = isDarkTheme,
                        onClick = {
                            showDifficultyDialog = false
                            if (isClassicalDifficulty) onPlayClassicVsAi(AiDifficulty.MEDIUM, selectedTimeControl)
                            else onPlayVsAi(AiDifficulty.MEDIUM)
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LuxuryDifficultyOption(
                        level = "Grandmaster (Hard)",
                        desc = "Alpha-Beta search with deep positional evaluation",
                        badge = "Master",
                        badgeColor = SindoorRuby,
                        isDark = isDarkTheme,
                        onClick = {
                            showDifficultyDialog = false
                            if (isClassicalDifficulty) onPlayClassicVsAi(AiDifficulty.HARD, selectedTimeControl)
                            else onPlayVsAi(AiDifficulty.HARD)
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(onClick = { showDifficultyDialog = false }) {
                        Text("Cancel", color = secondaryTextColor)
                    }
                }
            }
        }
    }

    // ── Rules Dialog ───────────────────────────────────────────────────
    if (showRulesDialog) {
        Dialog(onDismissRequest = { showRulesDialog = false }) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDarkTheme) Color(0xFF10192A) else Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .border(1.5.dp, SwarnaGold, RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .padding(22.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "Checkmate King Rules & Guide",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = SwarnaGold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    RulesItem(
                        title = "1. Normal 2-Player Chess",
                        content = "Standard 8x8 board with normal black and white pieces. Supports castling (kingside/queenside), en passant captures, pawn promotions, check, and checkmate.",
                        isDark = isDarkTheme
                    )

                    RulesItem(
                        title = "2. 3-Player Hexagonal Chess",
                        content = "Played on a 91-cell hexagonal grid with 120° player sectors. Turns rotate clockwise: White → Black → Red. When a king is checkmated, that player is eliminated. The last surviving king wins.",
                        isDark = isDarkTheme
                    )

                    RulesItem(
                        title = "3. 3D & 2D Perspective Views",
                        content = "Use the '3D On / 2D Flat' toggle button in-game anytime to switch between a flat top-down tactical view and an angled 3D Grandmaster perspective with depth and cast shadows.",
                        isDark = isDarkTheme
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { showRulesDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = KesariGold)
                    ) {
                        Text("Got it", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LuxuryMenuCard(
    title: String,
    subtitle: String,
    badge: String,
    accentColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(accentColor.copy(alpha = if (isDark) 0.55f else 0.4f), accentColor.copy(alpha = 0.15f))
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF101929) else Color(0xFFFFFFFF)
        ),
        elevation = if (isDark) CardDefaults.cardElevation(0.dp) else CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) IvoryWhite else Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.12f))
                            .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 9.sp,
                            color = accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                    lineHeight = 16.sp
                )
            }

            Text(
                text = "›",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@Composable
private fun LuxuryDifficultyOption(
    level: String,
    desc: String,
    badge: String,
    badgeColor: Color,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) Color(0xFF162235) else Color(0xFFF1F5F9)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = level,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) IvoryWhite else Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .border(1.dp, badgeColor, RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badge,
                            fontSize = 9.sp,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                )
            }
        }
    }
}

@Composable
private fun RulesItem(title: String, content: String, isDark: Boolean) {
    Column(modifier = Modifier.padding(bottom = 14.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SwarnaGold
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = content,
            style = MaterialTheme.typography.bodySmall,
            color = if (isDark) IvoryWarm else Color(0xFF334155),
            lineHeight = 18.sp
        )
    }
}
