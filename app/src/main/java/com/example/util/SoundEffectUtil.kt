package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight synthesized musical chime player for Mama Diba Laundry.
 * Generates pleasant warm bell/chime PCM waveforms in memory (zero external audio files needed)
 * so every cashier moment has its own distinct, gentle sound.
 */
object SoundEffectUtil {
    private const val PREFS_NAME = "mama_diba_ui_prefs"
    private const val KEY_SOUND_ENABLED = "sound_effects_enabled"
    private const val SAMPLE_RATE = 22_050

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun isSoundEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_SOUND_ENABLED, true)

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    /** Pemasukan / Lunas: sparkling bright coin chime ("ting-ting!") */
    fun playPaymentIn(context: Context, force: Boolean = false) {
        if (!force && !isSoundEnabled(context)) return
        playNotes(
            listOf(
                Note(freqHz = 1318.5, startMs = 0, durationMs = 170, volume = 0.36),  // E6
                Note(freqHz = 1975.5, startMs = 95, durationMs = 340, volume = 0.32), // B6
            )
        )
    }

    /** Simpan Pesanan Baru: cheerful rising triad arpeggio */
    fun playOrderSaved(context: Context, force: Boolean = false) {
        if (!force && !isSoundEnabled(context)) return
        playNotes(
            listOf(
                Note(freqHz = 523.25, startMs = 0, durationMs = 150, volume = 0.30),   // C5
                Note(freqHz = 659.25, startMs = 75, durationMs = 160, volume = 0.30),  // E5
                Note(freqHz = 783.99, startMs = 150, durationMs = 260, volume = 0.32), // G5
            )
        )
    }

    /** Pesanan Selesai: warm triumphant "ding-dong" chime */
    fun playOrderCompleted(context: Context, force: Boolean = false) {
        if (!force && !isSoundEnabled(context)) return
        playNotes(
            listOf(
                Note(freqHz = 783.99, startMs = 0, durationMs = 200, volume = 0.32),   // G5
                Note(freqHz = 1046.50, startMs = 140, durationMs = 360, volume = 0.34), // C6
            )
        )
    }

    /** Simpan Pengeluaran: soft gentle muted two-note pluck */
    fun playExpenseSaved(context: Context, force: Boolean = false) {
        if (!force && !isSoundEnabled(context)) return
        playNotes(
            listOf(
                Note(freqHz = 587.33, startMs = 0, durationMs = 140, volume = 0.25),  // D5
                Note(freqHz = 440.00, startMs = 90, durationMs = 240, volume = 0.24), // A4
            )
        )
    }

    /** Simpan Pengaturan / Pelanggan: subtle crisp soft chime */
    fun playSettingsSaved(context: Context, force: Boolean = false) {
        if (!force && !isSoundEnabled(context)) return
        playNotes(
            listOf(
                Note(freqHz = 880.00, startMs = 0, durationMs = 160, volume = 0.24),  // A5
                Note(freqHz = 1174.66, startMs = 65, durationMs = 220, volume = 0.20), // D6
            )
        )
    }

    private data class Note(
        val freqHz: Double,
        val startMs: Int,
        val durationMs: Int,
        val volume: Double,
    )

    private fun playNotes(notes: List<Note>) {
        scope.launch {
            try {
                val totalMs = notes.maxOf { it.startMs + it.durationMs } + 40
                val totalSamples = (SAMPLE_RATE * totalMs) / 1000
                val mix = DoubleArray(totalSamples)

                for (n in notes) {
                    val startIdx = (SAMPLE_RATE * n.startMs) / 1000
                    val durSamples = (SAMPLE_RATE * n.durationMs) / 1000
                    for (i in 0 until durSamples) {
                        val idx = startIdx + i
                        if (idx >= totalSamples) break
                        val t = i.toDouble() / SAMPLE_RATE
                        val progress = i.toDouble() / durSamples.toDouble()
                        // Smooth attack + exponential bell decay
                        val attack = (i.toDouble() / (SAMPLE_RATE * 0.008)).coerceAtMost(1.0)
                        val decay = exp(-4.8 * progress)
                        val fundamental = sin(2.0 * PI * n.freqHz * t)
                        val harmonic = 0.22 * sin(2.0 * PI * (n.freqHz * 2.0) * t)
                        mix[idx] += (fundamental + harmonic) * n.volume * attack * decay
                    }
                }

                val pcm = ShortArray(totalSamples) { i ->
                    (mix[i].coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((totalMs + 120).toLong())
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Gracefully ignore audio errors on headless/muted environments
            }
        }
    }
}
