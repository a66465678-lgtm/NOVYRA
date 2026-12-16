package com.example.novyra

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.content.Context
import android.net.Uri
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Воспроизводит выбранную пользователем мелодию входящего вызова.
 * Если своя мелодия не выбрана, использует встроенную мелодию NOVYRA.
 */
class NovyraRingtonePlayer(
    private val context: Context,
    private val customRingtoneUri: Uri? = null
) {

    @Volatile
    private var running = false

    @Volatile
    private var audioTrack: AudioTrack? = null

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    private var worker: Thread? = null

    @Synchronized
    fun start() {
        if (running) return
        running = true

        worker = Thread({
            var track: AudioTrack? = null
            try {
                if (customRingtoneUri != null) {
                    val player = MediaPlayer()
                    mediaPlayer = player
                    player.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    player.isLooping = true
                    player.setDataSource(context, customRingtoneUri)
                    player.prepare()
                    if (running) {
                        player.setVolume(1.0f, 1.0f)
                        player.start()
                    } else {
                        player.release()
                        mediaPlayer = null
                    }
                    return@Thread
                }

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
                try {
                    mediaPlayer?.release()
                } catch (_: Exception) {
                }
                mediaPlayer = null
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
        val customPlayer = mediaPlayer
        mediaPlayer = null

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

        try {
            customPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            customPlayer?.release()
        } catch (_: Exception) {
        }

        worker?.interrupt()
        worker = null
    }

    private fun createMelody(): ShortArray {
        // Спокойная оригинальная мелодия NOVYRA в мягком фортепианном стиле.
        // Более низкие ноты, плавные атака и затухание, без резких басовых ударов.
        val notes = listOf(
            Note(329.63, 0.46), // E4
            Note(392.00, 0.46), // G4
            Note(523.25, 0.62), // C5
            Note(392.00, 0.48), // G4
            Note(293.66, 0.46), // D4
            Note(392.00, 0.46), // G4
            Note(493.88, 0.62), // B4
            Note(392.00, 0.50), // G4
            Note(329.63, 0.46), // E4
            Note(440.00, 0.46), // A4
            Note(523.25, 0.62), // C5
            Note(440.00, 0.50), // A4
            Note(392.00, 0.46), // G4
            Note(329.63, 0.46), // E4
            Note(293.66, 0.50), // D4
            Note(261.63, 0.82)  // C4
        )

        val gap = 0.055
        val totalSeconds = notes.sumOf { it.duration + gap } + 0.65
        val output = ShortArray((totalSeconds * SAMPLE_RATE).toInt())
        var cursor = 0

        notes.forEach { note ->
            val count = (note.duration * SAMPLE_RATE).toInt()

            for (i in 0 until count) {
                val t = i.toDouble() / SAMPLE_RATE
                val progress = i.toDouble() / count

                // Мягкое начало и естественное затухание, напоминающее тихую клавишу пианино.
                val attack = (progress / 0.09).coerceIn(0.0, 1.0)
                val decay = exp(-2.0 * progress)
                val release = ((1.0 - progress) / 0.18).coerceIn(0.0, 1.0)
                val envelope = attack * decay * release

                val fundamental = sin(2.0 * PI * note.frequency * t) * 0.72
                val secondHarmonic = sin(2.0 * PI * note.frequency * 2.0 * t) * 0.18
                val thirdHarmonic = sin(2.0 * PI * note.frequency * 3.0 * t) * 0.055
                val softBody = sin(2.0 * PI * (note.frequency / 2.0) * t) * 0.08

                val value = ((fundamental + secondHarmonic + thirdHarmonic + softBody)
                    * envelope * 0.52).coerceIn(-1.0, 1.0)

                output[cursor++] = (value * Short.MAX_VALUE).toInt().toShort()
            }

            cursor += (gap * SAMPLE_RATE).toInt()
        }

        return output
    }

    private data class Note(
        val frequency: Double,
        val duration: Double
    )

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
