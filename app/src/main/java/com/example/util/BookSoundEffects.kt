package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object BookSoundEffects {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var ambientJob: Job? = null

  fun playPageTurnSound() {
    scope.launch {
      runCatching {
        val sampleRate = 22050
        val durationMs = 150
        val numSamples = sampleRate * durationMs / 1000
        val pcm = ShortArray(numSamples)
        val rng = Random(System.nanoTime())
        var prev = 0f
        for (i in 0 until numSamples) {
          val t = i.toFloat() / numSamples
          val env = sin(t * PI).toFloat() * exp(-t * 2.1f)
          val white = rng.nextFloat() * 2f - 1f
          // Warm low-pass filtered paper brush
          val filtered = prev * 0.72f + white * 0.28f
          prev = filtered
          pcm[i] = (filtered * env * 5200f).toInt().coerceIn(-32767, 32767).toShort()
        }
        playPcmOneShot(sampleRate, pcm)
      }
    }
  }

  fun startSlideshowAmbient() {
    if (ambientJob?.isActive == true) return
    ambientJob =
      scope.launch {
        val chords =
          listOf(
            floatArrayOf(261.63f, 329.63f, 392.00f), // Cmaj
            floatArrayOf(220.00f, 261.63f, 329.63f), // Am
            floatArrayOf(174.61f, 220.00f, 261.63f), // Fmaj
            floatArrayOf(196.00f, 246.94f, 293.66f), // Gmaj
          )
        var step = 0
        while (isActive) {
          runCatching {
            val chord = chords[step % chords.size]
            step++
            val sampleRate = 16000
            val numSamples = sampleRate * 2 // 2s gentle pad
            val pcm = ShortArray(numSamples)
            for (i in 0 until numSamples) {
              val t = i.toFloat() / sampleRate
              val norm = i.toFloat() / numSamples
              val env = sin(norm * PI).toFloat()
              var mix = 0f
              for (freq in chord) {
                mix += sin(2.0 * PI * freq * t).toFloat()
              }
              pcm[i] = ((mix / chord.size) * env * 2200f).toInt().coerceIn(-32767, 32767).toShort()
            }
            playPcmOneShot(sampleRate, pcm)
          }
          delay(2100)
        }
      }
  }

  fun stopSlideshowAmbient() {
    ambientJob?.cancel()
    ambientJob = null
  }

  private fun playPcmOneShot(sampleRate: Int, pcm: ShortArray) {
    val minBuf = AudioTrack.getMinBufferSize(
      sampleRate,
      AudioFormat.CHANNEL_OUT_MONO,
      AudioFormat.ENCODING_PCM_16BIT,
    ).coerceAtLeast(pcm.size * 2)
    val track =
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
        .setBufferSizeInBytes(minBuf)
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()

    track.write(pcm, 0, pcm.size)
    track.play()
    Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
    runCatching {
      track.stop()
      track.release()
    }
  }
}
