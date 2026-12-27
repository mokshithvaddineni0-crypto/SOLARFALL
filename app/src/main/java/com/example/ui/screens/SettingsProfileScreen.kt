package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.firebase.MatchHistoryRecord
import com.example.data.firebase.PlayerProfile
import com.example.game.data.GraphicsQuality
import com.example.game.data.ProgressionCatalog
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CrimsonHazard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SolarAmber

@Composable
fun SettingsProfileScreen(
    profile: PlayerProfile,
    history: List<MatchHistoryRecord>,
    onUpdateSettings: (
        graphics: GraphicsQuality?,
        sensitivity: Float?,
        sfxVolume: Float?,
        musicVolume: Float?,
        autoFire: Boolean?,
        showFps: Boolean?,
        callsign: String?
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val activeGraphics = GraphicsQuality.fromName(profile.graphicsQuality)
    val rank = ProgressionCatalog.rankForPoints(profile.rankPoints.toInt())
    var callsignDraft by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    var sensDraft by remember(profile.sensitivity) { mutableFloatStateOf(profile.sensitivity.toFloat()) }
    var sfxDraft by remember(profile.sfxVolume) { mutableFloatStateOf(profile.sfxVolume.toFloat()) }
    var musicDraft by remember(profile.musicVolume) { mutableFloatStateOf(profile.musicVolume.toFloat()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("PROFILE & ENGINE SETTINGS", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        }

        // Player Stats Summary
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(profile.callsign, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("LV ${profile.level} · ${rank.name} (${profile.rankPoints} MMR)", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        }
                        Text("ID: ${profile.friendCode}", style = MaterialTheme.typography.labelSmall, color = ApexGold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatChip("KILLS", "${profile.kills}", SolarAmber, Modifier.weight(1f))
                        StatChip("WINS", "${profile.wins}", EmeraldSafe, Modifier.weight(1f))
                        val kd = if (profile.deaths == 0L) profile.kills.toFloat() else profile.kills.toFloat() / profile.deaths
                        StatChip("K/D", String.format("%.2f", kd), ElectricCyan, Modifier.weight(1f))
                        StatChip("HS", "${profile.headshots}", ApexGold, Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = callsignDraft,
                            onValueChange = { callsignDraft = it.take(20) },
                            label = { Text("Update Callsign") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onUpdateSettings(null, null, null, null, null, null, callsignDraft) },
                            enabled = callsignDraft.trim().length >= 2,
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = "Save callsign")
                        }
                    }
                }
            }
        }

        // Graphics Engine Quality (LOW .. EPIC)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("3D GRAPHICS QUALITY", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(GraphicsQuality.entries) { preset ->
                            FilterChip(
                                selected = activeGraphics == preset,
                                onClick = { onUpdateSettings(preset, null, null, null, null, null, null) },
                                label = { Text(preset.label) },
                                modifier = Modifier.testTag("graphics_preset_${preset.name}")
                            )
                        }
                    }
                    Text(
                        "Draw ${activeGraphics.drawDistance.toInt()}m · Weather ${activeGraphics.weatherParticles} particles · Rim GI ${(activeGraphics.rimLightStrength * 100).toInt()}% · Target ${activeGraphics.targetFps} FPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show live FPS telemetry", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = profile.showFps, onCheckedChange = { onUpdateSettings(null, null, null, null, null, it, null) })
                    }
                }
            }
        }

        // Controls & Audio
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = SolarAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("CONTROLS & AUDIO", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Assist Auto-Fire on Target Lock", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = profile.autoFire, onCheckedChange = { onUpdateSettings(null, null, null, null, it, null, null) })
                    }
                    Text("Look Sensitivity: ${String.format("%.2f", sensDraft)}x", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = sensDraft,
                        onValueChange = { sensDraft = it },
                        valueRange = 0.4f..2.6f,
                        onValueChangeFinished = { onUpdateSettings(null, sensDraft, null, null, null, null, null) }
                    )
                    Text("3D Weapon & SFX Volume: ${(sfxDraft * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = sfxDraft,
                        onValueChange = { sfxDraft = it },
                        valueRange = 0f..1f,
                        onValueChangeFinished = { onUpdateSettings(null, null, sfxDraft, null, null, null, null) }
                    )
                    Text("Music & Ambient Volume: ${(musicDraft * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = musicDraft,
                        onValueChange = { musicDraft = it },
                        valueRange = 0f..1f,
                        onValueChangeFinished = { onUpdateSettings(null, null, null, musicDraft, null, null, null) }
                    )
                }
            }
        }

        // Match History
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = ApexGold)
                Spacer(Modifier.width(8.dp))
                Text("RECENT MATCHES (${history.size})", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        if (history.isEmpty()) {
            item {
                Text("Complete a match to log cloud telemetry here.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(history, key = { it.id }) { m ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (m.victory) EmeraldSafe.copy(alpha = 0.55f) else SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${if (m.victory) "VICTORY" else "FINISHED #${m.placement}"} · ${m.mode}", style = MaterialTheme.typography.labelLarge, color = if (m.victory) EmeraldSafe else SolarAmber)
                            Text(m.mapName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${m.kills}K / ${m.deaths}D", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("+${m.xpEarned} XP", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonHazard),
                border = BorderStroke(1.dp, CrimsonHazard.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("SIGN OUT")
            }
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
