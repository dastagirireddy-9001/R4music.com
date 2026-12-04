package com.example.audio

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.example.model.AudioEnhancerSettings
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

private const val TAG = "AudioEnhancerEngine"

/**
 * Balanced Mastering DSP Chain attached to MediaPlayer audioSessionId:
 *   1. Highpass 30Hz (rumble cleanup)
 *   2. Bass Low Shelf 80Hz (+4dB Balanced / +2dB Vocal Focus / +6dB Bass Focus)
 *   3. Mud Remove Peaking 220Hz (-3dB)
 *   4. Vocals Peaking 2.5kHz Q=1.0 (+5dB Balanced / +7dB Vocal Focus / +4dB Bass Focus)
 *   5. Instruments Peaking 5kHz (+3dB)
 *   6. Air High Shelf 10kHz (+2dB)
 *   7. Compressor: threshold -16dB, ratio 3:1, attack 3ms (0.003s), release 250ms (0.25s)
 *   8. Stereo Widener (Virtualizer stage for wide instruments + centered vocals)
 */
class AudioEnhancerEngine {
    private var equalizer: Equalizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var virtualizer: Virtualizer? = null
    private var activeSessionId: Int = 0
    private var latestSettings: AudioEnhancerSettings = AudioEnhancerSettings()

    fun attachToSession(audioSessionId: Int, settings: AudioEnhancerSettings) {
        if (audioSessionId <= 0) return
        latestSettings = settings
        if (activeSessionId == audioSessionId && (dynamicsProcessing != null || equalizer != null)) {
            applySettings(settings)
            return
        }
        releaseEffects()
        activeSessionId = audioSessionId

        val attachedDp = tryAttachDynamicsProcessing(audioSessionId, settings)
        if (!attachedDp) {
            tryAttachLegacyEffects(audioSessionId, settings)
        }
        tryAttachStereoWidener(audioSessionId, settings)
    }

    fun applySettings(settings: AudioEnhancerSettings) {
        latestSettings = settings
        val sessionId = activeSessionId
        if (sessionId <= 0) return

        applyStereoWidener(settings)

        val dp = dynamicsProcessing
        if (dp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                applyDynamicsProcessing(dp, settings)
                return
            } catch (e: Exception) {
                Log.w(TAG, "DynamicsProcessing update failed, falling back to Equalizer", e)
                releaseDynamicsProcessing()
                if (equalizer == null) {
                    tryAttachLegacyEffects(sessionId, settings)
                    return
                }
            }
        }

        applyLegacyEffects(settings)
    }

    private fun tryAttachStereoWidener(sessionId: Int, settings: AudioEnhancerSettings) {
        try {
            @Suppress("DEPRECATION")
            val virt = Virtualizer(0, sessionId)
            virtualizer = virt
            applyStereoWidener(settings)
        } catch (e: Throwable) {
            Log.w(TAG, "Virtualizer stereo widener unsupported on this HAL: ${e.message}")
            virtualizer = null
        }
    }

    private fun applyStereoWidener(settings: AudioEnhancerSettings) {
        val virt = virtualizer ?: return
        try {
            val active = settings.enhanceEnabled && settings.stereoWidenerEnabled
            virt.enabled = active
            if (active && virt.strengthSupported) {
                // Controlled 420/1000 width: widens stereo instruments L/R while keeping center vocals tight
                virt.setStrength(420.toShort())
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Stereo widener update skipped: ${e.message}")
        }
    }

    private fun tryAttachDynamicsProcessing(sessionId: Int, settings: AudioEnhancerSettings): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return try {
            val builder = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2, // stereo
                true, // preEqInUse
                DSP_BAND_CUTOFFS_HZ.size,
                true, // mbcInUse
                3, // 3-band dynamics compressor (bass, vocals, instruments)
                false, // postEqInUse
                0,
                true // limiterInUse
            )
            val config = builder.build()
            val dp = DynamicsProcessing(0, sessionId, config)
            dynamicsProcessing = dp
            applyDynamicsProcessing(dp, settings)
            Log.d(TAG, "Balanced Mastering DSP chain attached to session $sessionId")
            true
        } catch (e: Throwable) {
            Log.w(TAG, "DynamicsProcessing unsupported on this HAL (${e.message}), using Equalizer + LoudnessEnhancer")
            releaseDynamicsProcessing()
            false
        }
    }

    private fun applyDynamicsProcessing(dp: DynamicsProcessing, settings: AudioEnhancerSettings) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val enabled = settings.enhanceEnabled
        dp.enabled = enabled

        // 1-6. Balanced Mastering EQ curve (30Hz HP, 80Hz Bass, 220Hz Mud Cut, 2.5kHz Vocals, 5kHz Instruments, 10kHz Air)
        val preEq = dp.getPreEqByChannelIndex(0)
        preEq.isEnabled = enabled
        DSP_BAND_CUTOFFS_HZ.forEachIndexed { idx, cutoffHz ->
            val band = preEq.getBand(idx)
            band.isEnabled = enabled
            band.cutoffFrequency = cutoffHz
            val centerHz = if (idx == 0) 30f else (DSP_BAND_CUTOFFS_HZ[idx - 1] + cutoffHz) * 0.5f
            band.gain = if (enabled) computeCombinedGainDb(centerHz, settings).coerceIn(-12f, 12f) else 0f
            preEq.setBand(idx, band)
        }
        dp.setPreEqAllChannelsTo(preEq)

        // 7. Compressor: threshold -16dB, ratio 3:1, attack 3ms (0.003s), release 250ms (0.25s)
        val mbc = dp.getMbcByChannelIndex(0)
        val compOn = enabled && settings.compressorEnabled
        mbc.isEnabled = compOn
        val mbcCutoffs = floatArrayOf(180f, 3800f, 18000f)
        for (i in 0 until 3) {
            val band = mbc.getBand(i)
            band.isEnabled = compOn
            band.cutoffFrequency = mbcCutoffs[i]
            band.threshold = COMPRESSOR_THRESHOLD_DB
            band.ratio = COMPRESSOR_RATIO
            band.attackTime = COMPRESSOR_ATTACK_MS
            band.releaseTime = COMPRESSOR_RELEASE_MS
            band.kneeWidth = 4.5f
            band.noiseGateThreshold = -75.0f
            band.expanderRatio = 1.0f
            band.preGain = 0.0f
            band.postGain = if (compOn) 1.5f else 0.0f
            mbc.setBand(i, band)
        }
        dp.setMbcAllChannelsTo(mbc)

        // Volume Normalizer + Soft Safety Limiter (prevents any cracking or harsh peaks)
        val normOn = enabled && settings.volumeNormalizerEnabled
        dp.setInputGainAllChannelsTo(if (normOn) 1.5f else 0.0f)

        val limiter = dp.getLimiterByChannelIndex(0)
        limiter.isEnabled = enabled
        limiter.threshold = -1.0f
        limiter.ratio = 8.0f
        limiter.attackTime = 1.0f
        limiter.releaseTime = 60.0f
        limiter.postGain = 0.0f
        dp.setLimiterAllChannelsTo(limiter)
    }

    private fun tryAttachLegacyEffects(sessionId: Int, settings: AudioEnhancerSettings) {
        try {
            equalizer = Equalizer(0, sessionId).apply { enabled = settings.enhanceEnabled }
        } catch (e: Throwable) {
            Log.w(TAG, "Equalizer init failed: ${e.message}")
        }
        try {
            loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                enabled = settings.enhanceEnabled && (settings.compressorEnabled || settings.volumeNormalizerEnabled)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "LoudnessEnhancer init failed: ${e.message}")
        }
        applyLegacyEffects(settings)
    }

    private fun applyLegacyEffects(settings: AudioEnhancerSettings) {
        val enabled = settings.enhanceEnabled
        equalizer?.let { eq ->
            try {
                eq.enabled = enabled
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                val numBands = eq.numberOfBands.toInt()
                for (b in 0 until numBands) {
                    val bandIdx = b.toShort()
                    val centerHz = (eq.getCenterFreq(bandIdx) / 1000f).coerceAtLeast(30f)
                    val targetDb = if (enabled) computeCombinedGainDb(centerHz, settings) else 0f
                    val targetMb = (targetDb * 100f).toInt().coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(bandIdx, targetMb)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Equalizer apply failed: ${e.message}")
            }
        }

        loudnessEnhancer?.let { le ->
            try {
                val boostActive = enabled && (settings.compressorEnabled || settings.volumeNormalizerEnabled)
                le.enabled = boostActive
                val gainMb = when {
                    !boostActive -> 0
                    settings.compressorEnabled && settings.volumeNormalizerEnabled -> 300 // gentle 3.0 dB normalized level
                    settings.volumeNormalizerEnabled -> 200
                    else -> 150
                }
                le.setTargetGain(gainMb)
            } catch (e: Exception) {
                Log.w(TAG, "LoudnessEnhancer apply failed: ${e.message}")
            }
        }
    }

    fun releaseEffects() {
        releaseDynamicsProcessing()
        try {
            equalizer?.release()
        } catch (_: Throwable) {
        }
        equalizer = null
        try {
            loudnessEnhancer?.release()
        } catch (_: Throwable) {
        }
        loudnessEnhancer = null
        try {
            virtualizer?.release()
        } catch (_: Throwable) {
        }
        virtualizer = null
        activeSessionId = 0
    }

    private fun releaseDynamicsProcessing() {
        try {
            dynamicsProcessing?.release()
        } catch (_: Throwable) {
        }
        dynamicsProcessing = null
    }

    companion object {
        const val COMPRESSOR_THRESHOLD_DB = -16.0f
        const val COMPRESSOR_RATIO = 3.0f
        const val COMPRESSOR_ATTACK_MS = 3.0f // 0.003s
        const val COMPRESSOR_RELEASE_MS = 250.0f // 0.25s

        val EQ_FREQUENCIES_HZ = floatArrayOf(60f, 230f, 1000f, 4000f, 12000f)
        val EQ_LABELS = listOf("60Hz", "230Hz", "1kHz", "4kHz", "12kHz")
        private val DSP_BAND_CUTOFFS_HZ = floatArrayOf(40f, 110f, 280f, 1200f, 3400f, 6500f, 9500f, 18000f)

        /**
         * Balanced Mastering curve:
         * 1. Highpass 30Hz (sub rumble cut)
         * 2. Bass Low Shelf 80Hz (+4dB Balanced / +2dB Vocal Focus / +6dB Bass Focus)
         * 3. Mud Remove Peaking 220Hz (-3dB)
         * 4. Vocals Peaking 2.5kHz Q=1.0 (+5dB Balanced / +7dB Vocal Focus / +4dB Bass Focus)
         * 5. Instruments Peaking 5kHz (+3dB)
         * 6. Air High Shelf 10kHz (+2dB)
         * + Optional 5-band manual user trim
         */
        fun computeCombinedGainDb(freqHz: Float, settings: AudioEnhancerSettings): Float {
            if (!settings.enhanceEnabled) return 0f
            val f = freqHz.coerceAtLeast(20f)
            val mode = settings.soundMode

            var totalDb = interpolate5BandEq(f, settings.eqBandsDb)

            // 1. Highpass 30Hz - Remove sub-30Hz rumble only without thinning chest bass
            if (f <= 30f) {
                totalDb -= 6.0f
            } else if (f < 48f) {
                totalDb -= 6.0f * (1f - ((f - 30f) / 18f))
            }

            // 2. BASS - Low Shelf 80Hz (+4dB Balanced / +2dB Vocal Focus / +6dB Bass Focus)
            if (settings.bassControlEnabled) {
                val bassGain = mode.bassDb
                val lowShelf = when {
                    f <= 80f -> bassGain
                    f < 170f -> bassGain * (1f - ((f - 80f) / 90f))
                    else -> 0f
                }
                totalDb += lowShelf
            }

            // 3. MUD REMOVE - Peaking 220Hz (-3dB) so bass never muddies vocals
            if (settings.mudRemoveEnabled) {
                totalDb += peakingResponseDb(f, centerHz = 220f, gainDb = -3.0f, q = 1.25f)
            }

            // 4. VOCALS - Peaking 2.5kHz (+5dB Balanced / +7dB Vocal Focus / +4dB Bass Focus), Q=1.0
            if (settings.vocalClarityEnabled) {
                totalDb += peakingResponseDb(f, centerHz = 2500f, gainDb = mode.vocalsDb, q = 1.0f)
            }

            // 5. INSTRUMENTS - Peaking 5kHz (+3dB) for guitar, flute, keyboard, beats separation
            if (settings.musicClarityEnabled) {
                totalDb += peakingResponseDb(f, centerHz = 5000f, gainDb = mode.instrumentsDb, q = 1.15f)
            }

            // 6. AIR - High Shelf 10kHz (+2dB) for clean, fresh shimmer
            if (settings.airEnabled) {
                val airShelf = when {
                    f >= 10000f -> 2.0f
                    f > 6500f -> 2.0f * ((f - 6500f) / 3500f)
                    else -> 0f
                }
                totalDb += airShelf
            }

            return totalDb.coerceIn(-12f, 12f)
        }

        private fun interpolate5BandEq(freqHz: Float, bandsDb: List<Float>): Float {
            if (bandsDb.size < 5) return 0f
            val logF = ln(freqHz)
            val logCenters = EQ_FREQUENCIES_HZ.map { ln(it) }
            if (logF <= logCenters.first()) return bandsDb.first()
            if (logF >= logCenters.last()) return bandsDb.last()
            for (i in 0 until logCenters.lastIndex) {
                if (logF >= logCenters[i] && logF <= logCenters[i + 1]) {
                    val t = (logF - logCenters[i]) / (logCenters[i + 1] - logCenters[i])
                    return bandsDb[i] + t * (bandsDb[i + 1] - bandsDb[i])
                }
            }
            return 0f
        }

        private fun peakingResponseDb(freqHz: Float, centerHz: Float, gainDb: Float, q: Float): Float {
            val octavesAway = abs(ln(freqHz / centerHz) / ln(2f))
            val bandwidthOct = (1.0f / q).coerceAtLeast(0.35f)
            val shape = 2f.pow(-((octavesAway / (bandwidthOct * 0.65f)).pow(2)))
            return gainDb * shape
        }
    }
}
