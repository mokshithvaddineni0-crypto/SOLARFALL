package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.data.GraphicsQuality
import com.example.game.data.HeroDefinition
import com.example.game.data.MapDefinition
import com.example.game.data.WeaponCatalog
import com.example.game.data.WeaponCategory
import com.example.game.data.WeaponDefinition
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hardware-accelerated OpenGL ES 2.0 3D Renderer powering BOTH:
 * 1. Full real-time first-person combat world (Match Mode)
 * 2. Rotating 3D Hero & Weapon pedestal inside the Main Lobby (Showcase Mode)
 */
class BattleverseGlRenderer(
    private val simulation: GameSimulation? = null,
    private val onHudTick: ((HudSnapshot) -> Unit)? = null
) : GLSurfaceView.Renderer {

    @Volatile var showcaseHero: HeroDefinition? = null
    @Volatile var showcaseWeapon: WeaponDefinition? = null
    @Volatile var showcaseSkinHex: Long = 0xFF232B38
    @Volatile var showcaseAccentHex: Long = 0xFF00E5FF
    @Volatile var showcaseMap: MapDefinition? = null
    @Volatile var showcaseGraphics: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var showcaseYawOffset: Float = 0f

    private var program = 0
    private var uMvp = 0
    private var uModel = 0
    private var uColor = 0
    private var uSunDir = 0
    private var uSunColor = 0
    private var uSkyColor = 0
    private var uFogColor = 0
    private var uFogDensity = 0
    private var uCameraPos = 0
    private var uEmissive = 0
    private var uRimStrength = 0
    private var uAlpha = 0
    private var uSpecular = 0
    private var aPos = 0
    private var aNorm = 0

    private lateinit var cubeMesh: GlMesh
    private lateinit var cylinderMesh: GlMesh
    private lateinit var discMesh: GlMesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var widthPx = 1280
    private var heightPx = 720
    private var lastFrameNs = System.nanoTime()
    private var hudAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var showcaseTime = 0f

    private val weatherSeeds = FloatArray(240 * 3).apply {
        val rng = Random(42)
        for (i in indices step 3) {
            this[i] = (rng.nextFloat() * 2f - 1f) * 32f
            this[i + 1] = rng.nextFloat() * 18f
            this[i + 2] = (rng.nextFloat() * 2f - 1f) * 32f
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = GlMeshUtils.createProgram(GlMeshUtils.VERTEX_SHADER, GlMeshUtils.FRAGMENT_SHADER)
        uMvp = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uSunDir = GLES20.glGetUniformLocation(program, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(program, "uSunColor")
        uSkyColor = GLES20.glGetUniformLocation(program, "uSkyColor")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uRimStrength = GLES20.glGetUniformLocation(program, "uRimStrength")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        uSpecular = GLES20.glGetUniformLocation(program, "uSpecular")
        aPos = GLES20.glGetAttribLocation(program, "aPosition")
        aNorm = GLES20.glGetAttribLocation(program, "aNormal")

        cubeMesh = GlMeshUtils.buildCube()
        cylinderMesh = GlMeshUtils.buildOpenCylinder(28)
        discMesh = GlMeshUtils.buildDisc(28)

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        widthPx = width.coerceAtLeast(1)
        heightPx = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, widthPx, heightPx)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        fpsAccum += dt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 144)
            fpsAccum = 0f
            fpsFrames = 0
        }

        val sim = simulation
        if (sim != null) {
            sim.step(dt, currentFps)
            renderMatchScene(sim)
            hudAccum += dt
            if (hudAccum >= 0.05f) {
                hudAccum = 0f
                onHudTick?.invoke(sim.snapshotHud())
            }
        } else {
            showcaseTime += dt
            renderShowcaseScene()
        }
    }

    private fun renderShowcaseScene() {
        val hero = showcaseHero ?: return
        val map = showcaseMap ?: return
        val g = showcaseGraphics

        val (hr, hg, hb) = Triple(0.04f, 0.07f, 0.13f)
        GLES20.glClearColor(hr, hg, hb, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        val aspect = widthPx.toFloat() / heightPx.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.2f, 80f)
        val camX = 0f
        val camY = 2.05f
        val camZ = 4.9f
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, 0f, 1.15f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        setSceneUniforms(
            sunDir = floatArrayOf(0.55f, 0.85f, 0.65f),
            sunR = map.sunColorRgb.first, sunG = map.sunColorRgb.second, sunB = map.sunColorRgb.third,
            skyR = 0.14f, skyG = 0.30f, skyB = 0.48f,
            fogR = hr, fogG = hg, fogB = hb,
            fogDensity = 0.04f,
            camX = camX, camY = camY, camZ = camZ,
            rim = g.rimLightStrength.coerceAtLeast(0.65f)
        )

        // Basalt rotating pedestal & glowing accent ring
        drawDisc(0f, -0.02f, 0f, 1.65f, 0.09f, 0.13f, 0.20f, 0f, 1f, 0.65f)
        drawCylinder(0f, 0.02f, 0f, 1.68f, 0.06f, 1.68f, hexR(showcaseAccentHex), hexG(showcaseAccentHex), hexB(showcaseAccentHex), 0.9f, 0.9f)
        drawCylinder(0f, 0.06f, 0f, 2.25f, 0.03f, 2.25f, 1.0f, 0.42f, 0.17f, 0.85f, 0.45f)

        // Distant holographic backdrop columns
        for (i in -3..3) {
            if (i == 0) continue
            drawBox(i * 2.8f, 2.4f, -6.8f, 0.65f, 5.2f, 0.65f, 0.08f, 0.12f, 0.20f, 0f, 1f, 0.35f)
            drawBox(i * 2.8f, 2.4f, -6.4f, 0.1f, 4.4f, 0.1f, hexR(showcaseAccentHex), hexG(showcaseAccentHex), hexB(showcaseAccentHex), 0.9f, 0.8f)
        }

        // Character mesh rotating smoothly
        val rotDeg = (showcaseTime * 24f) + showcaseYawOffset * 0.45f
        val pR = hexR(hero.primaryColorHex)
        val pG = hexG(hero.primaryColorHex)
        val pB = hexB(hero.primaryColorHex)
        val aR = hexR(hero.accentColorHex)
        val aG = hexG(hero.accentColorHex)
        val aB = hexB(hero.accentColorHex)
        drawArticulatedHero(0f, 0f, 0f, Math.toRadians(rotDeg.toDouble()).toFloat(), showcaseTime * 1.4f, pR, pG, pB, aR, aG, aB, 0f, 1.15f, showcaseWeapon)
    }

    private fun renderMatchScene(sim: GameSimulation) {
        val map = sim.map
        val g = sim.graphics
        val (hr, hg, hb) = map.skyHorizonRgb
        val (sr, sg, sb) = map.skyTopRgb
        GLES20.glClearColor(hr, hg, hb, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        val scope = WeaponCatalog.scopeById(sim.scopeId)
        val targetAdsFov = minOf(sim.currentWeapon.adsZoomFov, scope.zoomFov)
        val baseFov = 70f + (if (sim.slideTimer > 0f) 7f else 0f) + (if (sim.overdriveTimer > 0f) 5f else 0f)
        val fov = baseFov + (targetAdsFov - baseFov) * sim.adsBlend
        val aspect = widthPx.toFloat() / heightPx.toFloat()
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.12f, g.drawDistance)

        val eyeY = sim.playerY + (if (sim.crouching) 1.12f else 1.72f) + sin(sim.weaponBobPhase) * 0.045f
        val camYaw = sim.yaw
        val camPitch = (sim.pitch + sim.recoilPitch).coerceIn(-1.25f, 1.25f)
        val lookX = sim.playerX - sin(camYaw) * cos(camPitch) * 10f
        val lookY = eyeY + sin(camPitch) * 10f
        val lookZ = sim.playerZ - cos(camYaw) * cos(camPitch) * 10f
        Matrix.setLookAtM(viewMatrix, 0, sim.playerX, eyeY, sim.playerZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val flashBoost = sim.muzzleFlash * 0.45f
        setSceneUniforms(
            sunDir = floatArrayOf(0.45f, 0.78f, 0.42f),
            sunR = (map.sunColorRgb.first + flashBoost).coerceAtMost(1.4f),
            sunG = (map.sunColorRgb.second + flashBoost * 0.7f).coerceAtMost(1.4f),
            sunB = (map.sunColorRgb.third + flashBoost * 0.3f).coerceAtMost(1.4f),
            skyR = sr, skyG = sg, skyB = sb,
            fogR = hr, fogG = hg, fogB = hb,
            fogDensity = g.fogDensity,
            camX = sim.playerX, camY = eyeY, camZ = sim.playerZ,
            rim = g.rimLightStrength
        )

        // Ground plane & water shimmer
        val half = map.mapHalfSize * 1.4f
        drawBox(0f, -0.25f, 0f, half * 2f, 0.5f, half * 2f, map.groundRgb.first, map.groundRgb.second, map.groundRgb.third, 0f, 1f, 0.08f)
        if (map.waterEnabled) {
            val wave = sin(sim.elapsedSec * 2.1f) * 0.05f
            drawBox(0f, -0.04f + wave, map.mapHalfSize * 0.72f, half * 1.8f, 0.06f, 22f, map.waterRgb.first, map.waterRgb.second, map.waterRgb.third, 0.25f, 0.85f, 0.9f)
        }

        // Sun glow orb
        drawBox(-65f, 52f, -65f, 8f, 8f, 8f, map.sunColorRgb.first, map.sunColorRgb.second, map.sunColorRgb.third, 1.0f, 0.92f)

        // World blocks / buildings / cover
        for (b in sim.layout.blocks) {
            drawBox(b.x, b.y, b.z, b.sx, b.sy, b.sz, b.r, b.g, b.b, b.emissive, 1f, if (b.isAccent) 0.8f else 0.22f)
        }

        // Trees
        for (t in sim.layout.trees) {
            drawBox(t.x, t.height * 0.35f, t.z, 0.55f, t.height * 0.7f, 0.55f, t.trunkR, t.trunkG, t.trunkB, 0f, 1f, 0.05f)
            drawBox(t.x, t.height * 0.8f, t.z, t.radius * 1.7f, t.radius * 1.15f, t.radius * 1.7f, t.leafR, t.leafG, t.leafB, 0f, 1f, 0.1f)
            drawBox(t.x, t.height * 1.06f, t.z, t.radius * 1.1f, t.radius * 0.75f, t.radius * 1.1f, t.leafR * 1.12f, t.leafG * 1.12f, t.leafB * 1.12f, 0f, 1f, 0.12f)
        }

        // Capture point rings (Domination / CTF)
        for (cp in sim.layout.capturePoints) {
            val cr = if (cp.owner == 1) 0.0f else if (cp.owner == -1) 1.0f else 1.0f
            val cg = if (cp.owner == 1) 0.90f else if (cp.owner == -1) 0.22f else 0.75f
            val cb = if (cp.owner == 1) 1.0f else if (cp.owner == -1) 0.36f else 0.25f
            drawCylinder(cp.x, 0.25f, cp.z, cp.radius, 0.35f, cp.radius, cr, cg, cb, 0.85f, 0.5f)
        }

        // Loot crates
        for (c in sim.crates) {
            if (!c.active) continue
            val bob = sin(sim.elapsedSec * 3.5f + c.id) * 0.12f
            val (cr, cg, cb) = when (c.kind) {
                "MEDKIT" -> Triple(0.14f, 0.92f, 0.56f)
                "ARMOR" -> Triple(0.0f, 0.85f, 1.0f)
                "OVERCHARGE" -> Triple(0.65f, 0.42f, 1.0f)
                else -> Triple(1.0f, 0.76f, 0.22f)
            }
            drawBox(c.x, 0.48f + bob, c.z, 0.85f, 0.72f, 0.85f, 0.14f, 0.18f, 0.25f, 0.1f, 1f, 0.5f)
            drawBox(c.x, 0.55f + bob, c.z, 0.94f, 0.18f, 0.94f, cr, cg, cb, 0.95f, 0.95f)
        }

        // Vehicles (tactical buggy)
        for (v in sim.vehicles) {
            drawVehicle(v.x, v.z, v.yaw)
        }

        // Actors (soldiers, heroes, zombies)
        for (a in sim.actors) {
            if (!a.alive) continue
            val scale = if (a.kind == ActorKind.ZOMBIE_BRUTE) 1.38f else 1.0f
            val isZombie = a.kind == ActorKind.ZOMBIE_RUNNER || a.kind == ActorKind.ZOMBIE_BRUTE
            val pr = when {
                a.hitFlash > 0.25f -> 1f
                isZombie -> if (a.kind == ActorKind.ZOMBIE_BRUTE) 0.28f else 0.22f
                a.kind == ActorKind.ALLY_SOLDIER -> 0.10f
                else -> hexR(a.hero.primaryColorHex)
            }
            val pg = when {
                a.hitFlash > 0.25f -> 0.92f
                isZombie -> if (a.kind == ActorKind.ZOMBIE_BRUTE) 0.42f else 0.52f
                a.kind == ActorKind.ALLY_SOLDIER -> 0.58f
                else -> hexG(a.hero.primaryColorHex)
            }
            val pb = when {
                a.hitFlash > 0.25f -> 0.88f
                isZombie -> 0.24f
                a.kind == ActorKind.ALLY_SOLDIER -> 0.88f
                else -> hexB(a.hero.primaryColorHex)
            }
            val ar = if (isZombie) 0.95f else if (a.kind == ActorKind.ALLY_SOLDIER) 0f else 1.0f
            val ag = if (isZombie) 0.15f else if (a.kind == ActorKind.ALLY_SOLDIER) 0.9f else 0.25f
            val ab = if (isZombie) 0.22f else if (a.kind == ActorKind.ALLY_SOLDIER) 1f else 0.35f

            // Ground contact shadow
            if (g.shadowDetail > 0.1f) {
                drawDisc(a.x, 0.04f, a.z, 0.72f * scale, 0.02f, 0.03f, 0.04f, 0f, 0.42f * g.shadowDetail, 0f)
            }
            drawArticulatedHero(a.x, a.y, a.z, a.yaw, a.movePhase, pr, pg, pb, ar, ag, ab, a.hitFlash, scale, null)
        }

        // Shrinking BR Safe Zone dome
        if (sim.mode == com.example.game.data.GameModeType.BATTLE_ROYALE) {
            drawCylinder(0f, 18f, 0f, sim.zoneRadius, 36f, sim.zoneRadius, 0.0f, 0.88f, 1.0f, 0.95f, 0.22f)
        }

        // Active tactical shield dome
        if (sim.shieldDomeTimer > 0f) {
            drawCylinder(sim.shieldDomeX, 2.2f, sim.shieldDomeZ, 6.0f, 4.4f, 6.0f, 0.0f, 0.90f, 1.0f, 0.95f, 0.26f)
        }

        // Orbital strike sky beam
        if (sim.orbitalFlash > 0f) {
            val a = (sim.orbitalFlash / 1.6f).coerceIn(0f, 1f)
            drawCylinder(sim.orbitalX, 22f, sim.orbitalZ, 3.2f * a + 1.2f, 44f, 3.2f * a + 1.2f, 1.0f, 0.58f, 0.15f, 1.0f, 0.75f * a)
        }

        // Bullet tracers & sparks
        for (t in sim.tracers) {
            val mx = (t.sx + t.ex) * 0.5f; val my = (t.sy + t.ey) * 0.5f; val mz = (t.sz + t.ez) * 0.5f
            val dx = t.ex - t.sx; val dy = t.ey - t.sy; val dz = t.ez - t.sz
            val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
            drawOrientedBeam(mx, my, mz, dx, dy, dz, len, t.r, t.g, t.b, (t.life / 0.14f).coerceIn(0f, 1f))
        }
        for (sp in sim.sparks) {
            drawBox(sp.x, sp.y, sp.z, 0.16f, 0.16f, 0.16f, sp.r, sp.g, sp.b, 0.95f, (sp.life * 2.5f).coerceIn(0f, 1f))
        }

        // Weather particles
        if (g.weatherParticles > 0) {
            val (wr, wg, wb) = when (map.weather) {
                com.example.game.data.WeatherType.BLIZZARD_SNOW -> Triple(0.92f, 0.96f, 1.0f)
                com.example.game.data.WeatherType.NEON_RAIN -> Triple(0.35f, 0.85f, 1.0f)
                com.example.game.data.WeatherType.SAND_HAZE -> Triple(0.92f, 0.72f, 0.45f)
                else -> Triple(0.90f, 0.90f, 0.85f)
            }
            val count = g.weatherParticles.coerceAtMost(240)
            for (i in 0 until count) {
                val base = i * 3
                val wx = sim.playerX + ((weatherSeeds[base] + sim.elapsedSec * 2.2f + 32f) % 64f) - 32f
                val wy = ((weatherSeeds[base + 1] - sim.elapsedSec * 5.8f) % 18f + 18f) % 18f
                val wz = sim.playerZ + weatherSeeds[base + 2]
                val sy = if (map.weather == com.example.game.data.WeatherType.NEON_RAIN) 0.55f else 0.12f
                drawBox(wx, wy, wz, 0.06f, sy, 0.06f, wr, wg, wb, 0.8f, 0.45f)
            }
        }

        // First-person 3D weapon viewmodel
        if (!sim.droppingIn && sim.adsBlend < 0.78f && sim.alive) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            renderWeaponViewmodel(sim)
        }
    }

    private fun renderWeaponViewmodel(sim: GameSimulation) {
        val w = sim.currentWeapon
        val bobX = cos(sim.weaponBobPhase * 0.5f) * 0.025f * (1f - sim.adsBlend)
        val bobY = sin(sim.weaponBobPhase) * 0.022f * (1f - sim.adsBlend)
        val kickZ = sim.weaponKick * 0.09f
        val reloadDip = if (sim.reloadTimer > 0f) -0.22f * sin((sim.reloadTimer / w.reloadSec) * 3.14f) else 0f
        val inspectRoll = if (sim.inspectTimer > 0f) sin(sim.inspectTimer * 4.5f) * 28f else 0f

        // Camera-space viewmodel rendered using identity view matrix
        Matrix.setIdentityM(viewMatrix, 0)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val xOff = 0.28f * (1f - sim.adsBlend) + bobX
        val yOff = -0.24f + sim.adsBlend * 0.08f + bobY + reloadDip
        val zOff = -0.58f + kickZ

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, xOff, yOff, zOff)
        Matrix.rotateM(modelMatrix, 0, sim.weaponKick * 9f, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, inspectRoll, 0f, 0f, 1f)

        val br = hexR(w.bodyColorHex)
        val bg = hexG(w.bodyColorHex)
        val bb = hexB(w.bodyColorHex)
        val ar = hexR(w.accentColorHex)
        val ag = hexG(w.accentColorHex)
        val ab = hexB(w.accentColorHex)

        if (w.category == WeaponCategory.MELEE) {
            drawChildBox(0f, 0f, -0.05f, 0.045f, 0.09f, 0.55f, br, bg, bb, 0.1f, 0.85f)
            drawChildBox(0f, 0.04f, -0.18f, 0.02f, 0.03f, 0.42f, ar, ag, ab, 0.95f, 0.95f)
        } else {
            val length = when (w.category) {
                WeaponCategory.SNIPER -> 0.88f
                WeaponCategory.LMG -> 0.72f
                WeaponCategory.PISTOL -> 0.36f
                else -> 0.58f
            }
            // Main receiver
            drawChildBox(0f, 0f, 0f, 0.085f, 0.11f, length * 0.65f, br, bg, bb, 0f, 0.7f)
            // Barrel
            drawChildBox(0f, 0.02f, -length * 0.45f, 0.04f, 0.04f, length * 0.55f, 0.15f, 0.17f, 0.21f, 0f, 0.9f)
            // Accent rail & optic housing
            drawChildBox(0f, 0.068f, -0.04f, 0.05f, 0.035f, 0.16f, ar, ag, ab, 0.65f, 0.9f)
            // Magazine
            drawChildBox(0f, -0.095f, -0.02f, 0.045f, 0.12f, 0.075f, 0.12f, 0.14f, 0.18f, 0f, 0.5f)
            // Muzzle flash burst
            if (sim.muzzleFlash > 0.12f) {
                val ms = 0.09f + sim.muzzleFlash * 0.12f
                drawChildBox(0f, 0.02f, -length * 0.75f, ms, ms, ms * 1.4f, 1.0f, 0.75f, 0.22f, 1.0f, 0.9f)
            }
        }
    }

    private fun drawArticulatedHero(
        x: Float, y: Float, z: Float, yaw: Float, phase: Float,
        pr: Float, pg: Float, pb: Float,
        ar: Float, ag: Float, ab: Float,
        hitFlash: Float, scale: Float, weapon: WeaponDefinition?
    ) {
        val swing = sin(phase) * 26f
        val degYaw = Math.toDegrees(yaw.toDouble()).toFloat()

        // Legs
        drawLocalPart(x, y, z, degYaw, -0.18f * scale, 0.42f * scale, 0f, swing, 0.22f * scale, 0.82f * scale, 0.24f * scale, pr * 0.72f, pg * 0.72f, pb * 0.72f, 0f)
        drawLocalPart(x, y, z, degYaw, 0.18f * scale, 0.42f * scale, 0f, -swing, 0.22f * scale, 0.82f * scale, 0.24f * scale, pr * 0.72f, pg * 0.72f, pb * 0.72f, 0f)
        // Armored Torso
        drawLocalPart(x, y, z, degYaw, 0f, 1.18f * scale, 0f, 0f, 0.62f * scale, 0.74f * scale, 0.36f * scale, pr, pg, pb, hitFlash * 0.6f)
        // Chest energy core
        drawLocalPart(x, y, z, degYaw, 0f, 1.24f * scale, -0.19f * scale, 0f, 0.22f * scale, 0.22f * scale, 0.06f * scale, ar, ag, ab, 0.95f)
        // Shoulder pauldrons
        drawLocalPart(x, y, z, degYaw, -0.44f * scale, 1.44f * scale, 0f, 0f, 0.24f * scale, 0.24f * scale, 0.32f * scale, ar, ag, ab, 0.22f)
        drawLocalPart(x, y, z, degYaw, 0.44f * scale, 1.44f * scale, 0f, 0f, 0.24f * scale, 0.24f * scale, 0.32f * scale, ar, ag, ab, 0.22f)
        // Arms
        drawLocalPart(x, y, z, degYaw, -0.46f * scale, 1.06f * scale, 0f, -swing * 0.8f, 0.2f * scale, 0.62f * scale, 0.2f * scale, pr * 0.85f, pg * 0.85f, pb * 0.85f, 0f)
        drawLocalPart(x, y, z, degYaw, 0.46f * scale, 1.06f * scale, -0.10f * scale, if (weapon != null) 42f else swing * 0.8f, 0.2f * scale, 0.62f * scale, 0.2f * scale, pr * 0.85f, pg * 0.85f, pb * 0.85f, 0f)
        // Helmet & Visor
        drawLocalPart(x, y, z, degYaw, 0f, 1.76f * scale, 0f, 0f, 0.38f * scale, 0.38f * scale, 0.38f * scale, pr * 0.9f, pg * 0.9f, pb * 0.9f, 0f)
        drawLocalPart(x, y, z, degYaw, 0f, 1.78f * scale, -0.20f * scale, 0f, 0.30f * scale, 0.11f * scale, 0.05f * scale, ar, ag, ab, 0.98f)
        // Showcase weapon
        if (weapon != null) {
            drawLocalPart(x, y, z, degYaw, 0.42f * scale, 1.12f * scale, -0.45f * scale, 0f, 0.12f, 0.16f, 0.72f, hexR(weapon.bodyColorHex), hexG(weapon.bodyColorHex), hexB(weapon.bodyColorHex), 0.1f)
            drawLocalPart(x, y, z, degYaw, 0.42f * scale, 1.22f * scale, -0.48f * scale, 0f, 0.06f, 0.05f, 0.36f, hexR(weapon.accentColorHex), hexG(weapon.accentColorHex), hexB(weapon.accentColorHex), 0.85f)
        }
    }

    private fun drawVehicle(x: Float, z: Float, yaw: Float) {
        val deg = Math.toDegrees(yaw.toDouble()).toFloat()
        drawLocalPart(x, 0f, z, deg, 0f, 0.62f, 0f, 0f, 2.0f, 0.75f, 3.6f, 0.22f, 0.26f, 0.31f, 0f)
        drawLocalPart(x, 0f, z, deg, 0f, 1.22f, 0.25f, 0f, 1.6f, 0.62f, 1.55f, 0.12f, 0.16f, 0.22f, 0.1f)
        // Headlights
        drawLocalPart(x, 0f, z, deg, -0.68f, 0.68f, -1.82f, 0f, 0.32f, 0.16f, 0.08f, 1.0f, 0.92f, 0.65f, 0.98f)
        drawLocalPart(x, 0f, z, deg, 0.68f, 0.68f, -1.82f, 0f, 0.32f, 0.16f, 0.08f, 1.0f, 0.92f, 0.65f, 0.98f)
        // Wheels
        val wx = floatArrayOf(-1.08f, 1.08f, -1.08f, 1.08f)
        val wz = floatArrayOf(-1.15f, -1.15f, 1.15f, 1.15f)
        for (i in 0..3) {
            drawLocalPart(x, 0f, z, deg, wx[i], 0.36f, wz[i], 0f, 0.36f, 0.72f, 0.72f, 0.07f, 0.07f, 0.08f, 0f)
        }
    }

    private fun drawLocalPart(
        baseX: Float, baseY: Float, baseZ: Float, yawDeg: Float,
        ox: Float, oy: Float, oz: Float, tiltX: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float, emissive: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, baseX, baseY, baseZ)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, ox, oy, oz)
        if (tiltX != 0f) Matrix.rotateM(modelMatrix, 0, tiltX, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(cubeMesh, r, g, b, emissive, 1f, 0.45f)
    }

    private fun drawChildBox(
        ox: Float, oy: Float, oz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float, spec: Float
    ) {
        val child = FloatArray(16)
        Matrix.translateM(child, 0, modelMatrix, 0, ox, oy, oz)
        Matrix.scaleM(child, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, child, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, child, 0)
        GLES20.glUniform3f(uColor, r, g, b)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uAlpha, 1f)
        GLES20.glUniform1f(uSpecular, spec)
        submitMesh(cubeMesh)
    }

    private fun drawOrientedBeam(
        mx: Float, my: Float, mz: Float,
        dx: Float, dy: Float, dz: Float,
        len: Float, r: Float, g: Float, b: Float, alpha: Float
    ) {
        val yawDeg = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, mx, my, mz)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.06f, 0.06f, len)
        drawMesh(cubeMesh, r, g, b, 1f, alpha, 0f)
    }

    private fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f, alpha: Float = 1f, spec: Float = 0.2f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(cubeMesh, r, g, b, emissive, alpha, spec)
    }

    private fun drawCylinder(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float, alpha: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(cylinderMesh, r, g, b, emissive, alpha, 0.2f)
    }

    private fun drawDisc(
        x: Float, y: Float, z: Float,
        radius: Float, r: Float, g: Float, b: Float,
        emissive: Float, alpha: Float, spec: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius)
        drawMesh(discMesh, r, g, b, emissive, alpha, spec)
    }

    private fun drawMesh(mesh: GlMesh, r: Float, g: Float, b: Float, emissive: Float, alpha: Float, spec: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform3f(uColor, r, g, b)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uAlpha, alpha)
        GLES20.glUniform1f(uSpecular, spec)
        submitMesh(mesh)
    }

    private fun submitMesh(mesh: GlMesh) {
        mesh.vertexBuffer.position(0)
        mesh.normalBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, mesh.vertexBuffer)
        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, 0, mesh.normalBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNorm)
    }

    private fun setSceneUniforms(
        sunDir: FloatArray,
        sunR: Float, sunG: Float, sunB: Float,
        skyR: Float, skyG: Float, skyB: Float,
        fogR: Float, fogG: Float, fogB: Float,
        fogDensity: Float,
        camX: Float, camY: Float, camZ: Float,
        rim: Float
    ) {
        GLES20.glUniform3f(uSunDir, sunDir[0], sunDir[1], sunDir[2])
        GLES20.glUniform3f(uSunColor, sunR, sunG, sunB)
        GLES20.glUniform3f(uSkyColor, skyR, skyG, skyB)
        GLES20.glUniform3f(uFogColor, fogR, fogG, fogB)
        GLES20.glUniform1f(uFogDensity, fogDensity)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)
        GLES20.glUniform1f(uRimStrength, rim)
    }

    private fun hexR(hex: Long): Float = ((hex shr 16) and 0xFF) / 255f
    private fun hexG(hex: Long): Float = ((hex shr 8) and 0xFF) / 255f
    private fun hexB(hex: Long): Float = (hex and 0xFF) / 255f
}
