package com.example.ui.screens

import android.opengl.GLSurfaceView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.PlayerProfile
import com.example.game.data.GameModeType
import com.example.game.data.GraphicsQuality
import com.example.game.data.HeroCatalog
import com.example.game.data.MapCatalog
import com.example.game.data.ProgressionCatalog
import com.example.game.data.WeaponCatalog
import com.example.game.engine.BattleverseGlRenderer
import com.example.ui.theme.ApexGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SolarAmber

@Composable
fun HomeLobbyScreen(
    profile: PlayerProfile,
    selectedMode: GameModeType,
    selectedSubMode: String,
    selectedMapId: String,
    onPlayClicked: () -> Unit,
    onOpenDeploy: () -> Unit,
    onOpenArmory: () -> Unit,
    onOpenHub: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hero = HeroCatalog.byId(profile.equippedHeroId)
    val weapon = WeaponCatalog.byId(profile.equippedWeaponId)
    val skin = WeaponCatalog.skinById(profile.selectedSkin)
    val map = MapCatalog.byId(selectedMapId)
    val graphics = GraphicsQuality.fromName(profile.graphicsQuality)
    val rank = ProgressionCatalog.rankForPoints(profile.rankPoints.toInt())
    val passProgress = ((profile.battlePassXp % 300L) / 300f).coerceIn(0f, 1f)
    val passTier = (profile.battlePassXp / 300L).toInt() + 1

    var yawDrag by remember { mutableFloatStateOf(0f) }
    val renderer = remember { BattleverseGlRenderer(simulation = null) }
    LaunchedEffect(hero, weapon, skin, map, graphics, yawDrag) {
        renderer.showcaseHero = hero
        renderer.showcaseWeapon = weapon
        renderer.showcaseSkinHex = skin.primaryTintHex
        renderer.showcaseAccentHex = skin.accentTintHex
        renderer.showcaseMap = map
        renderer.showcaseGraphics = graphics
        renderer.showcaseYawOffset = yawDrag
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // Real-time rotating 3D hero pedestal showcase
        if (!LocalInspectionMode.current) {
            val lifecycleOwner = LocalLifecycleOwner.current
            val context = LocalContext.current
            val glView = remember {
                GLSurfaceView(context).apply {
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }
            }
            DisposableEffect(lifecycleOwner) {
                val obs = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> glView.onResume()
                        Lifecycle.Event.ON_PAUSE -> glView.onPause()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
            }
            AndroidView(
                factory = { glView },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { _, dragAmount ->
                            yawDrag += dragAmount
                        }
                    }
            )
        } else {
            AsyncImage(
                model = R.drawable.img_lobby_backdrop,
                contentDescription = "Lobby backdrop",
                placeholder = painterResource(R.drawable.img_lobby_backdrop),
                error = painterResource(R.drawable.img_lobby_backdrop),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Cinematic edge vignette for HUD clarity
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianVoid.copy(alpha = 0.72f),
                        0.28f to Color.Transparent,
                        0.68f to ObsidianVoid.copy(alpha = 0.25f),
                        1f to ObsidianVoid.copy(alpha = 0.94f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Player identity, Rank, Currencies, Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.clickable(onClick = onOpenSettings)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = SolarAmber.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = "LV ${profile.level}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarAmber,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = profile.callsign,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${rank.name} · ${profile.rankPoints} MMR",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CurrencyBadge(Icons.Rounded.Toll, profile.credits.toString(), ApexGold)
                    CurrencyBadge(Icons.Rounded.Diamond, profile.gems.toString(), ElectricCyan)
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onOpenSettings)
                            .testTag("lobby_settings_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Graphics and Settings", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Middle: subtle hero & weapon nameplate on side
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(hero.name, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "${hero.role.label.uppercase()} · ${weapon.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Drag hero to inspect 3D model · $graphics",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Bottom tactical command deck
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Quick shortcut pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickDeckCard(
                        icon = Icons.Rounded.Stars,
                        title = "Pass T$passTier",
                        subtitle = "${(passProgress * 100).toInt()}% XP",
                        accent = ApexGold,
                        onClick = onOpenHub,
                        modifier = Modifier.weight(1f)
                    ) {
                        LinearProgressIndicator(
                            progress = { passProgress },
                            color = ApexGold,
                            trackColor = SlateBorder,
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                    QuickDeckCard(
                        icon = Icons.Rounded.Shield,
                        title = "Armory",
                        subtitle = "${profile.unlockedHeroIds.size}/20 Heroes",
                        accent = ElectricCyan,
                        onClick = onOpenArmory,
                        modifier = Modifier.weight(1f)
                    )
                    QuickDeckCard(
                        icon = Icons.Rounded.Groups,
                        title = "Squads",
                        subtitle = "Live Rooms",
                        accent = SolarAmber,
                        onClick = onOpenDeploy,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Active Mode & Map selector card + PLAY button
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenDeploy)
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val mapDrawable = mapDrawableFor(map.id)
                            val prev = if (LocalInspectionMode.current) painterResource(mapDrawable) else null
                            AsyncImage(
                                model = mapDrawable,
                                contentDescription = map.name,
                                placeholder = prev,
                                error = prev,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 78.dp, height = 54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${selectedMode.label.uppercase()} · $selectedSubMode",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SolarAmber
                                    )
                                }
                                Text(
                                    text = map.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap to change mode / map",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = onPlayClicked,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SolarAmber,
                                contentColor = Color(0xFF070C14)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("lobby_play_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "PLAY",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.6.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, amount: String, tint: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(amount, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun QuickDeckCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    extra: (@Composable () -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (extra != null) {
                Spacer(Modifier.height(5.dp))
                extra()
            }
        }
    }
}

fun mapDrawableFor(mapId: String): Int = when (mapId) {
    "map_desert" -> R.drawable.img_map_desert_neon
    "map_snow" -> R.drawable.img_map_snow_base
    "map_neon" -> R.drawable.img_map_neon_city
    else -> R.drawable.img_lobby_backdrop
}
