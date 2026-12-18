package com.suhaas.taskmaster.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf
import com.suhaas.taskmaster.data.preferences.AppPreferencesRepository
import com.suhaas.taskmaster.domain.model.CompletionSoundStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

interface FeedbackManager {
    fun playCue(cue: SoundCue)
    fun previewCompletionSound(style: CompletionSoundStyle)
    fun performLightTickHaptic()
}

object NoOpFeedbackManager : FeedbackManager {
    override fun playCue(cue: SoundCue) = Unit
    override fun previewCompletionSound(style: CompletionSoundStyle) = Unit
    override fun performLightTickHaptic() = Unit
}

val LocalFeedbackManager = staticCompositionLocalOf<FeedbackManager> { NoOpFeedbackManager }

/**
 * Plays zero-asset synthesized PCM audio cues via [AudioTrack] and paired [VibrationEffect] haptics,
 * strictly respecting the device's Silent / Vibrate ringer mode and user preferences.
 */
@Singleton
class AndroidFeedbackManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: AppPreferencesRepository
) : FeedbackManager {

    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()

    private val audioManager: AudioManager?
        get() = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val vibrator: Vibrator?
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    override fun playCue(cue: SoundCue) {
        val prefs = preferencesRepository.preferences.value
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        // Haptics run in Normal and Vibrate modes, never in Silent mode.
        if (prefs.hapticsEnabled && ringerMode != AudioManager.RINGER_MODE_SILENT) {
            triggerHapticForCue(cue)
        }

        // Synthesized audio runs only in Normal ringer mode and when sound isn't Off.
        if (prefs.completionSoundStyle != CompletionSoundStyle.OFF &&
            ringerMode == AudioManager.RINGER_MODE_NORMAL
        ) {
            val cacheKey = if (cue == SoundCue.TASK_COMPLETE) {
                "complete_${prefs.completionSoundStyle.name}"
            } else {
                "cue_${cue.name}"
            }
            val style = prefs.completionSoundStyle
            audioScope.launch {
                val pcm = pcmCache.getOrPut(cacheKey) {
                    PcmSoundSynthesizer.synthesizeCue(cue, style)
                }
                playPcm(pcm)
            }
        }
    }

    override fun previewCompletionSound(style: CompletionSoundStyle) {
        val prefs = preferencesRepository.preferences.value
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (prefs.hapticsEnabled && ringerMode != AudioManager.RINGER_MODE_SILENT) {
            triggerHapticForCue(SoundCue.TASK_COMPLETE)
        }
        if (style == CompletionSoundStyle.OFF || ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val cacheKey = "complete_${style.name}"
        audioScope.launch {
            val pcm = pcmCache.getOrPut(cacheKey) {
                PcmSoundSynthesizer.synthesizeCompletion(style)
            }
            playPcm(pcm)
        }
    }

    override fun performLightTickHaptic() {
        val prefs = preferencesRepository.preferences.value
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        if (prefs.hapticsEnabled && ringerMode != AudioManager.RINGER_MODE_SILENT) {
            triggerHapticForCue(SoundCue.SUBTASK_TICK)
        }
    }

    private fun triggerHapticForCue(cue: SoundCue) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val effect = when (cue) {
            SoundCue.TASK_COMPLETE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                } else {
                    VibrationEffect.createOneShot(16L, 175)
                }
            }
            SoundCue.SUBTASK_TICK, SoundCue.TASK_SAVED -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                } else {
                    VibrationEffect.createOneShot(10L, 110)
                }
            }
            SoundCue.ALL_TODAY_DONE -> {
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 18L, 70L, 28L),
                    intArrayOf(0, 140, 0, 210),
                    -1
                )
            }
            SoundCue.POMODORO_COMPLETE -> {
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 35L, 90L, 45L, 90L, 35L),
                    intArrayOf(0, 160, 0, 210, 0, 140),
                    -1
                )
            }
            SoundCue.SWIPE_DELETE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                } else {
                    VibrationEffect.createOneShot(22L, 210)
                }
            }
            SoundCue.DRAG_PICKUP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                } else {
                    VibrationEffect.createOneShot(18L, 180)
                }
            }
        }
        runCatching { vib.vibrate(effect) }
    }

    private suspend fun playPcm(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        val sampleRate = PcmSoundSynthesizer.SAMPLE_RATE
        // Append an 80ms silence tail so AudioFlinger drains the full envelope before stopping
        val tailSamples = (sampleRate * 80L / 1000L).toInt()
        val padded = ShortArray(pcm.size + tailSamples)
        pcm.copyInto(padded)

        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val bufferBytes = maxOf(minBuf, padded.size * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.onFailure { err ->
            Log.w(TAG, "Failed to create AudioTrack", err)
        }.getOrNull() ?: return

        try {
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                Log.w(TAG, "AudioTrack not initialized: state=${track.state}")
                return
            }
            track.play()
            val written = track.write(padded, 0, padded.size, AudioTrack.WRITE_BLOCKING)
            if (written <= 0) {
                Log.w(TAG, "AudioTrack write returned $written")
                return
            }

            // Wait until AudioFlinger actually plays past the audible frames (handles standby wakeup latency)
            val expectedDurationMs = (padded.size.toLong() * 1000L) / sampleRate
            val deadlineMs = System.currentTimeMillis() + expectedDurationMs + 700L
            while (System.currentTimeMillis() < deadlineMs) {
                val head = runCatching { track.playbackHeadPosition }.getOrDefault(padded.size)
                if (head >= pcm.size) break
                delay(15L)
            }
            // Small drain cushion so the final frames clear the HAL buffer cleanly
            delay(50L)
        } catch (err: Throwable) {
            Log.w(TAG, "AudioTrack playback interrupted", err)
        } finally {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        }
    }

    companion object {
        private const val TAG = "FeedbackManager"
    }
}
