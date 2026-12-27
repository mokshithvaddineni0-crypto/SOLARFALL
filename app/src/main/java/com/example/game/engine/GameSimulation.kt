package com.example.game.engine

import com.example.game.data.AbilityType
import com.example.game.data.GameModeType
import com.example.game.data.GraphicsQuality
import com.example.game.data.HeroCatalog
import com.example.game.data.HeroDefinition
import com.example.game.data.MapDefinition
import com.example.game.data.WeaponCatalog
import com.example.game.data.WeaponCategory
import com.example.game.data.WeaponDefinition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class ActorKind { ENEMY_SOLDIER, ALLY_SOLDIER, ZOMBIE_RUNNER, ZOMBIE_BRUTE, REMOTE_PLAYER }

data class CombatActor(
    val id: String,
    val name: String,
    val kind: ActorKind,
    val hero: HeroDefinition,
    var x: Float,
    var y: Float = 0f,
    var z: Float,
    var yaw: Float = 0f,
    var hp: Int,
    var maxHp: Int,
    var armor: Int,
    var alive: Boolean = true,
    var fireCooldown: Float = 0f,
    var movePhase: Float = 0f,
    var hitFlash: Float = 0f,
    var respawnTimer: Float = 0f,
    var strafeDir: Float = 1f,
    var aiTimer: Float = 0f,
    var slowedTimer: Float = 0f
)

data class LootCrate(
    val id: Int,
    val x: Float,
    val z: Float,
    val kind: String, // MEDKIT, ARMOR, AMMO, OVERCHARGE
    var active: Boolean = true
)

data class TacticalVehicle(
    val id: Int,
    var x: Float,
    var z: Float,
    var yaw: Float,
    var speed: Float = 0f
)

data class TracerBeam(
    val sx: Float, val sy: Float, val sz: Float,
    val ex: Float, val ey: Float, val ez: Float,
    val r: Float, val g: Float, val b: Float,
    var life: Float = 0.14f
)

data class ImpactSpark(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    val r: Float, val g: Float, val b: Float,
    var life: Float
)

data class MatchResultSummary(
    val victory: Boolean,
    val mode: GameModeType,
    val subMode: String,
    val mapName: String,
    val placement: Int,
    val kills: Int,
    val deaths: Int,
    val headshots: Int,
    val damage: Int,
    val accuracyPct: Int,
    val zombiesKilled: Int,
    val xpEarned: Int,
    val creditsEarned: Int,
    val rankDelta: Int
)

data class HudSnapshot(
    val hp: Int = 100,
    val maxHp: Int = 100,
    val armor: Int = 50,
    val maxArmor: Int = 50,
    val ammoInMag: Int = 30,
    val magSize: Int = 30,
    val reserveAmmo: Int = 120,
    val reloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val adsActive: Boolean = false,
    val weaponName: String = "",
    val tacticalName: String = "",
    val tacticalCooldown: Float = 0f,
    val tacticalMaxCooldown: Float = 8f,
    val ultimateName: String = "",
    val ultimateCharge: Float = 0f,
    val kills: Int = 0,
    val deaths: Int = 0,
    val allyScore: Int = 0,
    val enemyScore: Int = 0,
    val aliveCount: Int = 50,
    val wave: Int = 1,
    val zoneRadius: Float = 80f,
    val zoneDamageActive: Boolean = false,
    val droppingIn: Boolean = false,
    val dropAltitude: Float = 0f,
    val inVehicle: Boolean = false,
    val nearVehicle: Boolean = false,
    val nearLootLabel: String? = null,
    val hitMarkerAlpha: Float = 0f,
    val hitMarkerHeadshot: Boolean = false,
    val damageVignette: Float = 0f,
    val cloakActive: Boolean = false,
    val overdriveActive: Boolean = false,
    val shieldDomeActive: Boolean = false,
    val killFeed: List<String> = emptyList(),
    val statusBanner: String? = null,
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 0f,
    val mapHalfSize: Float = 80f,
    val minimapEnemies: List<Pair<Float, Float>> = emptyList(),
    val minimapAllies: List<Pair<Float, Float>> = emptyList(),
    val minimapLoot: List<Pair<Float, Float>> = emptyList(),
    val captureStates: List<Triple<String, Int, Float>> = emptyList(),
    val matchTimeSec: Float = 0f,
    val fps: Int = 60,
    val matchFinished: Boolean = false,
    val spectating: Boolean = false,
    val summary: MatchResultSummary? = null,
    val activeScopeReticle: String = "holo"
)

class GameSimulation(
    val mode: GameModeType,
    val subMode: String,
    val map: MapDefinition,
    val hero: HeroDefinition,
    primaryWeapon: WeaponDefinition,
    secondaryWeapon: WeaponDefinition,
    val scopeId: String,
    val graphics: GraphicsQuality,
    private val audio: BattleverseAudio
) {
    val compactArena = mode == GameModeType.HERO_ARENA || (mode == GameModeType.MULTIPLAYER && subMode == "TDM")
    val layout: WorldLayout = WorldLayoutGenerator.generate(map, compactArena)

    // Weapons
    val loadout = arrayOf(primaryWeapon, secondaryWeapon, WeaponCatalog.byId("wpn_blade_mk4"))
    @Volatile var activeSlot: Int = 0
    val currentWeapon: WeaponDefinition get() = loadout[activeSlot]
    private val mags = intArrayOf(primaryWeapon.magSize, secondaryWeapon.magSize, 1)
    private val reserves = intArrayOf(primaryWeapon.magSize * 5, secondaryWeapon.magSize * 4, 99)

    // Player physical state
    var playerX = 0f
    var playerY = if (mode == GameModeType.BATTLE_ROYALE) 36f else 0f
    var playerZ = layout.map.mapHalfSize * if (compactArena) 0.25f else 0.45f
    var velY = 0f
    var yaw = 0f // radians; 0 looks toward -Z
    var pitch = 0f // radians
    var grounded = mode != GameModeType.BATTLE_ROYALE
    var droppingIn = mode == GameModeType.BATTLE_ROYALE
    var crouching = false
    var slideTimer = 0f
    var hp = hero.maxHp
    var armor = hero.armor
    var alive = true
    var spectating = false
    var respawnTimer = 0f
    var inVehicleId: Int? = null

    // Weapon / camera feel
    var recoilPitch = 0f
    var weaponKick = 0f
    var weaponBobPhase = 0f
    var muzzleFlash = 0f
    var reloadTimer = 0f
    var fireCooldown = 0f
    var inspectTimer = 0f
    var adsBlend = 0f
    var adsRequested = false
    var autoFireEnabled = false

    // Abilities
    var tacticalCooldown = 0f
    var ultimateCharge = 0.28f
    var shieldDomeTimer = 0f
    var shieldDomeX = 0f
    var shieldDomeZ = 0f
    var cloakTimer = 0f
    var overdriveTimer = 0f
    var orbitalFlash = 0f
    var orbitalX = 0f
    var orbitalZ = 0f

    // Inputs updated by touch HUD
    @Volatile var moveInputX = 0f
    @Volatile var moveInputY = 0f
    @Volatile var fireHeld = false
    @Volatile var sprintHeld = false

    // Entities & FX
    val actors = ArrayList<CombatActor>(64)
    val crates = ArrayList<LootCrate>(20)
    val vehicles = ArrayList<TacticalVehicle>(6)
    val tracers = ArrayList<TracerBeam>(24)
    val sparks = ArrayList<ImpactSpark>(80)

    // Mode progression & telemetry
    var elapsedSec = 0f
    var kills = 0
    var deaths = 0
    var headshots = 0
    var totalDamage = 0
    var shotsFired = 0
    var shotsHit = 0
    var zombiesKilled = 0
    var allyScore = 0
    var enemyScore = 0
    var wave = 1
    var waveSpawnQueue = 0
    var zoneRadius = layout.map.mapHalfSize * 1.15f
    var brSimulatedRemaining = 50
    var matchFinished = false
    var summary: MatchResultSummary? = null

    private var footstepAccum = 0f
    private var hitMarkerAlpha = 0f
    private var hitMarkerHeadshot = false
    private var damageVignette = 0f
    private var statusBanner: String? = null
    private var statusBannerTimer = 0f
    private val killFeed = ArrayDeque<String>()
    private var lastFps = 60

    init {
        initWorldEntities()
        if (droppingIn) {
            postBanner("AERIAL DROP-IN — STEER TOWARD LOOT & COVER")
        } else {
            postBanner("${mode.label.uppercase()} · ${subMode.uppercase()}")
        }
    }

    private fun initWorldEntities() {
        val rng = Random(System.currentTimeMillis().toInt())
        val start = layout.spawnPoints.first()
        playerX = start.first
        playerZ = start.second
        yaw = atan2(-playerX, -playerZ) + PI.toFloat()

        // Loot crates
        layout.lootSpawns.forEachIndexed { i, (lx, lz) ->
            val kind = when (i % 4) {
                0 -> "MEDKIT"
                1 -> "ARMOR"
                2 -> "AMMO"
                else -> "OVERCHARGE"
            }
            crates += LootCrate(i, lx, lz, kind)
        }

        // Vehicles for Battle Royale
        if (mode == GameModeType.BATTLE_ROYALE) {
            layout.vehicleSpawns.forEachIndexed { i, (vx, vz) ->
                vehicles += TacticalVehicle(i, vx, vz, rng.nextFloat() * 6.28f)
            }
        }

        when (mode) {
            GameModeType.BATTLE_ROYALE -> {
                brSimulatedRemaining = if (subMode == "Solo") 50 else 48
                repeat(14) { i ->
                    val sp = layout.spawnPoints[(i + 1) % layout.spawnPoints.size]
                    val h = com.example.game.data.HeroCatalog.all[(i + 3) % com.example.game.data.HeroCatalog.all.size]
                    actors += CombatActor(
                        id = "br_$i", name = "OP-${101 + i}", kind = ActorKind.ENEMY_SOLDIER, hero = h,
                        x = sp.first + (rng.nextFloat() - 0.5f) * 14f,
                        z = sp.second + (rng.nextFloat() - 0.5f) * 14f,
                        hp = 100, maxHp = 100, armor = 40,
                        yaw = rng.nextFloat() * 6.28f
                    )
                }
            }
            GameModeType.MULTIPLAYER -> {
                val enemyCount = if (subMode == "FFA") 7 else 5
                val allyCount = if (subMode == "FFA") 0 else 4
                repeat(allyCount) { i ->
                    val sp = layout.spawnPoints[(i + 1) % layout.spawnPoints.size]
                    val h = com.example.game.data.HeroCatalog.all[(i + 1) % com.example.game.data.HeroCatalog.all.size]
                    actors += CombatActor(
                        id = "ally_$i", name = "ALPHA-${i + 1}", kind = ActorKind.ALLY_SOLDIER, hero = h,
                        x = sp.first * 0.7f, z = sp.second * 0.7f, hp = 110, maxHp = 110, armor = 50
                    )
                }
                repeat(enemyCount) { i ->
                    val sp = layout.spawnPoints[(i + 6) % layout.spawnPoints.size]
                    val h = com.example.game.data.HeroCatalog.all[(i + 7) % com.example.game.data.HeroCatalog.all.size]
                    actors += CombatActor(
                        id = "enemy_$i", name = "NOVA-${i + 1}", kind = ActorKind.ENEMY_SOLDIER, hero = h,
                        x = sp.first, z = sp.second, hp = 100, maxHp = 100, armor = 40
                    )
                }
            }
            GameModeType.HERO_ARENA -> {
                repeat(2) { i ->
                    val h = com.example.game.data.HeroCatalog.all[(i + 2) % com.example.game.data.HeroCatalog.all.size]
                    actors += CombatActor(
                        id = "ha_ally_$i", name = h.name, kind = ActorKind.ALLY_SOLDIER, hero = h,
                        x = (i - 0.5f) * 8f, z = 22f, hp = h.maxHp, maxHp = h.maxHp, armor = h.armor
                    )
                }
                repeat(3) { i ->
                    val h = com.example.game.data.HeroCatalog.all[(i + 8) % com.example.game.data.HeroCatalog.all.size]
                    actors += CombatActor(
                        id = "ha_enemy_$i", name = h.name, kind = ActorKind.ENEMY_SOLDIER, hero = h,
                        x = (i - 1) * 9f, z = -22f, hp = h.maxHp, maxHp = h.maxHp, armor = h.armor
                    )
                }
            }
            GameModeType.ZOMBIE_SURVIVAL -> {
                wave = 1
                spawnZombieWave(6)
            }
        }
    }

    private fun spawnZombieWave(count: Int) {
        val rng = Random((wave * 97 + elapsedSec.toInt()))
        val baseHero = HeroCatalog.byId("hero_onyx")
        repeat(count) { i ->
            val sp = layout.spawnPoints[i % layout.spawnPoints.size]
            val brute = i % 5 == 4
            val hpVal = if (brute) 180 + wave * 35 else 65 + wave * 12
            actors += CombatActor(
                id = "z_${wave}_$i",
                name = if (brute) "BRUTE" else "INFECTED",
                kind = if (brute) ActorKind.ZOMBIE_BRUTE else ActorKind.ZOMBIE_RUNNER,
                hero = baseHero,
                x = sp.first + (rng.nextFloat() - 0.5f) * 10f,
                z = sp.second + (rng.nextFloat() - 0.5f) * 10f,
                hp = hpVal, maxHp = hpVal, armor = 0
            )
        }
        postBanner("WAVE $wave — $count INFECTED INBOUND")
    }

    fun applyLookDelta(dx: Float, dy: Float, sensitivity: Float) {
        val sens = 0.0042f * sensitivity * (if (adsBlend > 0.5f) 0.55f else 1f)
        yaw -= dx * sens
        pitch = (pitch - dy * sens).coerceIn(-1.15f, 1.15f)
    }

    fun jumpOrExitVehicle() {
        if (inVehicleId != null) {
            inVehicleId = null
            postBanner("EXITED TACTICAL BUGGY")
            return
        }
        if (grounded && !droppingIn) {
            velY = 8.4f
            grounded = false
            crouching = false
        }
    }

    fun toggleCrouchOrSlide() {
        if (droppingIn) return
        if (!crouching && sprintHeld && hypot(moveInputX, moveInputY) > 0.4f && grounded) {
            slideTimer = 0.55f
            crouching = true
            postBanner("SLIDE BOOST")
        } else {
            crouching = !crouching
        }
    }

    fun toggleAds() {
        adsRequested = !adsRequested
    }

    fun triggerReload() {
        if (reloadTimer > 0f || currentWeapon.category == WeaponCategory.MELEE) return
        if (mags[activeSlot] >= currentWeapon.magSize || reserves[activeSlot] <= 0) return
        reloadTimer = currentWeapon.reloadSec * (if (overdriveTimer > 0f) 0.6f else 1f)
        audio.playReload()
    }

    fun swapWeapon(slot: Int) {
        if (slot !in loadout.indices || slot == activeSlot) return
        activeSlot = slot
        reloadTimer = 0f
        inspectTimer = 0.35f
        audio.playReload()
    }

    fun cycleWeapon() = swapWeapon((activeSlot + 1) % loadout.size)

    fun triggerInspect() {
        inspectTimer = 1.4f
    }

    fun tryInteractVehicleOrLoot() {
        if (inVehicleId != null) {
            inVehicleId = null
            return
        }
        val nearVeh = vehicles.firstOrNull { hypot(it.x - playerX, it.z - playerZ) < 4.5f }
        if (nearVeh != null) {
            inVehicleId = nearVeh.id
            postBanner("BUGGY ENGAGED — STEER & BOOST")
            return
        }
        collectNearbyLoot()
    }

    fun triggerTactical() {
        if (!alive || tacticalCooldown > 0f) return
        executeAbility(hero.tacticalType, hero.tacticalName)
        tacticalCooldown = hero.tacticalCooldownSec
    }

    fun triggerUltimate() {
        if (!alive || ultimateCharge < 1f) return
        executeAbility(hero.ultimateType, hero.ultimateName)
        ultimateCharge = 0f
    }

    private fun executeAbility(type: AbilityType, name: String) {
        audio.playAbility()
        postBanner("${name.uppercase()} ACTIVATED")
        val fx = -sin(yaw)
        val fz = -cos(yaw)
        when (type) {
            AbilityType.DASH_BURST, AbilityType.GRAPPLE_SURGE -> {
                playerX += fx * 9.5f
                playerZ += fz * 9.5f
                resolvePlayerCollisions()
            }
            AbilityType.SHIELD_DOME -> {
                shieldDomeTimer = 6.5f
                shieldDomeX = playerX
                shieldDomeZ = playerZ
            }
            AbilityType.HEAL_PULSE -> {
                hp = (hp + 55).coerceAtMost(hero.maxHp)
                armor = (armor + 45).coerceAtMost(hero.armor)
                spawnRingSparks(playerX, 1.0f, playerZ, 0.14f, 0.92f, 0.56f, 16)
            }
            AbilityType.SHADOW_CLOAK -> {
                cloakTimer = 5.5f
            }
            AbilityType.OVERDRIVE_FIRE -> {
                overdriveTimer = 7.0f
                mags[activeSlot] = currentWeapon.magSize
            }
            AbilityType.EMP_BLAST, AbilityType.CRYO_SLAM, AbilityType.SHOCK_NOVA -> {
                audio.playExplosion(0f, 0.9f)
                spawnRingSparks(playerX, 1.0f, playerZ, 0.0f, 0.90f, 1.0f, 22)
                actors.forEach { a ->
                    if (a.alive && a.kind != ActorKind.ALLY_SOLDIER && a.kind != ActorKind.REMOTE_PLAYER) {
                        val d = hypot(a.x - playerX, a.z - playerZ)
                        if (d < 15f) {
                            a.armor = 0
                            a.slowedTimer = 4.5f
                            applyDamageToActor(a, 52, false)
                        }
                    }
                }
            }
            AbilityType.ORBITAL_STRIKE -> {
                orbitalX = playerX + fx * 14f
                orbitalZ = playerZ + fz * 14f
                orbitalFlash = 1.6f
                audio.playExplosion(0f, 1.0f)
                spawnRingSparks(orbitalX, 1.5f, orbitalZ, 1.0f, 0.55f, 0.15f, 28)
                actors.forEach { a ->
                    if (a.alive && a.kind != ActorKind.ALLY_SOLDIER && a.kind != ActorKind.REMOTE_PLAYER) {
                        val d = hypot(a.x - orbitalX, a.z - orbitalZ)
                        if (d < 13f) {
                            applyDamageToActor(a, 145, false)
                        }
                    }
                }
            }
        }
    }

    fun syncRemotePlayers(remoteList: List<CombatActor>) {
        actors.removeAll { it.kind == ActorKind.REMOTE_PLAYER }
        actors.addAll(remoteList)
    }

    fun step(dtRaw: Float, currentFps: Int) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        lastFps = currentFps
        if (matchFinished) return

        elapsedSec += dt
        tacticalCooldown = (tacticalCooldown - dt).coerceAtLeast(0f)
        shieldDomeTimer = (shieldDomeTimer - dt).coerceAtLeast(0f)
        cloakTimer = (cloakTimer - dt).coerceAtLeast(0f)
        overdriveTimer = (overdriveTimer - dt).coerceAtLeast(0f)
        orbitalFlash = (orbitalFlash - dt).coerceAtLeast(0f)
        muzzleFlash = (muzzleFlash - dt * 12f).coerceAtLeast(0f)
        weaponKick = (weaponKick - dt * 9f).coerceAtLeast(0f)
        recoilPitch = (recoilPitch - dt * 4.5f).coerceAtLeast(0f)
        inspectTimer = (inspectTimer - dt).coerceAtLeast(0f)
        hitMarkerAlpha = (hitMarkerAlpha - dt * 4.8f).coerceAtLeast(0f)
        damageVignette = (damageVignette - dt * 2.2f).coerceAtLeast(0f)
        if (statusBannerTimer > 0f) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0f) statusBanner = null
        }

        val targetAds = if (adsRequested && reloadTimer <= 0f && !droppingIn) 1f else 0f
        adsBlend += (targetAds - adsBlend) * (dt * 12f).coerceAtMost(1f)

        // Safe zone shrink in Battle Royale
        if (mode == GameModeType.BATTLE_ROYALE && !droppingIn) {
            zoneRadius = (zoneRadius - dt * 0.72f).coerceAtLeast(16f)
            val distFromCenter = hypot(playerX, playerZ)
            if (distFromCenter > zoneRadius && alive) {
                damageVignette = 0.55f
                if ((elapsedSec * 10f).toInt() % 10 == 0 && dt > 0.01f) {
                    applyPlayerDamage(1)
                }
            }
        }

        // Update player motion
        if (alive) {
            updatePlayerMovement(dt)
            updatePlayerCombat(dt)
            collectNearbyLoot()
        } else if (!spectating) {
            respawnTimer -= dt
            if (respawnTimer <= 0f && mode != GameModeType.BATTLE_ROYALE && mode != GameModeType.ZOMBIE_SURVIVAL) {
                val sp = layout.spawnPoints[deaths % layout.spawnPoints.size]
                playerX = sp.first
                playerZ = sp.second
                hp = hero.maxHp
                armor = hero.armor
                alive = true
                mags[activeSlot] = currentWeapon.magSize
                postBanner("REDEPLOYED")
            }
        }

        // Update actors & AI
        updateActors(dt)
        updateCapturePoints(dt)
        updateEffects(dt)
        checkModeCompletion()
    }

    private fun updatePlayerMovement(dt: Float) {
        if (droppingIn) {
            playerY -= dt * 11f
            val speed = 13f
            val fx = -sin(yaw); val fz = -cos(yaw)
            val rx = cos(yaw); val rz = -sin(yaw)
            playerX += (fx * moveInputY + rx * moveInputX) * speed * dt
            playerZ += (fz * moveInputY + rz * moveInputX) * speed * dt
            if (playerY <= 0f) {
                playerY = 0f
                droppingIn = false
                grounded = true
                postBanner("TOUCHDOWN — LOOT & SURVIVE")
            }
            return
        }

        val veh = inVehicleId?.let { vid -> vehicles.firstOrNull { it.id == vid } }
        val baseSpeed = when {
            veh != null -> 20f
            slideTimer > 0f -> hero.moveSpeed * 1.65f
            crouching -> hero.moveSpeed * 0.58f
            adsBlend > 0.4f -> hero.moveSpeed * 0.68f
            sprintHeld || moveInputY > 0.85f -> hero.moveSpeed * 1.28f
            else -> hero.moveSpeed
        }
        if (slideTimer > 0f) slideTimer = (slideTimer - dt).coerceAtLeast(0f)

        val fx = -sin(yaw); val fz = -cos(yaw)
        val rx = cos(yaw); val rz = -sin(yaw)
        val mx = fx * moveInputY + rx * moveInputX
        val mz = fz * moveInputY + rz * moveInputX
        val len = hypot(mx, mz)
        if (len > 0.05f) {
            val scale = (len.coerceAtMost(1f)) * baseSpeed * dt
            playerX += (mx / len) * scale
            playerZ += (mz / len) * scale
            weaponBobPhase += dt * (if (sprintHeld) 13f else 9f)
            footstepAccum += dt * (if (sprintHeld) 1.5f else 1f)
            if (grounded && veh == null && footstepAccum >= 0.48f) {
                footstepAccum = 0f
                audio.playFootstep(sprintHeld)
            }
        }

        if (!grounded) {
            velY -= 21f * dt
            playerY += velY * dt
            if (playerY <= 0f) {
                playerY = 0f
                velY = 0f
                grounded = true
            }
        }

        resolvePlayerCollisions()

        if (veh != null) {
            veh.x = playerX
            veh.z = playerZ
            veh.yaw = yaw
        }
    }

    private fun resolvePlayerCollisions() {
        val bound = layout.map.mapHalfSize - 2.2f
        playerX = playerX.coerceIn(-bound, bound)
        playerZ = playerZ.coerceIn(-bound, bound)
        val radius = 0.72f
        for (b in layout.blocks) {
            if (!b.solid || b.y - b.sy * 0.5f > 2.2f) continue
            val minX = b.x - b.sx * 0.5f - radius
            val maxX = b.x + b.sx * 0.5f + radius
            val minZ = b.z - b.sz * 0.5f - radius
            val maxZ = b.z + b.sz * 0.5f + radius
            if (playerX in minX..maxX && playerZ in minZ..maxZ) {
                val dxMin = abs(playerX - minX)
                val dxMax = abs(maxX - playerX)
                val dzMin = abs(playerZ - minZ)
                val dzMax = abs(maxZ - playerZ)
                val smallest = minOf(dxMin, dxMax, dzMin, dzMax)
                when (smallest) {
                    dxMin -> playerX = minX
                    dxMax -> playerX = maxX
                    dzMin -> playerZ = minZ
                    else -> playerZ = maxZ
                }
            }
        }
    }

    private fun updatePlayerCombat(dt: Float) {
        if (reloadTimer > 0f) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                val needed = currentWeapon.magSize - mags[activeSlot]
                val taken = needed.coerceAtMost(reserves[activeSlot])
                mags[activeSlot] += taken
                reserves[activeSlot] -= taken
            }
            return
        }

        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        val shouldAutoFire = autoFireEnabled && findCrosshairTarget(35f) != null
        if ((fireHeld || shouldAutoFire) && fireCooldown <= 0f && !droppingIn) {
            if (currentWeapon.category != WeaponCategory.MELEE && mags[activeSlot] <= 0) {
                triggerReload()
                return
            }
            firePlayerWeapon()
        }
    }

    private fun firePlayerWeapon() {
        val w = currentWeapon
        val rofMult = if (overdriveTimer > 0f) 1.45f else 1f
        fireCooldown = 1f / (w.fireRateRps * rofMult)
        if (w.category != WeaponCategory.MELEE) {
            mags[activeSlot] = (mags[activeSlot] - 1).coerceAtLeast(0)
        }
        muzzleFlash = 1f
        weaponKick = 1f
        recoilPitch = (recoilPitch + w.recoilKick * 0.015f).coerceAtMost(0.18f)
        shotsFired++
        audio.playWeaponShot(w.category, 0f, 1f)

        val eyeY = playerY + (if (crouching) 1.15f else 1.72f)
        val rng = Random(shotsFired * 31 + (elapsedSec * 1000).toInt())
        repeat(w.pellets) {
            val spreadRad = Math.toRadians((w.spreadDeg * (if (adsBlend > 0.5f) 0.42f else 1f)).toDouble()).toFloat()
            val shotYaw = yaw + (rng.nextFloat() - 0.5f) * spreadRad
            val shotPitch = pitch + recoilPitch + (rng.nextFloat() - 0.5f) * spreadRad
            val dx = -sin(shotYaw) * cos(shotPitch)
            val dy = sin(shotPitch)
            val dz = -cos(shotYaw) * cos(shotPitch)

            val wallDist = raycastWalls(playerX, eyeY, playerZ, dx, dy, dz, w.rangeMeters)
            var hitActor: CombatActor? = null
            var bestT = wallDist
            var isHeadshot = false

            for (a in actors) {
                if (!a.alive || a.kind == ActorKind.ALLY_SOLDIER) continue
                val ox = a.x - playerX
                val oz = a.z - playerZ
                val proj = ox * dx + (1.05f - eyeY) * dy + oz * dz
                if (proj <= 0.2f || proj >= bestT) continue
                val px = playerX + dx * proj
                val py = eyeY + dy * proj
                val pz = playerZ + dz * proj
                val hitRadius = if (a.kind == ActorKind.ZOMBIE_BRUTE) 1.15f else 0.78f
                val maxHeight = if (a.kind == ActorKind.ZOMBIE_BRUTE) 2.65f else 2.1f
                if (hypot(px - a.x, pz - a.z) <= hitRadius && py in 0f..maxHeight) {
                    bestT = proj
                    hitActor = a
                    isHeadshot = py >= maxHeight * 0.72f
                }
            }

            val endX = playerX + dx * bestT
            val endY = eyeY + dy * bestT
            val endZ = playerZ + dz * bestT
            val isAccent = w.category == WeaponCategory.SNIPER
            tracers += TracerBeam(
                sx = playerX + cos(yaw) * 0.25f,
                sy = eyeY - 0.16f,
                sz = playerZ - sin(yaw) * 0.25f,
                ex = endX, ey = endY, ez = endZ,
                r = if (isAccent) 0.1f else 1.0f,
                g = if (isAccent) 0.92f else 0.74f,
                b = if (isAccent) 1.0f else 0.28f
            )
            if (hitActor != null) {
                val dmg = (w.damage * if (isHeadshot) w.headshotMult else 1f).toInt()
                applyDamageToActor(hitActor, dmg, isHeadshot)
                shotsHit++
                hitMarkerAlpha = 1f
                hitMarkerHeadshot = isHeadshot
                audio.playHitMarker(isHeadshot)
                spawnRingSparks(endX, endY, endZ, 1f, if (isHeadshot) 0.76f else 0.22f, 0.25f, 6)
            } else {
                spawnRingSparks(endX, endY, endZ, 0.95f, 0.85f, 0.65f, 4)
            }
        }
    }

    private fun applyDamageToActor(actor: CombatActor, damage: Int, headshot: Boolean) {
        totalDamage += damage
        val remAfterArmor = if (actor.armor > 0) {
            val absorbed = (damage * 0.5f).toInt().coerceAtMost(actor.armor)
            actor.armor -= absorbed
            damage - absorbed
        } else damage
        actor.hp -= remAfterArmor
        actor.hitFlash = 1f
        ultimateCharge = (ultimateCharge + if (headshot) 0.08f else 0.035f).coerceAtMost(1f)

        if (actor.hp <= 0) {
            actor.hp = 0
            actor.alive = false
            actor.respawnTimer = 4.5f
            kills++
            allyScore++
            if (headshot) headshots++
            if (actor.kind == ActorKind.ZOMBIE_RUNNER || actor.kind == ActorKind.ZOMBIE_BRUTE) {
                zombiesKilled++
            }
            if (mode == GameModeType.BATTLE_ROYALE) {
                brSimulatedRemaining = (brSimulatedRemaining - 1).coerceAtLeast(1)
            }
            val hsTag = if (headshot) " [HEADSHOT]" else ""
            pushKillFeed("YOU eliminated ${actor.name}$hsTag")
            ultimateCharge = (ultimateCharge + 0.14f).coerceAtMost(1f)
            spawnRingSparks(actor.x, 1.2f, actor.z, 1.0f, 0.45f, 0.18f, 12)
        }
    }

    private fun findCrosshairTarget(maxDist: Float): CombatActor? {
        val dx = -sin(yaw) * cos(pitch)
        val dz = -cos(yaw) * cos(pitch)
        return actors.firstOrNull { a ->
            if (!a.alive || a.kind == ActorKind.ALLY_SOLDIER) return@firstOrNull false
            val ox = a.x - playerX
            val oz = a.z - playerZ
            val d = hypot(ox, oz)
            if (d > maxDist || d < 0.5f) return@firstOrNull false
            val dot = (ox / d) * dx + (oz / d) * dz
            dot > 0.965f
        }
    }

    private fun raycastWalls(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float): Float {
        var t = 1f
        while (t < maxDist) {
            val px = ox + dx * t
            val py = oy + dy * t
            val pz = oz + dz * t
            if (py < 0f) return t
            for (b in layout.blocks) {
                if (!b.solid) continue
                if (abs(px - b.x) <= b.sx * 0.5f &&
                    abs(py - b.y) <= b.sy * 0.5f &&
                    abs(pz - b.z) <= b.sz * 0.5f
                ) return t
            }
            t += 0.9f
        }
        return maxDist
    }

    private fun updateActors(dt: Float) {
        val rng = Random((elapsedSec * 60).toInt())
        for (a in actors) {
            if (a.kind == ActorKind.REMOTE_PLAYER) continue
            a.hitFlash = (a.hitFlash - dt * 6f).coerceAtLeast(0f)
            a.slowedTimer = (a.slowedTimer - dt).coerceAtLeast(0f)

            if (!a.alive) {
                if (mode == GameModeType.MULTIPLAYER) {
                    a.respawnTimer -= dt
                    if (a.respawnTimer <= 0f) {
                        val sp = layout.spawnPoints[rng.nextInt(layout.spawnPoints.size)]
                        a.x = sp.first; a.z = sp.second
                        a.hp = a.maxHp; a.armor = 40; a.alive = true
                    }
                }
                continue
            }

            val isEnemy = a.kind != ActorKind.ALLY_SOLDIER
            val targetX = if (isEnemy) playerX else (actors.firstOrNull { it.alive && it.kind == ActorKind.ENEMY_SOLDIER }?.x ?: 0f)
            val targetZ = if (isEnemy) playerZ else (actors.firstOrNull { it.alive && it.kind == ActorKind.ENEMY_SOLDIER }?.z ?: 0f)
            val dx = targetX - a.x
            val dz = targetZ - a.z
            val dist = hypot(dx, dz).coerceAtLeast(0.1f)
            a.yaw = atan2(-dx, -dz)

            val speedMult = if (a.slowedTimer > 0f) 0.42f else 1f
            val moveSpeed = when (a.kind) {
                ActorKind.ZOMBIE_RUNNER -> 5.3f
                ActorKind.ZOMBIE_BRUTE -> 3.6f
                else -> 4.2f
            } * speedMult

            a.aiTimer -= dt
            if (a.aiTimer <= 0f) {
                a.aiTimer = 1.6f + rng.nextFloat() * 1.4f
                a.strafeDir = if (rng.nextBoolean()) 1f else -1f
            }

            val preferredDist = if (a.kind == ActorKind.ZOMBIE_RUNNER || a.kind == ActorKind.ZOMBIE_BRUTE) 1.5f else 15f
            if (dist > preferredDist) {
                a.x += (dx / dist) * moveSpeed * dt
                a.z += (dz / dist) * moveSpeed * dt
                a.movePhase += dt * moveSpeed * 1.6f
            } else if (a.kind == ActorKind.ENEMY_SOLDIER || a.kind == ActorKind.ALLY_SOLDIER) {
                val sx = -dz / dist * a.strafeDir
                val sz = dx / dist * a.strafeDir
                a.x += sx * moveSpeed * 0.55f * dt
                a.z += sz * moveSpeed * 0.55f * dt
                a.movePhase += dt * 4.5f
            }

            val bound = layout.map.mapHalfSize - 3f
            a.x = a.x.coerceIn(-bound, bound)
            a.z = a.z.coerceIn(-bound, bound)

            // Attack player
            if (isEnemy && alive && !droppingIn) {
                a.fireCooldown -= dt
                val isZombie = a.kind == ActorKind.ZOMBIE_RUNNER || a.kind == ActorKind.ZOMBIE_BRUTE
                if (isZombie && dist < 2.2f && a.fireCooldown <= 0f) {
                    a.fireCooldown = if (a.kind == ActorKind.ZOMBIE_BRUTE) 1.3f else 0.85f
                    applyPlayerDamage(if (a.kind == ActorKind.ZOMBIE_BRUTE) 18 else 10)
                } else if (!isZombie && dist < 44f && a.fireCooldown <= 0f) {
                    a.fireCooldown = 1.25f + rng.nextFloat() * 0.9f
                    val inDome = shieldDomeTimer > 0f && hypot(playerX - shieldDomeX, playerZ - shieldDomeZ) < 6f
                    val cloakMiss = cloakTimer > 0f && rng.nextFloat() < 0.72f
                    val pan = ((dx * cos(yaw) - dz * sin(yaw)) / dist).coerceIn(-1f, 1f)
                    val atten = (1f - dist / 52f).coerceIn(0.15f, 0.75f)
                    audio.playWeaponShot(WeaponCategory.ASSAULT_RIFLE, -pan, atten * 0.55f)
                    tracers += TracerBeam(a.x, 1.4f, a.z, playerX, 1.4f, playerZ, 1f, 0.22f, 0.35f, 0.11f)
                    if (!inDome && !cloakMiss && rng.nextFloat() < 0.34f) {
                        applyPlayerDamage(6)
                    }
                }
            }
        }

        // Next wave in Zombie Survival
        if (mode == GameModeType.ZOMBIE_SURVIVAL && actors.none { it.alive }) {
            wave++
            actors.clear()
            hp = (hp + 35).coerceAtMost(hero.maxHp)
            armor = (armor + 25).coerceAtMost(hero.armor)
            spawnZombieWave(5 + wave * 3)
        }
    }

    private fun applyPlayerDamage(rawDmg: Int) {
        if (!alive) return
        damageVignette = (damageVignette + 0.52f).coerceAtMost(1f)
        val afterArmor = if (armor > 0) {
            val absorb = (rawDmg * 0.5f).toInt().coerceAtMost(armor)
            armor -= absorb
            rawDmg - absorb
        } else rawDmg
        hp -= afterArmor
        if (hp <= 0) {
            hp = 0
            alive = false
            deaths++
            enemyScore += 2
            pushKillFeed("YOU were eliminated")
            if (mode == GameModeType.BATTLE_ROYALE || mode == GameModeType.ZOMBIE_SURVIVAL) {
                spectating = true
                finishMatch(victory = false)
            } else {
                respawnTimer = 3.0f
                postBanner("RESPAWNING IN 3s")
            }
        }
    }

    private fun updateCapturePoints(dt: Float) {
        if (mode != GameModeType.MULTIPLAYER || (subMode != "Domination" && subMode != "CTF")) return
        for (cp in layout.capturePoints) {
            val playerInside = alive && hypot(playerX - cp.x, playerZ - cp.z) <= cp.radius
            if (playerInside) {
                cp.progress = (cp.progress + dt * 0.32f).coerceAtMost(1f)
                if (cp.progress >= 1f && cp.owner != 1) {
                    cp.owner = 1
                    allyScore += 5
                    postBanner("ZONE ${cp.label} CAPTURED")
                }
            }
            if (cp.owner == 1 && (elapsedSec * 10).toInt() % 40 == 0 && dt > 0.01f) {
                allyScore++
            }
        }
    }

    private fun collectNearbyLoot() {
        for (c in crates) {
            if (!c.active) continue
            if (hypot(c.x - playerX, c.z - playerZ) < 2.6f) {
                c.active = false
                when (c.kind) {
                    "MEDKIT" -> { hp = (hp + 45).coerceAtMost(hero.maxHp); postBanner("+45 HP MEDKIT") }
                    "ARMOR" -> { armor = (armor + 40).coerceAtMost(hero.armor); postBanner("+40 ARMOR PLATE") }
                    "AMMO" -> { reserves[0] += currentWeapon.magSize * 2; reserves[1] += 30; postBanner("AMMO RESUPPLIED") }
                    "OVERCHARGE" -> { ultimateCharge = (ultimateCharge + 0.35f).coerceAtMost(1f); postBanner("+35% ULTIMATE CHARGE") }
                }
                audio.playReload()
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val ti = tracers.iterator()
        while (ti.hasNext()) {
            val t = ti.next()
            t.life -= dt
            if (t.life <= 0f) ti.remove()
        }
        val si = sparks.iterator()
        while (si.hasNext()) {
            val s = si.next()
            s.x += s.vx * dt; s.y += s.vy * dt; s.z += s.vz * dt
            s.vy -= 9.5f * dt
            s.life -= dt
            if (s.life <= 0f) si.remove()
        }
    }

    private fun spawnRingSparks(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        val rng = Random(count + (elapsedSec * 1000).toInt())
        repeat(count) {
            if (sparks.size > 72) sparks.removeAt(0)
            val ang = rng.nextFloat() * 6.28f
            val spd = 2.5f + rng.nextFloat() * 5.5f
            sparks += ImpactSpark(
                x, y, z,
                cos(ang) * spd, 2.0f + rng.nextFloat() * 4.2f, sin(ang) * spd,
                r, g, b, 0.28f + rng.nextFloat() * 0.25f
            )
        }
    }

    private fun checkModeCompletion() {
        when (mode) {
            GameModeType.BATTLE_ROYALE -> {
                if (actors.none { it.alive } && alive) {
                    brSimulatedRemaining = 1
                    finishMatch(victory = true)
                }
            }
            GameModeType.MULTIPLAYER -> {
                val target = when (subMode) {
                    "Domination" -> 35
                    "FFA" -> 12
                    else -> 18
                }
                if (allyScore >= target) finishMatch(victory = true)
                else if (enemyScore >= target) finishMatch(victory = false)
                else if (elapsedSec >= 180f) finishMatch(victory = allyScore >= enemyScore)
            }
            GameModeType.HERO_ARENA -> {
                if (actors.filter { it.kind == ActorKind.ENEMY_SOLDIER }.none { it.alive }) finishMatch(victory = true)
                else if (kills >= 9) finishMatch(victory = true)
                else if (enemyScore >= 12) finishMatch(victory = false)
            }
            GameModeType.ZOMBIE_SURVIVAL -> {
                if (wave > 6 && actors.none { it.alive }) finishMatch(victory = true)
            }
        }
    }

    fun forceFinishMatch() {
        if (!matchFinished) finishMatch(victory = kills >= 3 || allyScore > enemyScore)
    }

    private fun finishMatch(victory: Boolean) {
        if (matchFinished) return
        matchFinished = true
        audio.playMatchOutcome(victory)
        val placement = when {
            victory -> 1
            mode == GameModeType.BATTLE_ROYALE -> brSimulatedRemaining.coerceIn(2, 50)
            else -> 2
        }
        val acc = if (shotsFired > 0) ((shotsHit.toFloat() / shotsFired) * 100f).toInt().coerceIn(0, 100) else 0
        val xp = (if (victory) 320 else 140) + kills * 45 + headshots * 25 + wave * 20
        val cr = (if (victory) 220 else 95) + kills * 30 + headshots * 18
        val rankDelta = when {
            mode == GameModeType.MULTIPLAYER && subMode == "Ranked" -> if (victory) 38 else -18
            victory -> 24
            else -> 8
        }
        summary = MatchResultSummary(
            victory = victory,
            mode = mode,
            subMode = subMode,
            mapName = map.name,
            placement = placement,
            kills = kills,
            deaths = deaths,
            headshots = headshots,
            damage = totalDamage,
            accuracyPct = acc,
            zombiesKilled = zombiesKilled,
            xpEarned = xp,
            creditsEarned = cr,
            rankDelta = rankDelta
        )
    }

    private fun postBanner(text: String) {
        statusBanner = text
        statusBannerTimer = 2.4f
    }

    private fun pushKillFeed(entry: String) {
        killFeed.addFirst(entry)
        while (killFeed.size > 3) killFeed.removeLast()
    }

    fun snapshotHud(): HudSnapshot {
        val nearVeh = vehicles.any { it.id != inVehicleId && hypot(it.x - playerX, it.z - playerZ) < 4.8f }
        val nearLoot = crates.firstOrNull { it.active && hypot(it.x - playerX, it.z - playerZ) < 4.5f }?.kind
        return HudSnapshot(
            hp = hp, maxHp = hero.maxHp, armor = armor, maxArmor = hero.armor,
            ammoInMag = mags[activeSlot], magSize = currentWeapon.magSize, reserveAmmo = reserves[activeSlot],
            reloading = reloadTimer > 0f,
            reloadProgress = if (reloadTimer > 0f) 1f - (reloadTimer / currentWeapon.reloadSec).coerceIn(0f, 1f) else 0f,
            adsActive = adsBlend > 0.45f,
            weaponName = currentWeapon.name,
            tacticalName = hero.tacticalName,
            tacticalCooldown = tacticalCooldown,
            tacticalMaxCooldown = hero.tacticalCooldownSec,
            ultimateName = hero.ultimateName,
            ultimateCharge = ultimateCharge,
            kills = kills, deaths = deaths,
            allyScore = allyScore, enemyScore = enemyScore,
            aliveCount = if (mode == GameModeType.BATTLE_ROYALE) brSimulatedRemaining else actors.count { it.alive && it.kind != ActorKind.ALLY_SOLDIER },
            wave = wave, zoneRadius = zoneRadius,
            zoneDamageActive = mode == GameModeType.BATTLE_ROYALE && hypot(playerX, playerZ) > zoneRadius,
            droppingIn = droppingIn, dropAltitude = playerY,
            inVehicle = inVehicleId != null, nearVehicle = nearVeh, nearLootLabel = nearLoot,
            hitMarkerAlpha = hitMarkerAlpha, hitMarkerHeadshot = hitMarkerHeadshot,
            damageVignette = damageVignette,
            cloakActive = cloakTimer > 0f,
            overdriveActive = overdriveTimer > 0f,
            shieldDomeActive = shieldDomeTimer > 0f,
            killFeed = killFeed.toList(),
            statusBanner = statusBanner,
            playerX = playerX, playerZ = playerZ, playerYaw = yaw,
            mapHalfSize = layout.map.mapHalfSize,
            minimapEnemies = actors.filter { it.alive && it.kind != ActorKind.ALLY_SOLDIER }.map { it.x to it.z },
            minimapAllies = actors.filter { it.alive && it.kind == ActorKind.ALLY_SOLDIER }.map { it.x to it.z },
            minimapLoot = crates.filter { it.active }.map { it.x to it.z },
            captureStates = layout.capturePoints.map { Triple(it.label, it.owner, it.progress) },
            matchTimeSec = elapsedSec,
            fps = lastFps,
            matchFinished = matchFinished,
            spectating = spectating,
            summary = summary,
            activeScopeReticle = WeaponCatalog.scopeById(scopeId).reticleStyle
        )
    }
}
