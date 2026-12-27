package com.example.game.engine

import com.example.game.data.MapDefinition
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class BoxCollider(
    val x: Float,
    val y: Float,
    val z: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val emissive: Float = 0f,
    val solid: Boolean = true,
    val isAccent: Boolean = false
)

data class WorldTree(
    val x: Float,
    val z: Float,
    val height: Float,
    val radius: Float,
    val trunkR: Float,
    val trunkG: Float,
    val trunkB: Float,
    val leafR: Float,
    val leafG: Float,
    val leafB: Float
)

data class CapturePoint(
    val label: String,
    val x: Float,
    val z: Float,
    val radius: Float = 7.5f,
    var owner: Int = 0, // 0 neutral, 1 alpha(player), -1 bravo(enemy)
    var progress: Float = 0f
)

data class WorldLayout(
    val map: MapDefinition,
    val blocks: List<BoxCollider>,
    val trees: List<WorldTree>,
    val lootSpawns: List<Pair<Float, Float>>,
    val vehicleSpawns: List<Pair<Float, Float>>,
    val capturePoints: List<CapturePoint>,
    val spawnPoints: List<Pair<Float, Float>>
)

object WorldLayoutGenerator {
    fun generate(map: MapDefinition, compactArena: Boolean = false): WorldLayout {
        val seed = map.id.hashCode() + if (compactArena) 77 else 0
        val rng = Random(seed)
        val half = if (compactArena) 38f else map.mapHalfSize
        val blocks = ArrayList<BoxCollider>(180)
        val trees = ArrayList<WorldTree>(64)
        val loot = ArrayList<Pair<Float, Float>>(28)
        val vehicles = ArrayList<Pair<Float, Float>>(6)
        val spawns = ArrayList<Pair<Float, Float>>(16)

        val (b1r, b1g, b1b) = map.buildingPrimaryRgb
        val (b2r, b2g, b2b) = map.buildingSecondaryRgb
        val (ar, ag, ab) = map.accentRgb
        val (rr, rg, rb) = map.roadRgb

        // Perimeter tactical walls / mountain ramparts
        val wallH = when (map.id) {
            "map_snow" -> 11f
            "map_neon" -> 16f
            else -> 7f
        }
        val thick = 3f
        blocks += BoxCollider(0f, wallH * 0.5f, -half - thick * 0.5f, half * 2f + thick * 2f, wallH, thick, b2r, b2g, b2b)
        blocks += BoxCollider(0f, wallH * 0.5f, half + thick * 0.5f, half * 2f + thick * 2f, wallH, thick, b2r, b2g, b2b)
        blocks += BoxCollider(-half - thick * 0.5f, wallH * 0.5f, 0f, thick, wallH, half * 2f, b2r, b2g, b2b)
        blocks += BoxCollider(half + thick * 0.5f, wallH * 0.5f, 0f, thick, wallH, half * 2f, b2r, b2g, b2b)

        // Central cross roads (non-solid visual strips slightly above ground)
        blocks += BoxCollider(0f, 0.02f, 0f, half * 1.96f, 0.04f, 8.5f, rr, rg, rb, solid = false)
        blocks += BoxCollider(0f, 0.025f, 0f, 8.5f, 0.04f, half * 1.96f, rr, rg, rb, solid = false)

        // Central landmark structure
        val midSize = if (compactArena) 4.2f else 6.0f
        blocks += BoxCollider(0f, 1.3f, 0f, midSize, 2.6f, midSize, b2r, b2g, b2b)
        blocks += BoxCollider(0f, 2.75f, 0f, midSize * 1.06f, 0.25f, midSize * 1.06f, ar, ag, ab, emissive = 0.72f, isAccent = true, solid = false)

        // Quadrant compounds & tactical cover
        val rings = if (compactArena) listOf(15f, 26f) else listOf(18f, 36f, 56f, 70f)
        for ((ri, dist) in rings.withIndex()) {
            val count = if (compactArena) 4 + ri * 2 else 6 + ri * 3
            for (i in 0 until count) {
                val angle = (i.toFloat() / count) * Math.PI.toFloat() * 2f + ri * 0.41f
                val bx = cos(angle) * dist + (rng.nextFloat() - 0.5f) * 5f
                val bz = sin(angle) * dist + (rng.nextFloat() - 0.5f) * 5f
                if (abs(bx) < 6f || abs(bz) < 6f) continue // keep main roads clear
                if (abs(bx) > half - 7f || abs(bz) > half - 7f) continue

                val isTall = rng.nextFloat() > (if (compactArena) 0.62f else 0.42f)
                val sx = if (isTall) 5.5f + rng.nextFloat() * 6f else 2.2f + rng.nextFloat() * 4.5f
                val sz = if (isTall) 5.5f + rng.nextFloat() * 6f else 1.4f + rng.nextFloat() * 2.4f
                val sy = if (isTall) {
                    when (map.id) {
                        "map_neon" -> 11f + rng.nextFloat() * 14f
                        "map_desert" -> 7f + rng.nextFloat() * 8f
                        "map_snow" -> 6f + rng.nextFloat() * 7f
                        else -> 5f + rng.nextFloat() * 7f
                    }
                } else 1.6f + rng.nextFloat() * 1.4f

                val shade = 0.88f + rng.nextFloat() * 0.24f
                val colR = (if (isTall) b1r else b2r) * shade
                val colG = (if (isTall) b1g else b2g) * shade
                val colB = (if (isTall) b1b else b2b) * shade
                blocks += BoxCollider(bx, sy * 0.5f, bz, sx, sy, sz, colR.coerceAtMost(1f), colG.coerceAtMost(1f), colB.coerceAtMost(1f))

                // Roofline / neon strip accents
                if (isTall) {
                    val accentEmissive = if (map.id == "map_neon") 0.92f else 0.35f
                    val useAlt = map.id == "map_neon" && i % 2 == 1
                    val tr = if (useAlt) 1.0f else ar
                    val tg = if (useAlt) 0.22f else ag
                    val tb = if (useAlt) 0.46f else ab
                    blocks += BoxCollider(
                        bx, sy - 0.6f, bz, sx + 0.18f, 0.45f, sz + 0.18f,
                        tr, tg, tb, emissive = accentEmissive, isAccent = true, solid = false
                    )
                    if (map.id == "map_snow" && ri == 1 && i % 2 == 0) {
                        // Radar mast
                        blocks += BoxCollider(bx, sy + 2.5f, bz, 0.6f, 5.0f, 0.6f, 0.7f, 0.75f, 0.82f, solid = false)
                        blocks += BoxCollider(bx, sy + 5.0f, bz, 3.2f, 0.45f, 0.5f, ar, ag, ab, emissive = 0.55f, solid = false)
                    }
                }
            }
        }

        // Low waist-high cover barriers along roads
        val coverOffsets = listOf(-12f, 12f, -28f, 28f, -46f, 46f).filter { abs(it) < half - 8f }
        for (o in coverOffsets) {
            blocks += BoxCollider(o, 0.72f, 5.6f, 3.4f, 1.44f, 0.9f, b2r * 1.1f, b2g * 1.1f, b2b * 1.1f)
            blocks += BoxCollider(o, 0.72f, -5.6f, 3.4f, 1.44f, 0.9f, b2r * 1.1f, b2g * 1.1f, b2b * 1.1f)
            blocks += BoxCollider(5.6f, 0.72f, o, 0.9f, 1.44f, 3.4f, b2r * 1.1f, b2g * 1.1f, b2b * 1.1f)
            blocks += BoxCollider(-5.6f, 0.72f, o, 0.9f, 1.44f, 3.4f, b2r * 1.1f, b2g * 1.1f, b2b * 1.1f)
        }

        // Trees / foliage appropriate for biome
        val treeCount = when (map.id) {
            "map_jungle" -> 42
            "map_tropical" -> 34
            "map_snow" -> 22
            "map_desert", "map_industrial" -> 10
            else -> 8
        }
        val (leafR, leafG, leafB) = when (map.id) {
            "map_snow" -> Triple(0.75f, 0.85f, 0.90f)
            "map_desert" -> Triple(0.45f, 0.50f, 0.25f)
            "map_neon" -> Triple(0.08f, 0.65f, 0.72f)
            "map_industrial" -> Triple(0.28f, 0.30f, 0.24f)
            else -> Triple(0.14f, 0.48f, 0.20f)
        }
        for (i in 0 until treeCount) {
            val tx = (rng.nextFloat() * 2f - 1f) * (half - 6f)
            val tz = (rng.nextFloat() * 2f - 1f) * (half - 6f)
            if (abs(tx) < 7f || abs(tz) < 7f) continue
            if (blocks.any { it.solid && abs(tx - it.x) < it.sx * 0.5f + 2.2f && abs(tz - it.z) < it.sz * 0.5f + 2.2f }) continue
            trees += WorldTree(
                x = tx, z = tz,
                height = 4.5f + rng.nextFloat() * 4.5f,
                radius = 1.8f + rng.nextFloat() * 1.3f,
                trunkR = 0.28f, trunkG = 0.20f, trunkB = 0.13f,
                leafR = leafR, leafG = leafG, leafB = leafB
            )
        }

        // Loot crate positions along open corridors
        for (i in 0 until if (compactArena) 8 else 18) {
            val ang = i * 1.7f
            val r = if (compactArena) 10f + (i % 3) * 6f else 14f + (i % 5) * 11f
            val lx = cos(ang) * r
            val lz = sin(ang) * r
            if (!blocks.any { it.solid && abs(lx - it.x) < it.sx * 0.5f + 1.5f && abs(lz - it.z) < it.sz * 0.5f + 1.5f }) {
                loot += lx to lz
            }
        }

        // Vehicle spawns on wide open-world road axes
        if (!compactArena) {
            vehicles += 0f to 22f
            vehicles += 24f to 0f
            vehicles += -28f to 0f
            vehicles += 0f to -30f
        }

        // Capture points for Domination / Core Control / CTF
        val capturePoints = listOf(
            CapturePoint("A", -half * 0.42f, -half * 0.34f),
            CapturePoint("B", 0f, 0f),
            CapturePoint("C", half * 0.42f, half * 0.34f)
        )

        // Safe spawn ring
        val spawnR = half * 0.62f
        for (i in 0 until 12) {
            val ang = (i / 12f) * Math.PI.toFloat() * 2f
            val sx = cos(ang) * spawnR
            val sz = sin(ang) * spawnR
            spawns += sx to sz
        }

        return WorldLayout(map, blocks, trees, loot, vehicles, capturePoints, spawns)
    }
}
