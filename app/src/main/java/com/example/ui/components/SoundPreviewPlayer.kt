package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Plays real external Spotify preview MP3 URLs or local device audio URIs via MediaPlayer,
 * with seamless AudioTrack synth fallback when no direct stream preview URL is available.
 */
class SoundPreviewPlayer {
    private val lock = Any()
    private var playbackGeneration = 0L
    private var playbackJob: Job? = null
    private var track: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    fun start(
        scope: CoroutineScope,
        seedKey: String,
        audioUrl: String = "",
        context: Context? = null,
        onFinished: () -> Unit = {}
    ) {
        val generation: Long
        synchronized(lock) {
            stopLocked()
            playbackGeneration += 1L
            generation = playbackGeneration
        }
        val trimmedUrl = audioUrl.trim()
        if (trimmedUrl.startsWith("http://") || trimmedUrl.startsWith("https://") ||
            (trimmedUrl.startsWith("content://") && context != null)
        ) {
            val startedMedia = runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    if (trimmedUrl.startsWith("content://") && context != null) {
                        setDataSource(context, Uri.parse(trimmedUrl))
                    } else {
                        setDataSource(trimmedUrl)
                    }
                    setOnPreparedListener { mp ->
                        val active = synchronized(lock) { generation == playbackGeneration && mediaPlayer === mp }
                        if (active) {
                            runCatching { mp.start() }
                        }
                    }
                    setOnCompletionListener {
                        stop()
                        onFinished()
                    }
                    setOnErrorListener { _, _, _ ->
                        stop()
                        startSynthFallback(scope, seedKey, generation)
                        true
                    }
                    prepareAsync()
                }
                synchronized(lock) {
                    if (generation == playbackGeneration) {
                        mediaPlayer = player
                    } else {
                        runCatching { player.release() }
                        return
                    }
                }
                true
            }.getOrDefault(false)
            if (startedMedia) return
        }
        startSynthFallback(scope, seedKey, generation)
    }

    private fun startSynthFallback(
        scope: CoroutineScope,
        seedKey: String,
        generation: Long = synchronized(lock) { playbackGeneration }
    ) {
        val sampleRate = 22050
        val freqs = chordFrequenciesForSeed(seedKey)
        val job = scope.launch(Dispatchers.Default) {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val audioTrack = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            synchronized(lock) {
                if (!isActive || generation != playbackGeneration) {
                    runCatching { audioTrack.release() }
                    return@launch
                }
                track = audioTrack
                runCatching { audioTrack.play() }
            }

            val chunk = ShortArray(1024)
            var sampleIndex = 0L
            while (isActive) {
                val bar = ((sampleIndex / (sampleRate * 2)) % freqs.size).toInt()
                val f1 = freqs[bar]
                val f2 = f1 * 1.25
                for (i in chunk.indices) {
                    val t = (sampleIndex + i).toDouble() / sampleRate
                    val env = 0.5 + 0.5 * sin(2.0 * PI * 0.5 * t)
                    val wave = (sin(2.0 * PI * f1 * t) * 0.55 + sin(2.0 * PI * f2 * t) * 0.35) * env
                    chunk[i] = (wave * 3200.0).toInt().toShort()
                }
                sampleIndex += chunk.size
                val written = synchronized(lock) {
                    if (generation != playbackGeneration || track !== audioTrack) {
                        -1
                    } else {
                        runCatching { audioTrack.write(chunk, 0, chunk.size) }.getOrDefault(-1)
                    }
                }
                if (written < 0) break
            }
        }
        synchronized(lock) {
            if (generation == playbackGeneration) {
                playbackJob = job
            } else {
                job.cancel()
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            playbackGeneration += 1L
            stopLocked()
        }
    }

    private fun stopLocked() {
        playbackJob?.cancel()
        playbackJob = null

        val currentPlayer = mediaPlayer
        mediaPlayer = null
        if (currentPlayer != null) {
            runCatching { currentPlayer.setOnPreparedListener(null) }
            runCatching { currentPlayer.setOnCompletionListener(null) }
            runCatching { currentPlayer.setOnErrorListener(null) }
            runCatching {
                if (currentPlayer.isPlaying) {
                    currentPlayer.stop()
                }
            }
            runCatching { currentPlayer.reset() }
            runCatching { currentPlayer.release() }
        }

        val currentTrack = track
        track = null
        if (currentTrack != null) {
            runCatching {
                if (currentTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    currentTrack.pause()
                    currentTrack.flush()
                }
                currentTrack.release()
            }
        }
    }

    private fun chordFrequenciesForSeed(seed: String): List<Double> {
        val hash = seed.hashCode()
        return when ((hash and 0x7fffffff) % 3) {
            0 -> listOf(220.0, 261.63, 293.66, 246.94)
            1 -> listOf(196.0, 246.94, 293.66, 220.0)
            else -> listOf(261.63, 329.63, 392.0, 349.23)
        }
    }
}
