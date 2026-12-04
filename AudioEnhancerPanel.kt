package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AudioEnhancerSettings
import com.example.model.EqPreset
import com.example.model.SoundMode
import kotlin.math.roundToInt

private data class EqBandInfo(val freqLabel: String, val roleLabel: String)

private val EQ_BAND_META = listOf(
    EqBandInfo("60Hz", "Bass Trim"),
    EqBandInfo("230Hz", "Low-Mid"),
    EqBandInfo("1kHz", "Mid"),
    EqBandInfo("4kHz", "Presence"),
    EqBandInfo("12kHz", "Air Trim")
)

@Composable
fun AudioEnhancerPanel(
    settings: AudioEnhancerSettings,
    onToggleEnhance: () -> Unit,
    onSelectSoundMode: (SoundMode) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onUpdateSettings: ((AudioEnhancerSettings) -> AudioEnhancerSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Parangha Balanced Sound & EQ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (settings.enhanceEnabled) {
                            "Parangha Balanced ON • Clear Vocals • Clean Instruments • Tight Bass"
                        } else {
                            "Original Flat Audio"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = settings.enhanceEnabled,
                onCheckedChange = { onToggleEnhance() },
                modifier = Modifier.testTag("panel_enhance_switch")
            )
        }

        // 3 Sound Modes (Balanced Default, Vocal Focus, Bass Focus)
        Text(
            text = "Sound Mode",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        LazyRow(
            contentPadding = PaddingValues(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SoundMode.entries) { mode ->
                FilterChip(
                    selected = settings.soundMode == mode && settings.enhanceEnabled,
                    onClick = { onSelectSoundMode(mode) },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("panel_sound_mode_${mode.name.lowercase()}")
                )
            }
        }
        Text(
            text = settings.soundMode.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary
        )

        // Optional Fine EQ Trim Sliders
        Text(
            text = "Fine Trim (5-Band EQ)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        LazyRow(
            contentPadding = PaddingValues(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                listOf(EqPreset.BALANCED, EqPreset.VOCAL_BOOST, EqPreset.CLEAR_MUSIC, EqPreset.BASS_BOOST, EqPreset.FLAT)
            ) { preset ->
                FilterChip(
                    selected = settings.preset == preset && settings.enhanceEnabled,
                    onClick = { onSelectEqPreset(preset) },
                    label = { Text(preset.label) },
                    modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                )
            }
        }

        Surface(
            color = com.example.ui.theme.GlassFill,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                EQ_BAND_META.forEachIndexed { index, meta ->
                    val db = settings.eqBandsDb.getOrElse(index) { 0f }
                    val displayDb = db.roundToInt()
                    val dbText = if (displayDb > 0) "+$displayDb dB" else "$displayDb dB"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.width(74.dp)) {
                            Text(
                                text = meta.freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = meta.roleLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Slider(
                            value = db,
                            onValueChange = { newVal -> onEqBandChange(index, newVal.roundToInt().toFloat()) },
                            valueRange = -12f..12f,
                            enabled = settings.enhanceEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = com.example.ui.theme.NeonGreen,
                                activeTrackColor = com.example.ui.theme.PrimaryBlue,
                                inactiveTrackColor = com.example.ui.theme.GlassBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .testTag("eq_band_slider_$index")
                        )
                        Text(
                            text = dbText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (displayDb != 0 && settings.enhanceEnabled) com.example.ui.theme.NeonGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(48.dp)
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        // Mastering Stages
        Text(
            text = "Balanced Mastering Chain (320kbps)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        EnhancerToggleRow(
            title = "Bass Low Shelf (80Hz)",
            subtitle = "+${settings.soundMode.bassDb.roundToInt()}dB deep & tight • 30Hz Highpass rumble clean",
            checked = settings.bassControlEnabled,
            enabled = settings.enhanceEnabled,
            testTag = "bass_control_switch",
            onCheckedChange = { checked ->
                onUpdateSettings { it.copy(bassControlEnabled = checked) }
            }
        )
        EnhancerToggleRow(
            title = "Mud Remover (220Hz -3dB)",
            subtitle = "Separates bass from vocals cleanly with zero mud",
            checked = settings.mudRemoveEnabled,
            enabled = settings.enhanceEnabled,
            testTag = "mud_remove_switch",
            onCheckedChange = { checked ->
                onUpdateSettings { it.copy(mudRemoveEnabled = checked) }
            }
        )
        EnhancerToggleRow(
            title = "Vocals Presence (2.5kHz Q=1.0)",
            subtitle = "+${settings.soundMode.vocalsDb.roundToInt()}dB centered singer clarity",
            checked = settings.vocalClarityEnabled,
            enabled = settings.enhanceEnabled,
            testTag = "vocal_clarity_switch",
            onCheckedChange = { checked ->
                onUpdateSettings { it.copy(vocalClarityEnabled = checked) }
            }
        )
        EnhancerToggleRow(
            title = "Instruments & Air (5kHz +3dB • 10kHz +2dB)",
            subtitle = "Guitar, flute, keyboard & beats crisp and separated",
            checked = settings.musicClarityEnabled && settings.airEnabled,
            enabled = settings.enhanceEnabled,
            testTag = "music_clarity_switch",
            onCheckedChange = { checked ->
                onUpdateSettings { it.copy(musicClarityEnabled = checked, airEnabled = checked) }
            }
        )
        EnhancerToggleRow(
            title = "Balanced Compressor",
            subtitle = "-16dB threshold • 3:1 ratio • 3ms/250ms equal loudness",
            checked = settings.compressorEnabled,
            enabled = settings.enhanceEnabled,
            testTag = "compressor_switch",
            onCheckedChange = { checked ->
                onUpdateSettings { it.copy(compressorEnabled = checked) }
            }
        )
        EnhancerToggleRow(
            title = "Stereo Widener",
            subtitle = "Instruments left-right wide, vocals centered",
            checked = settings.stereoWidenerEnabled,
            enabled = settings.enhanceEnabled,
            testTag = "stereo_widener_switch",
            onCheckedChange = { checked ->
                onUpdateSettings { it.copy(stereoWidenerEnabled = checked) }
            }
        )
        EnhancerToggleRow(
            title = "Volume Normalizer",
            subtitle = "Same loudness level across all songs without clipping",
            checked = settings.volumeNormalizerEnabled,
            enabled = settings.enhanceEnabled,
            testTag = "normalizer_switch",
            onCheckedChange = { checked ->
                onUpdateSettings { it.copy(volumeNormalizerEnabled = checked) }
            }
        )
    }
}

@Composable
private fun EnhancerToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked && enabled,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
