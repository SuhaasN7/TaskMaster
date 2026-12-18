package com.suhaas.taskmaster.audio

import com.suhaas.taskmaster.domain.model.CompletionSoundStyle
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

enum class SoundCue {
    TASK_COMPLETE,
    SUBTASK_TICK,
    ALL_TODAY_DONE,
    POMODORO_COMPLETE,
    TASK_SAVED,
    SWIPE_DELETE,
    DRAG_PICKUP
}

/**
 * Pure-Kotlin 16-bit mono PCM synthesizer (44.1 kHz, zero bundled audio assets).
 * Every waveform uses smooth attack/decay envelopes and continuous phase accumulation
 * so cues sound crisp, tactile, and free of boundary clicks.
 */
object PcmSoundSynthesizer {
    const val SAMPLE_RATE = 44_100
    private const val TWO_PI = 2.0 * PI

    fun synthesizeCompletion(style: CompletionSoundStyle): ShortArray = when (style) {
        CompletionSoundStyle.BUBBLE_POP -> synthesizeBubblePop()
        CompletionSoundStyle.WARM_POP -> synthesizeWarmPop()
        CompletionSoundStyle.GLASS_CHIME -> synthesizeGlassChime()
        CompletionSoundStyle.MARIMBA -> synthesizeMarimba()
        CompletionSoundStyle.OFF -> ShortArray(0)
    }

    fun synthesizeCue(
        cue: SoundCue,
        completionStyle: CompletionSoundStyle = CompletionSoundStyle.BUBBLE_POP
    ): ShortArray {
        if (completionStyle == CompletionSoundStyle.OFF) return ShortArray(0)
        return when (cue) {
            SoundCue.TASK_COMPLETE -> synthesizeCompletion(completionStyle)
            SoundCue.SUBTASK_TICK -> synthesizeSubtaskTick()
            SoundCue.ALL_TODAY_DONE -> synthesizeAllTodayDone()
            SoundCue.POMODORO_COMPLETE -> synthesizePomodoroSingingBowl()
            SoundCue.TASK_SAVED -> synthesizeTaskSaved()
            SoundCue.SWIPE_DELETE -> synthesizeSwipeDelete()
            SoundCue.DRAG_PICKUP -> synthesizeDragPickup()
        }
    }

    /**
     * Locked Default: Bubble Pop — rapid double upward pitch-glide "pop-pip!":
     * 390->740 Hz (60ms) + 580->1180 Hz (85ms) starting at +52ms.
     */
    fun synthesizeBubblePop(): ShortArray {
        val totalMs = 150
        val buffer = DoubleArray(msToSamples(totalMs))
        mixPitchGlide(
            target = buffer,
            startMs = 0,
            durationMs = 60,
            startHz = 390.0,
            endHz = 740.0,
            gain = 0.58,
            attackMs = 4.0,
            decayRate = 6.2,
            harmonic2 = 0.14
        )
        mixPitchGlide(
            target = buffer,
            startMs = 52,
            durationMs = 85,
            startHz = 580.0,
            endHz = 1180.0,
            gain = 0.66,
            attackMs = 4.0,
            decayRate = 5.4,
            harmonic2 = 0.12
        )
        return finalizePcm(buffer)
    }

    /**
     * Warm Pop — rounded woody-bubble upward glide with rich low-mid body.
     */
    fun synthesizeWarmPop(): ShortArray {
        val buffer = DoubleArray(msToSamples(115))
        mixPitchGlide(
            target = buffer,
            startMs = 0,
            durationMs = 88,
            startHz = 250.0,
            endHz = 540.0,
            gain = 0.68,
            attackMs = 5.0,
            decayRate = 5.5,
            harmonic2 = 0.22
        )
        mixTone(
            target = buffer,
            startMs = 12,
            durationMs = 75,
            freqHz = 540.0,
            gain = 0.18,
            attackMs = 6.0,
            decayRate = 7.5
        )
        return finalizePcm(buffer)
    }

    /**
     * Glass Chime — clear crystalline C6 + G6 bell shimmer.
     */
    fun synthesizeGlassChime(): ShortArray {
        val buffer = DoubleArray(msToSamples(240))
        mixTone(buffer, startMs = 0, durationMs = 210, freqHz = 1046.50, gain = 0.44, attackMs = 3.0, decayRate = 5.2)
        mixTone(buffer, startMs = 0, durationMs = 175, freqHz = 2093.00, gain = 0.16, attackMs = 2.0, decayRate = 7.2)
        mixTone(buffer, startMs = 28, durationMs = 200, freqHz = 1567.98, gain = 0.36, attackMs = 3.0, decayRate = 5.4)
        mixTone(buffer, startMs = 28, durationMs = 140, freqHz = 3135.96, gain = 0.08, attackMs = 2.0, decayRate = 8.5)
        return finalizePcm(buffer)
    }

    /**
     * Marimba — warm wooden two-note upward interval (C5 -> E5) with classic 4x overtone.
     */
    fun synthesizeMarimba(): ShortArray {
        val buffer = DoubleArray(msToSamples(220))
        // Note 1: C5 (523.25 Hz)
        mixTone(buffer, startMs = 0, durationMs = 110, freqHz = 523.25, gain = 0.56, attackMs = 2.5, decayRate = 7.0)
        mixTone(buffer, startMs = 0, durationMs = 40, freqHz = 2093.0, gain = 0.15, attackMs = 1.5, decayRate = 12.0)
        // Note 2: E5 (659.25 Hz)
        mixTone(buffer, startMs = 58, durationMs = 150, freqHz = 659.25, gain = 0.62, attackMs = 2.5, decayRate = 5.8)
        mixTone(buffer, startMs = 58, durationMs = 45, freqHz = 2637.0, gain = 0.14, attackMs = 1.5, decayRate = 12.0)
        return finalizePcm(buffer)
    }

    /**
     * Subtask Tick — light, crisp micro-pop.
     */
    private fun synthesizeSubtaskTick(): ShortArray {
        val buffer = DoubleArray(msToSamples(48))
        mixPitchGlide(
            target = buffer,
            startMs = 0,
            durationMs = 36,
            startHz = 720.0,
            endHz = 1040.0,
            gain = 0.36,
            attackMs = 2.5,
            decayRate = 8.0,
            harmonic2 = 0.08
        )
        return finalizePcm(buffer)
    }

    /**
     * All Today Done — calm rising C-major arpeggio chord (C5 -> E5 -> G5 -> C6).
     */
    private fun synthesizeAllTodayDone(): ShortArray {
        val buffer = DoubleArray(msToSamples(580))
        val notes = listOf(
            Triple(0, 523.25, 0.34),
            Triple(68, 659.25, 0.34),
            Triple(136, 783.99, 0.36),
            Triple(204, 1046.50, 0.42)
        )
        notes.forEach { (startMs, freq, gain) ->
            val dur = (560 - startMs).coerceAtLeast(180)
            mixTone(buffer, startMs = startMs, durationMs = dur, freqHz = freq, gain = gain, attackMs = 10.0, decayRate = 4.2)
            mixTone(buffer, startMs = startMs, durationMs = (dur * 0.65).roundToInt(), freqHz = freq * 2.0, gain = gain * 0.18, attackMs = 8.0, decayRate = 6.8)
        }
        return finalizePcm(buffer)
    }

    /**
     * Pomodoro Singing Bowl — warm resonant Tibetan bowl with gentle harmonic beating.
     */
    private fun synthesizePomodoroSingingBowl(): ShortArray {
        val buffer = DoubleArray(msToSamples(950))
        // Fundamental + slight detune for natural acoustic shimmer
        mixTone(buffer, startMs = 0, durationMs = 930, freqHz = 261.63, gain = 0.44, attackMs = 28.0, decayRate = 3.2)
        mixTone(buffer, startMs = 0, durationMs = 900, freqHz = 263.40, gain = 0.18, attackMs = 35.0, decayRate = 3.5)
        // Warm partials (characteristic singing bowl overtone ratios ~2.76x and ~5.4x)
        mixTone(buffer, startMs = 0, durationMs = 760, freqHz = 722.0, gain = 0.22, attackMs = 20.0, decayRate = 4.4)
        mixTone(buffer, startMs = 0, durationMs = 740, freqHz = 724.5, gain = 0.10, attackMs = 24.0, decayRate = 4.6)
        mixTone(buffer, startMs = 0, durationMs = 450, freqHz = 1412.0, gain = 0.08, attackMs = 12.0, decayRate = 6.5)
        return finalizePcm(buffer)
    }

    /**
     * Task Saved — gentle subtle confirmation blip.
     */
    private fun synthesizeTaskSaved(): ShortArray {
        val buffer = DoubleArray(msToSamples(58))
        mixPitchGlide(
            target = buffer,
            startMs = 0,
            durationMs = 46,
            startHz = 440.0,
            endHz = 620.0,
            gain = 0.30,
            attackMs = 4.0,
            decayRate = 6.8,
            harmonic2 = 0.08
        )
        return finalizePcm(buffer)
    }

    /**
     * Swipe Delete — soft muted downward sweep.
     */
    private fun synthesizeSwipeDelete(): ShortArray {
        val buffer = DoubleArray(msToSamples(82))
        mixPitchGlide(
            target = buffer,
            startMs = 0,
            durationMs = 72,
            startHz = 320.0,
            endHz = 145.0,
            gain = 0.36,
            attackMs = 4.0,
            decayRate = 5.5,
            harmonic2 = 0.10
        )
        return finalizePcm(buffer)
    }

    /**
     * Drag Pickup — ultra-subtle low tactile tap.
     */
    private fun synthesizeDragPickup(): ShortArray {
        val buffer = DoubleArray(msToSamples(32))
        mixPitchGlide(
            target = buffer,
            startMs = 0,
            durationMs = 24,
            startHz = 260.0,
            endHz = 340.0,
            gain = 0.24,
            attackMs = 2.0,
            decayRate = 8.5,
            harmonic2 = 0.06
        )
        return finalizePcm(buffer)
    }

    private fun mixPitchGlide(
        target: DoubleArray,
        startMs: Int,
        durationMs: Int,
        startHz: Double,
        endHz: Double,
        gain: Double,
        attackMs: Double,
        decayRate: Double,
        harmonic2: Double
    ) {
        val startIdx = msToSamples(startMs)
        val count = msToSamples(durationMs)
        val attackSamples = (attackMs * SAMPLE_RATE / 1000.0).coerceAtLeast(1.0)
        var phase = 0.0
        for (i in 0 until count) {
            val outIdx = startIdx + i
            if (outIdx >= target.size) break
            val tNorm = i.toDouble() / count.toDouble()
            // Exponential pitch glide feels much more natural/bubbly than linear
            val freq = startHz * (endHz / startHz).pow(tNorm)
            phase += TWO_PI * freq / SAMPLE_RATE
            val attack = (i / attackSamples).coerceAtMost(1.0)
            val tailFade = if (tNorm > 0.85) ((1.0 - tNorm) / 0.15).coerceIn(0.0, 1.0) else 1.0
            val env = attack * exp(-decayRate * tNorm) * tailFade
            val sample = sin(phase) + harmonic2 * sin(2.0 * phase)
            target[outIdx] += sample * env * gain
        }
    }

    private fun mixTone(
        target: DoubleArray,
        startMs: Int,
        durationMs: Int,
        freqHz: Double,
        gain: Double,
        attackMs: Double,
        decayRate: Double
    ) {
        val startIdx = msToSamples(startMs)
        val count = msToSamples(durationMs)
        val attackSamples = (attackMs * SAMPLE_RATE / 1000.0).coerceAtLeast(1.0)
        val phaseStep = TWO_PI * freqHz / SAMPLE_RATE
        var phase = 0.0
        for (i in 0 until count) {
            val outIdx = startIdx + i
            if (outIdx >= target.size) break
            val tNorm = i.toDouble() / count.toDouble()
            phase += phaseStep
            val attack = (i / attackSamples).coerceAtMost(1.0)
            val tailFade = if (tNorm > 0.90) ((1.0 - tNorm) / 0.10).coerceIn(0.0, 1.0) else 1.0
            val env = attack * exp(-decayRate * tNorm) * tailFade
            target[outIdx] += sin(phase) * env * gain
        }
    }

    private fun finalizePcm(buffer: DoubleArray): ShortArray {
        val out = ShortArray(buffer.size)
        for (i in buffer.indices) {
            // Soft saturation prevents harsh digital clipping while keeping punch
            val soft = tanh(buffer[i])
            out[i] = (soft * Short.MAX_VALUE * 0.92).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun msToSamples(ms: Int): Int = ((ms.toLong() * SAMPLE_RATE) / 1000L).toInt().coerceAtLeast(1)
}
