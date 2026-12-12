package com.hexachess.threeplayer.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Procedural Real-time Audio Synthesizer for Chess Sound Effects.
 * Generates tactile, crisp wooden and chime audio natively with zero asset dependencies.
 */
object ChessAudioEngine {

    private const val SAMPLE_RATE = 44100
    var isMuted: Boolean = false

    private val audioScope = CoroutineScope(Dispatchers.Default)

    /**
     * Tactile wooden tap when a piece lands.
     */
    fun playMove() {
        if (isMuted) return
        audioScope.launch {
            val durationMs = 60
            val numSamples = (SAMPLE_RATE * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val freq = 180.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                // Decaying sine pulse + small noise for wooden resonance
                val envelope = exp(-t * 55.0)
                val tone = sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * (freq * 0.5) * t) * 0.3
                val sample = (tone * envelope * 24000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }
            playPcm(buffer)
        }
    }

    /**
     * Snappy capture sound - crisp wood strike with higher transient.
     */
    fun playCapture() {
        if (isMuted) return
        audioScope.launch {
            val durationMs = 85
            val numSamples = (SAMPLE_RATE * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val freq1 = 280.0
            val freq2 = 140.0

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val envelope = exp(-t * 40.0)
                val strike = (sin(2.0 * PI * freq1 * t) * 0.6 + sin(2.0 * PI * freq2 * t) * 0.4)
                val noise = (Math.random() * 2.0 - 1.0) * exp(-t * 120.0) * 0.3
                val sample = ((strike + noise) * envelope * 28000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }
            playPcm(buffer)
        }
    }

    /**
     * High tense bell chime on Check.
     */
    fun playCheck() {
        if (isMuted) return
        audioScope.launch {
            val durationMs = 280
            val numSamples = (SAMPLE_RATE * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val freq = 659.25 // E5 chime

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val envelope = exp(-t * 9.0)
                val chime = sin(2.0 * PI * freq * t) * 0.6 + sin(2.0 * PI * (freq * 2.0) * t) * 0.3 + sin(2.0 * PI * (freq * 3.01) * t) * 0.1
                val sample = (chime * envelope * 22000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }
            playPcm(buffer)
        }
    }

    /**
     * Double tap for castling.
     */
    fun playCastle() {
        if (isMuted) return
        audioScope.launch {
            val durationMs = 150
            val numSamples = (SAMPLE_RATE * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val gap = (numSamples * 0.45).toInt()

            for (i in 0 until numSamples) {
                val t1 = i.toDouble() / SAMPLE_RATE
                val t2 = (i - gap).toDouble() / SAMPLE_RATE
                val env1 = if (i < gap) exp(-t1 * 50.0) else 0.0
                val env2 = if (i >= gap) exp(-t2 * 50.0) else 0.0

                val sample1 = sin(2.0 * PI * 200.0 * t1) * env1
                val sample2 = sin(2.0 * PI * 240.0 * t2) * env2
                val sample = ((sample1 + sample2) * 22000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }
            playPcm(buffer)
        }
    }

    /**
     * Celebratory Grandmaster victory arpeggio chord (C4, E4, G4, C5).
     */
    fun playVictory() {
        if (isMuted) return
        audioScope.launch {
            val durationMs = 700
            val numSamples = (SAMPLE_RATE * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val notes = listOf(261.63, 329.63, 392.00, 523.25)
            val stepSamples = numSamples / notes.size

            for (i in 0 until numSamples) {
                val noteIdx = (i / stepSamples).coerceIn(0, notes.size - 1)
                val freq = notes[noteIdx]
                val t = (i % stepSamples).toDouble() / SAMPLE_RATE
                val globalT = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 6.0) * (1.0 - (globalT / (durationMs / 1000.0)) * 0.3)
                val wave = (sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * (freq * 2.0) * t) * 0.3) * env
                val sample = (wave * 26000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }
            playPcm(buffer)
        }
    }

    /**
     * Mellow tone for Draw / Stalemate.
     */
    fun playDraw() {
        if (isMuted) return
        audioScope.launch {
            val durationMs = 350
            val numSamples = (SAMPLE_RATE * durationMs / 1000)
            val buffer = ShortArray(numSamples)
            val freq = 349.23 // F4 mellow

            for (i in 0 until numSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val envelope = exp(-t * 8.0)
                val wave = sin(2.0 * PI * freq * t) * envelope
                val sample = (wave * 20000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                buffer[i] = sample.toShort()
            }
            playPcm(buffer)
        }
    }

    private fun playPcm(buffer: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            // Track cleans itself up when finished
            track.setNotificationMarkerPosition(buffer.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    try {
                        t?.stop()
                        t?.release()
                    } catch (_: Exception) {}
                }
                override fun onPeriodicNotification(t: AudioTrack?) {}
            })
        } catch (_: Exception) {
            // Audio fail safe
        }
    }
}

