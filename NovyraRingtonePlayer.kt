package com.example.novyra

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Оригинальная синтезированная мелодия входящего вызова NOVYRA.
 * Не использует мелодии или звуки из памяти телефона.
 */
class NovyraRingtonePlayer {

    @Volatile
    private var running = false

    @Volatile
    private var audioTrack: AudioTrack? = null

    private var worker: Thread? = null

    @Synchronized
    fun start() {
        if (running) return
        running = true

        worker = Thread({
            var track: AudioTrack? = null
            try {
                val samples = createMelody()
                if (!running) return@Thread

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(samples.size * 2)
                    .build()

                audioTrack = track
                val written = track.write(samples, 0, samples.size)
                if (written > 0 && running) {
                    track.setLoopPoints(0, written, -1)
                    track.setVolume(AudioTrack.getMaxVolume())
                    track.play()
                }
            } catch (_: Exception) {
                // Если устройство не поддерживает воспроизведение, звонок всё равно продолжится.
                try {
                    track?.release()
                } catch (_: Exception) {
                }
                audioTrack = null
            }
        }, "NOVYRA-Ringtone").apply {
            isDaemon = true
            start()
        }
    }

    @Synchronized
    fun stop() {
        running = false
        val player = audioTrack
        audioTrack = null

        try {
            player?.pause()
            player?.flush()
            player?.stop()
        } catch (_: Exception) {
        }

        try {
            player?.release()
        } catch (_: Exception) {
        }

        worker?.interrupt()
        worker = null
    }

    private fun createMelody(): ShortArray {
        val notes = listOf(
            Note(659.25, 0.19), // E5
            Note(783.99, 0.19), // G5
            Note(987.77, 0.24), // B5
            Note(1318.51, 0.34), // E6
            Note(1174.66, 0.18), // D6
            Note(987.77, 0.18), // B5
            Note(783.99, 0.28), // G5
            Note(1046.50, 0.19), // C6
            Note(1318.51, 0.19), // E6
            Note(1567.98, 0.32), // G6
            Note(1318.51, 0.19), // E6
            Note(1174.66, 0.19), // D6
            Note(987.77, 0.28), // B5
            Note(783.99, 0.38)  // G5
        )

        val gap = 0.025
        val totalSeconds = notes.sumOf { it.duration + gap } + 0.22
        val output = ShortArray((totalSeconds * SAMPLE_RATE).toInt())
        var cursor = 0

        notes.forEachIndexed { index, note ->
            val count = (note.duration * SAMPLE_RATE).toInt()
            val nextFrequency = notes.getOrNull(index + 1)?.frequency ?: note.frequency
            val chordFrequency = when (index % 4) {
                0 -> note.frequency / 2.0
                1 -> note.frequency * 1.25
                2 -> note.frequency / 2.0
                else -> note.frequency * 1.5
            }

            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count
                val attack = (progress / 0.10).coerceIn(0.0, 1.0)
                val decay = exp(-3.2 * progress)
                val release = ((1.0 - progress) / 0.12).coerceIn(0.0, 1.0)
                val envelope = attack * decay * release

                // Мягкий переход высоты тона придаёт мелодии электронный характер.
                val frequency = note.frequency +
                    (nextFrequency - note.frequency) * progress * 0.035

                val bell = sin(2.0 * PI * frequency * t) * 0.58 +
                    sin(2.0 * PI * frequency * 2.01 * t) * 0.22 +
                    sin(2.0 * PI * frequency * 3.97 * t) * 0.10

                val warmLayer = sin(2.0 * PI * chordFrequency * t) * 0.17
                val bassPulse = sin(2.0 * PI * 110.0 * t) *
                    (0.035 * (1.0 - progress))

                val value = ((bell + warmLayer + bassPulse) * envelope * 0.72)
                    .coerceIn(-1.0, 1.0)
                output[cursor++] = (value * Short.MAX_VALUE).toInt().toShort()
            }

            val silence = (gap * SAMPLE_RATE).toInt()
            cursor += silence
        }

        return if (cursor == output.size) output else output.copyOf(cursor.coerceAtMost(output.size))
    }

    private data class Note(
        val frequency: Double,
        val duration: Double
    )

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
