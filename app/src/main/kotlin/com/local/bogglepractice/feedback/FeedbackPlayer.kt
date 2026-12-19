package com.local.bogglepractice.feedback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight zero-asset audio & haptic feedback controller.
 * Synthesizes crisp, warm ascending pentatonic sine-pop AudioTracks in memory so every
 * selected letter feels tactile and musical—zero clicks, zero extra asset files.
 */
class FeedbackPlayer {
    private val sampleRate = 22_050

    // Cheerful ascending major pentatonic frequencies (C5 -> A6) for letter-selection pops
    private val noteFreqs = floatArrayOf(
        523.25f, 587.33f, 659.25f, 783.99f, 880.00f,
        1046.50f, 1174.66f, 1318.51f, 1567.98f, 1760.00f,
    )

    private val popTracks: List<AudioTrack?> = noteFreqs.map { freq ->
        buildPopTrack(freqHz = freq, durationMs = 55, volume = 0.36f)
    }
    private val backtrackTrack: AudioTrack? = buildPopTrack(freqHz = 340f, durationMs = 38, volume = 0.22f)

    private var toneGen: ToneGenerator? = runCatching {
        ToneGenerator(AudioManager.STREAM_MUSIC, 38)
    }.getOrNull()

    fun tileTick(view: View?, hapticsEnabled: Boolean) {
        if (!hapticsEnabled || view == null) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Plays a crisp ascending pop sound + haptic when a letter is selected (or soft tick on backtrack). */
    fun letterPop(
        view: View?,
        pathLength: Int,
        isBacktrack: Boolean,
        hapticsEnabled: Boolean,
        soundEnabled: Boolean,
    ) {
        if (hapticsEnabled && view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        if (!soundEnabled) return
        val track = if (isBacktrack) {
            backtrackTrack
        } else {
            popTracks.getOrNull((pathLength - 1).coerceIn(0, popTracks.lastIndex))
        }
        playStaticTrack(track)
    }

    fun validWord(view: View?, isBonus: Boolean, hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled && view != null) {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            view.performHapticFeedback(constant)
        }
        if (soundEnabled) {
            val tone = if (isBonus) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP2
            runCatching { toneGen?.startTone(tone, if (isBonus) 115 else 75) }
        }
    }

    fun duplicateWord(view: View?, hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled && view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        if (soundEnabled) {
            runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 55) }
        }
    }

    fun invalidWord(view: View?, hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled && view != null) {
            val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
            view.performHapticFeedback(constant)
        }
        if (soundEnabled) {
            runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_NACK, 90) }
        }
    }

    fun countdownTick(soundEnabled: Boolean, isFinalGo: Boolean) {
        if (!soundEnabled) return
        val tone = if (isFinalGo) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP
        runCatching { toneGen?.startTone(tone, if (isFinalGo) 130 else 50) }
    }

    fun timeUp(view: View?, hapticsEnabled: Boolean, soundEnabled: Boolean) {
        if (hapticsEnabled && view != null) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        if (soundEnabled) {
            runCatching { toneGen?.startTone(ToneGenerator.TONE_SUP_ERROR, 260) }
        }
    }

    fun release() {
        popTracks.forEach { runCatching { it?.release() } }
        runCatching { backtrackTrack?.release() }
        runCatching { toneGen?.release() }
        toneGen = null
    }

    private fun playStaticTrack(track: AudioTrack?) {
        if (track == null) return
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
            track.reloadStaticData()
            track.setPlaybackHeadPosition(0)
            track.play()
        }
    }

    private fun buildPopTrack(freqHz: Float, durationMs: Int, volume: Float): AudioTrack? = runCatching {
        val sampleCount = (sampleRate * durationMs) / 1000
        val pcm = ShortArray(sampleCount)
        val attackSamples = (sampleRate * 0.004f).toInt().coerceAtLeast(1)
        val twoPi = 2.0 * PI
        for (i in 0 until sampleCount) {
            val t = i.toFloat() / sampleRate
            // Slight upward pitch chirp for a playful bubble/keycap pop
            val instFreq = freqHz * (1.0f + 0.14f * exp(-t * 95f))
            val env = when {
                i < attackSamples -> i.toFloat() / attackSamples
                else -> exp(-(t * 58f))
            }
            val s = sin(twoPi * instFreq * t) + 0.22 * sin(twoPi * instFreq * 2.0 * t)
            pcm[i] = (s * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        val bytes = pcm.size * 2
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
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track
    }.getOrNull()
}
