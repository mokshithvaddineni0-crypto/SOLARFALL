package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.data.WeaponCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural stereo PCM synthesizer providing crisp, zero-dependency 3D positional
 * game audio: distinct gunshots per weapon class, reload clicks, hit confirmation ticks,
 * headshot chimes, footsteps, explosions, abilities, zombie cues, and victory fanfare.
 */
class BattleverseAudio {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile var sfxVolume: Float = 0.8f
    @Volatile var enabled: Boolean = true

    fun playWeaponShot(category: WeaponCategory, pan: Float = 0f, distanceAtten: Float = 1f) {
        if (!enabled || sfxVolume <= 0.01f) return
        val gain = (sfxVolume * distanceAtten).coerceIn(0f, 1f)
        if (gain < 0.03f) return
        val (durationSec, baseFreq, decay, noiseAmt) = when (category) {
            WeaponCategory.SNIPER -> Quad(0.32f, 140f, 8.5f, 0.9f)
            WeaponCategory.SHOTGUN -> Quad(0.24f, 95f, 11f, 0.95f)
            WeaponCategory.LMG -> Quad(0.14f, 130f, 16f, 0.8f)
            WeaponCategory.ASSAULT_RIFLE -> Quad(0.12f, 165f, 18f, 0.78f)
            WeaponCategory.SMG -> Quad(0.08f, 220f, 24f, 0.65f)
            WeaponCategory.PISTOL -> Quad(0.10f, 250f, 22f, 0.68f)
            WeaponCategory.MELEE -> Quad(0.12f, 340f, 16f, 0.35f)
        }
        playSynth(durationSec, pan, gain) { t, _ ->
            val env = exp(-t * decay)
            val pitchDrop = baseFreq * (1f + 2.2f * exp(-t * 36f))
            val body = sin(2.0 * PI * pitchDrop * t).toFloat()
            val crack = (Random.nextFloat() * 2f - 1f) * noiseAmt * exp(-t * decay * 1.4f)
            (body * 0.6f + crack * 0.65f) * env
        }
    }

    fun playHitMarker(headshot: Boolean) {
        if (!enabled || sfxVolume <= 0.01f) return
        val freq = if (headshot) 1320f else 820f
        val dur = if (headshot) 0.14f else 0.06f
        playSynth(dur, 0f, sfxVolume * 0.65f) { t, _ ->
            val env = exp(-t * if (headshot) 18f else 42f)
            val tone = sin(2.0 * PI * freq * t).toFloat()
            val harm = if (headshot) sin(2.0 * PI * (freq * 1.5f) * t).toFloat() * 0.5f else 0f
            (tone + harm) * env * 0.7f
        }
    }

    fun playReload() {
        if (!enabled || sfxVolume <= 0.01f) return
        playSynth(0.22f, 0.25f, sfxVolume * 0.45f) { t, _ ->
            val c1 = if (t < 0.05f) exp(-t * 70f) * sin(2.0 * PI * 980.0 * t).toFloat() else 0f
            val c2 = if (t in 0.12f..0.18f) exp(-(t - 0.12f) * 60f) * sin(2.0 * PI * 1450.0 * t).toFloat() else 0f
            (c1 + c2) * 0.75f
        }
    }

    fun playFootstep(sprint: Boolean) {
        if (!enabled || sfxVolume <= 0.01f) return
        playSynth(0.065f, 0f, sfxVolume * if (sprint) 0.22f else 0.14f) { t, _ ->
            val env = exp(-t * 48f)
            val thud = sin(2.0 * PI * (if (sprint) 105f else 85f) * t).toFloat()
            val grit = (Random.nextFloat() * 2f - 1f) * 0.35f
            (thud * 0.65f + grit) * env
        }
    }

    fun playAbility() {
        if (!enabled || sfxVolume <= 0.01f) return
        playSynth(0.32f, 0f, sfxVolume * 0.65f) { t, _ ->
            val freq = 260f + t * 1400f
            val env = (1f - t / 0.32f).coerceIn(0f, 1f)
            (sin(2.0 * PI * freq * t).toFloat() * 0.6f + sin(2.0 * PI * freq * 0.5f * t).toFloat() * 0.4f) * env
        }
    }

    fun playExplosion(pan: Float = 0f, atten: Float = 1f) {
        if (!enabled || sfxVolume <= 0.01f) return
        playSynth(0.45f, pan, (sfxVolume * atten).coerceIn(0f, 1f)) { t, _ ->
            val env = exp(-t * 5.2f)
            val sub = sin(2.0 * PI * (55f * (1f + exp(-t * 14f))) * t).toFloat()
            val roar = (Random.nextFloat() * 2f - 1f) * 0.85f
            (sub * 0.6f + roar * 0.65f) * env
        }
    }

    fun playMatchOutcome(victory: Boolean) {
        if (!enabled || sfxVolume <= 0.01f) return
        val notes = if (victory) floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f) else floatArrayOf(329.6f, 293.66f, 246.94f)
        playSynth(0.75f, 0f, sfxVolume * 0.6f) { t, dur ->
            val idx = ((t / dur) * notes.size).toInt().coerceIn(0, notes.lastIndex)
            val localT = (t % (dur / notes.size))
            val env = exp(-localT * 6f) * (1f - t / dur * 0.35f)
            sin(2.0 * PI * notes[idx] * t).toFloat() * env * 0.65f
        }
    }

    private fun playSynth(
        durationSec: Float,
        pan: Float,
        gain: Float,
        sampleFn: (t: Float, dur: Float) -> Float
    ) {
        scope.launch {
            runCatching {
                val frameCount = (sampleRate * durationSec).toInt().coerceAtLeast(128)
                val pcm = ShortArray(frameCount * 2)
                val leftGain = (((1f - pan).coerceIn(0f, 2f)) * 0.5f * gain).coerceIn(0f, 1f)
                val rightGain = (((1f + pan).coerceIn(0f, 2f)) * 0.5f * gain).coerceIn(0f, 1f)
                for (i in 0 until frameCount) {
                    val t = i.toFloat() / sampleRate
                    val s = sampleFn(t, durationSec).coerceIn(-1f, 1f)
                    pcm[i * 2] = (s * leftGain * Short.MAX_VALUE).toInt().toShort()
                    pcm[i * 2 + 1] = (s * rightGain * Short.MAX_VALUE).toInt().toShort()
                }
                val bufferBytes = pcm.size * 2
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((durationSec * 1000).toLong() + 80L)
                track.stop()
                track.release()
            }
        }
    }

    private data class Quad(val dur: Float, val freq: Float, val decay: Float, val noise: Float)
}
