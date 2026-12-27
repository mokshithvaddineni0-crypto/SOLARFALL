package com.example.ui.screens

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.firebase.PlayerProfile
import com.example.game.data.GameModeType
import com.example.game.data.GraphicsQuality
import com.example.game.data.HeroCatalog
import com.example.game.data.MapCatalog
import com.example.game.data.WeaponCatalog
import com.example.game.engine.BattleverseAudio
import com.example.game.engine.BattleverseGlRenderer
import com.example.game.engine.GameSimulation
import com.example.game.engine.HudSnapshot
import com.example.game.engine.MatchResultSummary
import com.example.ui.theme.ApexGold
import com.example.ui.theme.CrimsonHazard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SolarAmber
import kotlin.math.hypot

@Composable
fun BattleScreen(
    profile: PlayerProfile,
    mode: GameModeType,
    subMode: String,
    mapId: String,
    onMatchFinishedSave: (MatchResultSummary) -> Unit,
    onExitToLobby: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audio = remember {
        BattleverseAudio().apply {
            sfxVolume = profile.sfxVolume.toFloat()
        }
    }
    val simulation = remember(mode, subMode, mapId, profile.equippedHeroId, profile.equippedWeaponId) {
        GameSimulation(
            mode = mode,
            subMode = subMode,
            map = MapCatalog.byId(mapId),
            hero = HeroCatalog.byId(profile.equippedHeroId),
            primaryWeapon = WeaponCatalog.byId(profile.equippedWeaponId),
            secondaryWeapon = WeaponCatalog.byId(profile.equippedSecondaryId),
            scopeId = profile.selectedScope,
            graphics = GraphicsQuality.fromName(profile.graphicsQuality),
            audio = audio
        ).apply {
            autoFireEnabled = profile.autoFire
        }
    }

    var hud by remember { mutableStateOf(simulation.snapshotHud()) }
    var outcomeSaved by remember { mutableStateOf(false) }
    var pauseMenuOpen by remember { mutableStateOf(false) }
    var joystickKnob by remember { mutableStateOf(Offset.Zero) }

    val renderer = remember(simulation) {
        BattleverseGlRenderer(simulation = simulation) { snap ->
            hud = snap
        }
    }

    LaunchedEffect(hud.matchFinished, hud.summary) {
        val sum = hud.summary
        if (hud.matchFinished && sum != null && !outcomeSaved) {
            outcomeSaved = true
            onMatchFinishedSave(sum)
        }
    }

    BackHandler {
        if (hud.matchFinished) onExitToLobby() else pauseMenuOpen = !pauseMenuOpen
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // Real-time 3D OpenGL ES Combat Viewport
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
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(obs)
                audio.enabled = false
            }
        }
        AndroidView(
            factory = { glView },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        simulation.applyLookDelta(dragAmount.x, dragAmount.y, profile.sensitivity.toFloat())
                    }
                }
        )

        // Damage vignette flash
        if (hud.damageVignette > 0.05f || hud.zoneDamageActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.45f to Color.Transparent,
                            1f to CrimsonHazard.copy(alpha = (hud.damageVignette * 0.55f).coerceIn(0f, 0.55f))
                        )
                    )
            )
        }

        // ADS Scope Reticle Overlay
        if (hud.adsActive && !hud.matchFinished) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(color = ElectricCyan.copy(alpha = 0.8f), radius = 58.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                drawLine(ElectricCyan.copy(alpha = 0.7f), Offset(cx - 110.dp.toPx(), cy), Offset(cx - 16.dp.toPx(), cy), strokeWidth = 2f)
                drawLine(ElectricCyan.copy(alpha = 0.7f), Offset(cx + 16.dp.toPx(), cy), Offset(cx + 110.dp.toPx(), cy), strokeWidth = 2f)
                drawLine(ElectricCyan.copy(alpha = 0.7f), Offset(cx, cy - 82.dp.toPx()), Offset(cx, cy - 16.dp.toPx()), strokeWidth = 2f)
                drawLine(ElectricCyan.copy(alpha = 0.7f), Offset(cx, cy + 16.dp.toPx()), Offset(cx, cy + 82.dp.toPx()), strokeWidth = 2f)
            }
        }

        // Center Crosshair & Hit Marker
        if (!hud.matchFinished) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val gap = if (hud.adsActive) 4.dp.toPx() else 10.dp.toPx()
                val arm = 8.dp.toPx()
                val chColor = if (hud.overdriveActive) ApexGold else Color.White.copy(alpha = 0.9f)
                drawLine(chColor, Offset(cx - gap - arm, cy), Offset(cx - gap, cy), 2.5f)
                drawLine(chColor, Offset(cx + gap, cy), Offset(cx + gap + arm, cy), 2.5f)
                drawLine(chColor, Offset(cx, cy - gap - arm), Offset(cx, cy - gap), 2.5f)
                drawLine(chColor, Offset(cx, cy + gap), Offset(cx, cy + gap + arm), 2.5f)
                drawCircle(SolarAmber, 2.dp.toPx(), Offset(cx, cy))

                if (hud.hitMarkerAlpha > 0.05f) {
                    val hc = (if (hud.hitMarkerHeadshot) ApexGold else CrimsonHazard).copy(alpha = hud.hitMarkerAlpha)
                    val d = 14.dp.toPx()
                    val i = 5.dp.toPx()
                    drawLine(hc, Offset(cx - d, cy - d), Offset(cx - i, cy - i), 4f)
                    drawLine(hc, Offset(cx + d, cy - d), Offset(cx + i, cy - i), 4f)
                    drawLine(hc, Offset(cx - d, cy + d), Offset(cx - i, cy + i), 4f)
                    drawLine(hc, Offset(cx + d, cy + d), Offset(cx + i, cy + i), 4f)
                }
            }
        }

        // Safe-drawing HUD layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(12.dp)
        ) {
            // Top bar: Minimap + Score/Mode Status + Pause
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    TacticalMinimap(hud)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (profile.showFps) {
                            Surface(color = ObsidianVoid.copy(alpha = 0.65f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "${hud.fps} FPS · ${profile.graphicsQuality}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSafe,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        hud.killFeed.forEach { line ->
                            Surface(color = ObsidianVoid.copy(alpha = 0.72f), shape = RoundedCornerShape(6.dp)) {
                                Text(line, style = MaterialTheme.typography.labelSmall, color = SolarAmber, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                }

                // Match Header Badge
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (mode) {
                            GameModeType.BATTLE_ROYALE -> {
                                HudCounter("ALIVE", "${hud.aliveCount}", ElectricCyan)
                                HudCounter("KILLS", "${hud.kills}", SolarAmber)
                                HudCounter("ZONE", "${hud.zoneRadius.toInt()}m", if (hud.zoneDamageActive) CrimsonHazard else EmeraldSafe)
                            }
                            GameModeType.ZOMBIE_SURVIVAL -> {
                                HudCounter("WAVE", "${hud.wave}", CrimsonHazard)
                                HudCounter("LEFT", "${hud.aliveCount}", SolarAmber)
                                HudCounter("KILLS", "${hud.kills}", ApexGold)
                            }
                            else -> {
                                HudCounter("ALPHA", "${hud.allyScore}", ElectricCyan)
                                HudCounter("BRAVO", "${hud.enemyScore}", CrimsonHazard)
                                HudCounter("KILLS", "${hud.kills}", SolarAmber)
                            }
                        }
                    }
                }

                // Pause / Exit button (48dp touch target)
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.size(48.dp).clickable { pauseMenuOpen = true }.testTag("battle_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Pause Match", tint = Color.White)
                    }
                }
            }

            // Status Banner / Drop-In Altitude
            val topNotice = if (hud.droppingIn) "ALTITUDE ${hud.dropAltitude.toInt()}m — GLIDE TO COVER" else hud.statusBanner
            if (topNotice != null && !hud.matchFinished) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.65f)),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp)
                ) {
                    Text(
                        topNotice,
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarAmber,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom Left: Virtual Joystick + HP / Armor Bar
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Virtual joystick pad
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(126.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid.copy(alpha = 0.42f))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    joystickKnob = Offset.Zero
                                    simulation.moveInputX = 0f
                                    simulation.moveInputY = 0f
                                    simulation.sprintHeld = false
                                },
                                onDragCancel = {
                                    joystickKnob = Offset.Zero
                                    simulation.moveInputX = 0f
                                    simulation.moveInputY = 0f
                                    simulation.sprintHeld = false
                                }
                            ) { change, drag ->
                                change.consume()
                                val maxR = 44.dp.toPx()
                                val next = joystickKnob + drag
                                val dist = hypot(next.x, next.y).coerceAtLeast(1f)
                                val clamped = if (dist > maxR) next * (maxR / dist) else next
                                joystickKnob = clamped
                                simulation.moveInputX = (clamped.x / maxR).coerceIn(-1f, 1f)
                                simulation.moveInputY = (-clamped.y / maxR).coerceIn(-1f, 1f)
                                simulation.sprintHeld = hypot(simulation.moveInputX, simulation.moveInputY) > 0.85f
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(Color.White.copy(alpha = 0.25f), radius = size.minDimension * 0.48f, style = Stroke(2.dp.toPx()))
                        drawCircle(
                            color = ElectricCyan.copy(alpha = 0.85f),
                            radius = 24.dp.toPx(),
                            center = center + joystickKnob
                        )
                    }
                }

                // HP & Armor Card
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.width(196.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("HP ${hud.hp}/${hud.maxHp}   ARM ${hud.armor}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        LinearProgressIndicator(
                            progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = if (hud.hp > 35) EmeraldSafe else CrimsonHazard,
                            trackColor = SlateBorder,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                        )
                        LinearProgressIndicator(
                            progress = { (hud.armor.toFloat() / hud.maxArmor.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            color = ElectricCyan,
                            trackColor = SlateBorder,
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // Bottom Right: Abilities, Stance, Weapon, Fire Trigger
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hud.nearVehicle || hud.inVehicle) {
                    Button(
                        onClick = { simulation.tryInteractVehicleOrLoot() },
                        colors = ButtonDefaults.buttonColors(containerColor = ApexGold, contentColor = Color(0xFF070C14)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.DirectionsCar, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (hud.inVehicle) "EXIT BUGGY" else "DRIVE BUGGY")
                    }
                }

                // Ability & Stance row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    HudIconButton(
                        icon = Icons.Rounded.Bolt,
                        label = if (hud.tacticalCooldown > 0.1f) "${hud.tacticalCooldown.toInt()}s" else "TAC",
                        active = hud.tacticalCooldown <= 0.1f,
                        tint = ElectricCyan,
                        onClick = { simulation.triggerTactical() }
                    )
                    HudIconButton(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "${(hud.ultimateCharge * 100).toInt()}%",
                        active = hud.ultimateCharge >= 1f,
                        tint = ApexGold,
                        onClick = { simulation.triggerUltimate() }
                    )
                    HudIconButton(
                        icon = Icons.Rounded.Visibility,
                        label = "INSP",
                        active = false,
                        tint = Color.White,
                        onClick = { simulation.triggerInspect() }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ActionPill("SLIDE/C", onClick = { simulation.toggleCrouchOrSlide() })
                    ActionPill("JUMP", onClick = { simulation.jumpOrExitVehicle() })
                    HudIconButton(
                        icon = Icons.Rounded.CenterFocusStrong,
                        label = if (hud.adsActive) "ADS" else "HIP",
                        active = hud.adsActive,
                        tint = SolarAmber,
                        onClick = { simulation.toggleAds() }
                    )
                }

                // Main Fire + Reload + Ammo Deck
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = ObsidianVoid.copy(alpha = 0.80f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.clickable { simulation.cycleWeapon() }
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(hud.weaponName, style = MaterialTheme.typography.labelLarge, color = Color.White)
                                Text(
                                    if (hud.reloading) "RELOADING..." else "${hud.ammoInMag} / ${hud.reserveAmmo}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hud.ammoInMag == 0) CrimsonHazard else ApexGold
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap Weapon", tint = ElectricCyan)
                        }
                    }

                    HudIconButton(
                        icon = Icons.Rounded.Refresh,
                        label = "RLD",
                        active = hud.ammoInMag < hud.magSize,
                        tint = Color.White,
                        onClick = { simulation.triggerReload() }
                    )

                    // Big Fire Trigger (tap-hold toggle or press)
                    Surface(
                        color = if (simulation.fireHeld) CrimsonHazard else SolarAmber,
                        shape = CircleShape,
                        border = BorderStroke(2.dp, Color.White.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(76.dp)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { simulation.fireHeld = true },
                                    onDragEnd = { simulation.fireHeld = false },
                                    onDragCancel = { simulation.fireHeld = false }
                                ) { change, drag ->
                                    change.consume()
                                    simulation.applyLookDelta(drag.x, drag.y, profile.sensitivity.toFloat())
                                }
                            }
                            .clickable { simulation.fireHeld = !simulation.fireHeld }
                            .testTag("battle_fire_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (simulation.fireHeld) "FIRING" else "FIRE",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                                color = Color(0xFF070C14)
                            )
                        }
                    }
                }
            }
        }

        // Pause Modal
        if (pauseMenuOpen && !hud.matchFinished) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianVoid.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.width(300.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("MATCH PAUSED", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Button(onClick = { pauseMenuOpen = false }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("RESUME")
                        }
                        OutlinedButton(
                            onClick = {
                                pauseMenuOpen = false
                                simulation.forceFinishMatch()
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("END & SAVE STATS")
                        }
                        OutlinedButton(onClick = onExitToLobby, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("EXIT TO LOBBY")
                        }
                    }
                }
            }
        }

        // Match Result Summary Overlay
        val summary = hud.summary
        if (hud.matchFinished && summary != null) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianVoid.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.5.dp, if (summary.victory) ApexGold else CrimsonHazard),
                    modifier = Modifier.padding(20.dp).fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (summary.victory) "VICTORY" else "MATCH COMPLETE · #${summary.placement}",
                            style = MaterialTheme.typography.displaySmall,
                            color = if (summary.victory) ApexGold else SolarAmber
                        )
                        Text("${summary.mode.label.uppercase()} · ${summary.mapName}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryStat("KILLS", "${summary.kills}", SolarAmber, Modifier.weight(1f))
                            SummaryStat("HS", "${summary.headshots}", ApexGold, Modifier.weight(1f))
                            SummaryStat("ACC", "${summary.accuracyPct}%", ElectricCyan, Modifier.weight(1f))
                            SummaryStat("DMG", "${summary.damage}", EmeraldSafe, Modifier.weight(1f))
                        }
                        Text(
                            "+${summary.xpEarned} XP  ·  +${summary.creditsEarned} Credits  ·  ${if (summary.rankDelta >= 0) "+" else ""}${summary.rankDelta} MMR",
                            style = MaterialTheme.typography.titleMedium,
                            color = EmeraldSafe
                        )
                        Button(
                            onClick = onExitToLobby,
                            colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = Color(0xFF070C14)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("match_exit_button")
                        ) {
                            Text("RETURN TO LOBBY", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalMinimap(hud: HudSnapshot) {
    Surface(
        color = ObsidianVoid.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
        modifier = Modifier.size(92.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val half = hud.mapHalfSize.coerceAtLeast(1f)
            val cx = size.width / 2f
            val cy = size.height / 2f
            val scale = (size.minDimension * 0.45f) / half

            // Safe zone circle
            drawCircle(
                color = ElectricCyan.copy(alpha = 0.5f),
                radius = (hud.zoneRadius * scale).coerceAtMost(size.minDimension * 0.49f),
                center = Offset(cx, cy),
                style = Stroke(1.5f)
            )
            // Loot dots
            hud.minimapLoot.forEach { (lx, lz) ->
                drawCircle(ApexGold.copy(alpha = 0.75f), 2f, Offset(cx + lx * scale, cy + lz * scale))
            }
            // Allies
            hud.minimapAllies.forEach { (ax, az) ->
                drawCircle(EmeraldSafe, 3.2f, Offset(cx + ax * scale, cy + az * scale))
            }
            // Enemies
            hud.minimapEnemies.forEach { (ex, ez) ->
                drawCircle(CrimsonHazard, 3.2f, Offset(cx + ex * scale, cy + ez * scale))
            }
            // Player
            drawCircle(Color.White, 4f, Offset(cx + hud.playerX * scale, cy + hud.playerZ * scale))
        }
    }
}

@Composable
private fun HudCounter(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HudIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) tint.copy(alpha = 0.25f) else ObsidianVoid.copy(alpha = 0.74f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (active) tint else SlateBorder),
        modifier = Modifier.size(54.dp).clickable(onClick = onClick)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = if (active) tint else Color.White, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) tint else Color.White)
        }
    }
}

@Composable
private fun ActionPill(label: String, onClick: () -> Unit) {
    Surface(
        color = ObsidianVoid.copy(alpha = 0.74f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.height(48.dp).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = modifier) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = tint)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
