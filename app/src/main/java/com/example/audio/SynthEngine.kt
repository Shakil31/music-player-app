package com.example.audio

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.*
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SynthEngine {
    private var audioTrack: AudioTrack? = null
    private var playJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    @Volatile
    private var isPlaying = false

    @Volatile
    private var masterVolume = 0.8f

    // EQ factor arrays for preset scaling
    @Volatile
    private var bassBoostFactor = 1.0f
    @Volatile
    private var trebleBoostFactor = 1.0f

    fun start(preset: String) {
        stop()
        isPlaying = true
        playJob = scope.launch {
            runEngine(preset)
        }
    }

    fun stop() {
        isPlaying = false
        playJob?.cancel()
        playJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            Log.e("SynthEngine", "Error stopping audio track", e)
        }
        audioTrack = null
    }

    fun setVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1f)
    }

    fun applyEqualizerPreset(presetName: String) {
        // Simple EQ factor customization based on preset
        when (presetName.lowercase()) {
            "classic" -> {
                bassBoostFactor = 0.9f
                trebleBoostFactor = 1.1f
            }
            "jazz" -> {
                bassBoostFactor = 1.1f
                trebleBoostFactor = 0.9f
            }
            "pop" -> {
                bassBoostFactor = 1.0f
                trebleBoostFactor = 1.2f
            }
            "electronic" -> {
                bassBoostFactor = 1.3f
                trebleBoostFactor = 1.1f
            }
            "synthwave" -> {
                bassBoostFactor = 1.2f
                trebleBoostFactor = 1.3f
            }
            else -> {
                bassBoostFactor = 1.0f
                trebleBoostFactor = 1.0f
            }
        }
    }

    private suspend fun runEngine(preset: String) {
        val sampleRate = 22050
        val channelConfig = AudioFormat.CHANNEL_OUT_STEREO
        val audioFormat = AudioFormat.ENCODING_PCM_16BIT

        val minBufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat)
        val bufferSize = minBufferSize.coerceAtLeast(8192)

        try {
            val track = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                channelConfig,
                audioFormat,
                bufferSize,
                AudioTrack.MODE_STREAM
            )
            audioTrack = track
            track.play()
        } catch (e: Exception) {
            Log.e("SynthEngine", "Failed to initialize AudioTrack", e)
            return
        }

        val framesPerWrite = 1024
        val audioBuffer = ShortArray(framesPerWrite * 2) // Stereo: left, right
        var frameIndex = 0L

        // Chime variables for "Cosmic Zen"
        val pentatonicScale = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 587.33, 659.25, 783.99, 880.00) // C pentatonic
        var chimeFreq = 0.0
        var chimeStartFrame = -1L
        val chimePeriodFrames = (sampleRate * 2.5).toLong() // every 2.5 seconds roughly

        // Lofi chord variables
        // Electric Piano cords: Cmaj7, Am7, Fmaj7, G7
        val chordProgressions = arrayOf(
            doubleArrayOf(130.81, 164.81, 196.00, 246.94), // Cmaj7 (C3, E3, G3, B3)
            doubleArrayOf(110.00, 130.81, 164.81, 196.00), // Am7 (A2, C3, E3, G3)
            doubleArrayOf(87.31, 110.00, 130.81, 164.81),  // Fmaj7 (F2, A2, C3, E3)
            doubleArrayOf(98.00, 123.47, 146.83, 196.00)   // G7 (G2, B3, D3, F3)
        )
        val chordDurationFrames = (sampleRate * 4).toLong() // Each chord lasts 4.0 seconds

        // Vinyl dust simulator
        var popIntensity = 0f

        while (isPlaying) {
            for (i in 0 until framesPerWrite) {
                val t = frameIndex / sampleRate.toDouble()

                var leftVal = 0.0
                var rightVal = 0.0

                when (preset.lowercase()) {
                    "binaural" -> { // "Deep Sleep Frequencies"
                        // Binaural beats: 150 Hz on Left, 154 Hz on Right
                        val leftSine = sin(2.0 * Math.PI * 150.0 * t)
                        val rightSine = sin(2.0 * Math.PI * 154.0 * t)

                        // Soothing low frequency sub-bass
                        val subBass = sin(2.0 * Math.PI * 75.0 * t) * 0.4

                        // Modulated by a slow wave (0.5Hz heartbeat pulse)
                        val pulse = 0.7 + 0.3 * sin(2.0 * Math.PI * 0.5 * t)

                        leftVal = (leftSine + subBass) * pulse * 0.5 * bassBoostFactor
                        rightVal = (rightSine + subBass) * pulse * 0.5 * bassBoostFactor
                    }
                    "ambient" -> { // "Cosmic Zen"
                        // Slow deep ocean pads
                        val wave1 = sin(2.0 * Math.PI * 65.41 * t) * 0.4 // C2
                        val wave2 = sin(2.0 * Math.PI * 98.00 * t) * 0.25 // G2
                        val wave3 = sin(2.0 * Math.PI * 130.81 * t) * 0.15 // C3

                        // Master sweeping LFO filter
                        val filterLfo = 0.6 + 0.4 * sin(2.0 * Math.PI * 0.12 * t)
                        val combinedPad = (wave1 + wave2 + wave3) * filterLfo * bassBoostFactor

                        // Trigger a chime
                        if (frameIndex % chimePeriodFrames == 0L || chimeStartFrame < 0) {
                            val pick = Random.nextInt(pentatonicScale.size)
                            chimeFreq = pentatonicScale[pick]
                            chimeStartFrame = frameIndex
                        }

                        var chimeVal = 0.0
                        if (chimeStartFrame in 0..frameIndex) {
                            val dt = (frameIndex - chimeStartFrame) / sampleRate.toDouble()
                            val decay = exp(-dt * 1.5) // Decay over 1.5 - 2s
                            if (decay > 0.001) {
                                // High chime wave (combination of sine + second harmonic for warmth)
                                chimeVal = (sin(2.0 * Math.PI * chimeFreq * t) +
                                            0.2 * sin(2.0 * Math.PI * chimeFreq * 2.0 * t)) * decay * 0.35 * trebleBoostFactor
                            }
                        }

                        // Wide stereo placement
                        leftVal = combinedPad * 0.5 + chimeVal * 0.7
                        rightVal = combinedPad * 0.5 + chimeVal * 0.3 // Panned slightly left to right
                    }
                    else -> { // "Lofi Focus Pulse" (default: ambient lofi chords)
                        // Progressing jazz chords
                        val chordIdx = ((frameIndex / chordDurationFrames) % chordProgressions.size).toInt()
                        val currentChord = chordProgressions[chordIdx]

                        // Blend chord notes
                        var chordMix = 0.0
                        for (noteFreq in currentChord) {
                            chordMix += sin(2.0 * Math.PI * noteFreq * t)
                        }
                        chordMix *= 0.15

                        // Gentle LFO tremolo (electric keyboard effect)
                        val tremolo = 0.8 + 0.2 * sin(2.0 * Math.PI * 4.0 * t) // 4 Hz tremolo
                        val polySynth = chordMix * tremolo * bassBoostFactor

                        // Vinyl static crackle pops simulation
                        if (Random.nextFloat() < 0.0003f) {
                            popIntensity = 0.4f + Random.nextFloat() * 0.4f
                        } else {
                            popIntensity *= 0.96f // decay pop quickly
                        }

                        var crackleNoise = (Random.nextFloat() * 2f - 1f) * 0.02f // continuous static hiss
                        if (popIntensity > 0.01f) {
                            crackleNoise += (Random.nextFloat() * 2f - 1f) * popIntensity
                        }
                        crackleNoise *= trebleBoostFactor

                        leftVal = polySynth * 0.6 + crackleNoise * 0.25
                        rightVal = polySynth * 0.6 - crackleNoise * 0.25
                    }
                }

                // Master volume mapping & clip safety
                val finalLeft = (leftVal * masterVolume).coerceIn(-1.0, 1.0)
                val finalRight = (rightVal * masterVolume).coerceIn(-1.0, 1.0)

                // Write to 16-bit PCM buffer
                audioBuffer[i * 2] = (finalLeft * 32767).toInt().toShort()
                audioBuffer[i * 2 + 1] = (finalRight * 32767).toInt().toShort()

                frameIndex++
            }

            // Write chunk to audio track
            val trackRef = audioTrack
            if (trackRef != null && isPlaying) {
                try {
                    trackRef.write(audioBuffer, 0, audioBuffer.size)
                } catch (e: Exception) {
                    Log.e("SynthEngine", "Error writing to AudioTrack", e)
                    break
                }
            } else {
                break
            }

            yield() // Non-blocking context switch
        }
    }
}
