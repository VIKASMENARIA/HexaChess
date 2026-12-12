package com.hexachess.threeplayer.classic

import kotlinx.serialization.Serializable

/**
 * Chess Clock presets and state tracking for Bullet, Blitz, Rapid, and Classical.
 */
enum class TimeControlPreset(
    val title: String,
    val initialMinutes: Int,
    val incrementSeconds: Int,
    val category: String
) {
    BULLET_1_0("1 min (Bullet)", 1, 0, "Bullet"),
    BULLET_2_1("2 | 1 (Bullet)", 2, 1, "Bullet"),
    BLITZ_3_0("3 min (Blitz)", 3, 0, "Blitz"),
    BLITZ_3_2("3 | 2 (Blitz)", 3, 2, "Blitz"),
    BLITZ_5_0("5 min (Blitz)", 5, 0, "Blitz"),
    RAPID_10_0("10 min (Rapid)", 10, 0, "Rapid"),
    RAPID_15_10("15 | 10 (Rapid)", 15, 10, "Rapid"),
    CLASSICAL_30_0("30 min (Classical)", 30, 0, "Classical"),
    UNTIMED("Unlimited Casual", 0, 0, "Casual")
}

@Serializable
data class ChessClockState(
    val preset: TimeControlPreset = TimeControlPreset.RAPID_10_0,
    val whiteTimeMs: Long = 10 * 60 * 1000L,
    val blackTimeMs: Long = 10 * 60 * 1000L,
    val isRunning: Boolean = false,
    val isFlagged: Boolean = false,
    val flaggedColor: ClassicColor? = null
) {
    val isUnlimited: Boolean get() = preset == TimeControlPreset.UNTIMED

    fun formatTime(color: ClassicColor): String {
        if (isUnlimited) return "∞"
        val totalMs = if (color == ClassicColor.WHITE) whiteTimeMs else blackTimeMs
        val totalSeconds = (totalMs / 1000).coerceAtLeast(0)
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        val tenths = (totalMs % 1000) / 100

        return if (mins == 0L && totalSeconds < 20) {
            // Under 20 seconds, show tenths of a second like tournament DGT clocks
            String.format("%02d.%d", secs, tenths)
        } else {
            String.format("%02d:%02d", mins, secs)
        }
    }

    companion object {
        fun fromPreset(preset: TimeControlPreset): ChessClockState {
            val ms = preset.initialMinutes * 60 * 1000L
            return ChessClockState(
                preset = preset,
                whiteTimeMs = ms,
                blackTimeMs = ms,
                isRunning = false,
                isFlagged = false,
                flaggedColor = null
            )
        }
    }
}

