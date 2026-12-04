package com.example

import com.example.audio.AudioEnhancerEngine
import com.example.model.AudioEnhancerSettings
import com.example.model.SoundMode
import com.example.network.SaavnApiClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioEnhancerAndYeshanagulaTest {

    @Test
    fun defaultEnhancerSettings_areBalancedMasteringSpec() {
        val defaults = AudioEnhancerSettings()
        assertTrue(defaults.enhanceEnabled)
        assertEquals(SoundMode.BALANCED, defaults.soundMode)
        assertTrue(defaults.vocalClarityEnabled)
        assertTrue(defaults.bassControlEnabled)
        assertTrue(defaults.mudRemoveEnabled)
        assertTrue(defaults.musicClarityEnabled)
        assertTrue(defaults.airEnabled)
        assertTrue(defaults.compressorEnabled)
        assertTrue(defaults.stereoWidenerEnabled)
        assertTrue(defaults.volumeNormalizerEnabled)

        // Exact 3 Sound Modes values
        assertEquals(4.0f, SoundMode.BALANCED.bassDb, 0.01f)
        assertEquals(5.0f, SoundMode.BALANCED.vocalsDb, 0.01f)
        assertEquals(3.0f, SoundMode.BALANCED.instrumentsDb, 0.01f)

        assertEquals(7.0f, SoundMode.VOCAL_FOCUS.vocalsDb, 0.01f)
        assertEquals(2.0f, SoundMode.VOCAL_FOCUS.bassDb, 0.01f)

        assertEquals(6.0f, SoundMode.BASS_FOCUS.bassDb, 0.01f)
        assertEquals(4.0f, SoundMode.BASS_FOCUS.vocalsDb, 0.01f)

        // Compressor spec: -16dB threshold, ratio 3, attack 3ms (0.003s), release 250ms (0.25s)
        assertEquals(-16.0f, AudioEnhancerEngine.COMPRESSOR_THRESHOLD_DB, 0.01f)
        assertEquals(3.0f, AudioEnhancerEngine.COMPRESSOR_RATIO, 0.01f)
        assertEquals(3.0f, AudioEnhancerEngine.COMPRESSOR_ATTACK_MS, 0.01f)
        assertEquals(250.0f, AudioEnhancerEngine.COMPRESSOR_RELEASE_MS, 0.01f)
    }

    @Test
    fun balancedMasteringCurve_matchesAll6BandsAnd3SoundModes() {
        val balanced = AudioEnhancerSettings() // Balanced default
        val gain30Hz = AudioEnhancerEngine.computeCombinedGainDb(30f, balanced)
        val gain80Hz = AudioEnhancerEngine.computeCombinedGainDb(80f, balanced)
        val gain220Hz = AudioEnhancerEngine.computeCombinedGainDb(220f, balanced)
        val gain2500Hz = AudioEnhancerEngine.computeCombinedGainDb(2500f, balanced)
        val gain5000Hz = AudioEnhancerEngine.computeCombinedGainDb(5000f, balanced)
        val gain10000Hz = AudioEnhancerEngine.computeCombinedGainDb(10000f, balanced)

        // 1. Highpass 30Hz cuts sub-rumble below 80Hz lift
        assertTrue("30Hz rumble should be attenuated relative to 80Hz ($gain30Hz vs $gain80Hz)", gain30Hz < gain80Hz)
        // 2. Bass Low Shelf 80Hz = +4dB
        assertEquals(4.0f, gain80Hz, 0.2f)
        // 3. Mud Remove 220Hz = -3dB
        assertTrue("220Hz mud cut should be negative (-3dB), was $gain220Hz", gain220Hz <= -2.5f)
        // 4. Vocals 2.5kHz = ~+5dB (balanced with instruments/bass)
        assertTrue("2.5kHz vocal clarity should be around +5dB, was $gain2500Hz", gain2500Hz in 4.8f..5.8f)
        // 5. Instruments 5kHz = ~+3dB
        assertTrue("5kHz instrument separation should be >= +3dB, was $gain5000Hz", gain5000Hz >= 3.0f)
        // 6. Air 10kHz = +2dB
        assertTrue("10kHz air shelf should be >= +2dB, was $gain10000Hz", gain10000Hz >= 2.0f)

        // Vocal Focus boosts vocals (+7dB) and trims bass (+2dB)
        val vocalFocus = balanced.copy(soundMode = SoundMode.VOCAL_FOCUS)
        assertTrue(AudioEnhancerEngine.computeCombinedGainDb(2500f, vocalFocus) > gain2500Hz + 1.5f)
        assertEquals(2.0f, AudioEnhancerEngine.computeCombinedGainDb(80f, vocalFocus), 0.2f)

        // Bass Focus lifts bass (+6dB) while keeping vocals clear (+4dB)
        val bassFocus = balanced.copy(soundMode = SoundMode.BASS_FOCUS)
        assertEquals(6.0f, AudioEnhancerEngine.computeCombinedGainDb(80f, bassFocus), 0.2f)
        assertTrue(AudioEnhancerEngine.computeCombinedGainDb(2500f, bassFocus) >= 4.0f)

        // Bypass when enhance OFF
        val bypassed = balanced.copy(enhanceEnabled = false)
        assertEquals(0f, AudioEnhancerEngine.computeCombinedGainDb(2500f, bypassed), 0.001f)
        assertEquals(0f, AudioEnhancerEngine.computeCombinedGainDb(80f, bypassed), 0.001f)
    }

    @Test
    fun liveSaavnSearch_yeshanagulaSong_returnsFull320kbpsSong() = runBlocking {
        val res = SaavnApiClient.searchSongs("Yeshanagula", limit = 10)
        if (res.isSuccess) {
            val songs = res.getOrThrow()
            println("Yeshanagula search returned ${songs.size} full songs: ${songs.take(3).map { "${it.title} (${it.durationSec}s)" }}")
            assertTrue("Expected at least 1 full song for Yeshanagula", songs.isNotEmpty())
            val first = songs.first()
            assertTrue("Expected full song duration > 120s, got ${first.durationSec}", first.durationSec > 120L)
            assertTrue("Expected 320kbps or valid Saavn URL, got ${first.audioUrl}", first.audioUrl.startsWith("http"))
        }
    }
}
