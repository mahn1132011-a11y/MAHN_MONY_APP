package com.mahn.mony.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

@Singleton
class SoundEffectManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var isSoundEnabled: Boolean = true
    @Volatile var volumeLevel: Float = 0.65f

    fun updateSettings(enabled: Boolean, volume: Float) {
        isSoundEnabled = enabled
        volumeLevel = volume.coerceIn(0f, 1f)
    }

    fun playStartupChime() {
        if (!isSoundEnabled || volumeLevel <= 0.01f || isSystemRingerMuted()) return
        scope.launch { playHarmonicSequence(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), 240, 1.6f) }
    }

    fun playSuccessChime() {
        if (!isSoundEnabled || volumeLevel <= 0.01f || isSystemRingerMuted()) return
        scope.launch { playHarmonicSequence(doubleArrayOf(587.33, 880.0), 140, 2.0f) }
    }

    fun playErrorTone() {
        if (!isSoundEnabled || volumeLevel <= 0.01f || isSystemRingerMuted()) return
        scope.launch { playHarmonicSequence(doubleArrayOf(311.13, 246.94), 150, 2.5f) }
    }

    private fun isSystemRingerMuted(): Boolean {
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.ringerMode == AudioManager.RINGER_MODE_SILENT
        } catch (_: Exception) { false }
    }

    private fun playHarmonicSequence(frequenciesHz: DoubleArray, noteDurationMs: Int, overlapDecay: Float) {
        var track: AudioTrack? = null
        try {
            val sampleRate = 44_100
            val samplesPerNote = (sampleRate * noteDurationMs) / 1000
            val pcmBuffer = ShortArray(samplesPerNote * frequenciesHz.size)
            val masterGain = 0.25f * volumeLevel.coerceIn(0f, 1f)

            frequenciesHz.forEachIndexed { noteIndex, freq ->
                val offset = noteIndex * samplesPerNote
                for (i in 0 until samplesPerNote) {
                    val t = i.toDouble() / sampleRate
                    val progress = i.toFloat() / samplesPerNote
                    val envelope = sin(PI * progress).toFloat() * exp(-overlapDecay * progress)
                    val wave = sin(2.0 * PI * freq * t) * 0.75 + sin(2.0 * PI * (freq * 2.0) * t) * 0.20
                    pcmBuffer[offset + i] = (wave * envelope * masterGain * Short.MAX_VALUE)
                        .toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcmBuffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcmBuffer, 0, pcmBuffer.size)
            track.play()
            Thread.sleep((noteDurationMs * frequenciesHz.size + 120).toLong())
        } catch (_: Throwable) {
        } finally {
            try { track?.stop(); track?.release() } catch (_: Throwable) {}
        }
    }
}
