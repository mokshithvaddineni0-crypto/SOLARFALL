package com.example.game.data

enum class GraphicsQuality(
    val label: String,
    val fogDensity: Float,
    val drawDistance: Float,
    val weatherParticles: Int,
    val rimLightStrength: Float,
    val shadowDetail: Float,
    val targetFps: Int,
    val renderScale: Float,
    val bloomStrength: Float
) {
    LOW("LOW", 0.022f, 88f, 0, 0.15f, 0.0f, 30, 0.72f, 0.0f),
    MEDIUM("MEDIUM", 0.017f, 118f, 45, 0.35f, 0.4f, 45, 0.85f, 0.2f),
    HIGH("HIGH", 0.013f, 148f, 95, 0.55f, 0.7f, 60, 1.0f, 0.45f),
    ULTRA("ULTRA", 0.010f, 185f, 160, 0.78f, 0.9f, 60, 1.0f, 0.72f),
    EPIC("EPIC", 0.008f, 225f, 240, 1.0f, 1.0f, 90, 1.0f, 1.0f);

    companion object {
        fun fromName(name: String?): GraphicsQuality =
            entries.firstOrNull { it.name == name } ?: HIGH
    }
}

enum class HeroRole(val label: String) {
    ASSAULT("Assault"),
    VANGUARD("Vanguard"),
    RECON("Recon"),
    SUPPORT("Support"),
    SPECIALIST("Specialist")
}

enum class AbilityType {
    SHIELD_DOME,
    DASH_BURST,
    HEAL_PULSE,
    EMP_BLAST,
    OVERDRIVE_FIRE,
    CRYO_SLAM,
    SHADOW_CLOAK,
    ORBITAL_STRIKE,
    SHOCK_NOVA,
    GRAPPLE_SURGE
}

data class HeroDefinition(
    val id: String,
    val name: String,
    val role: HeroRole,
    val tagline: String,
    val maxHp: Int,
    val armor: Int,
    val moveSpeed: Float,
    val primaryColorHex: Long,
    val accentColorHex: Long,
    val tacticalName: String,
    val tacticalType: AbilityType,
    val tacticalCooldownSec: Float,
    val ultimateName: String,
    val ultimateType: AbilityType,
    val voiceLine: String,
    val unlockCost: Int,
    val starter: Boolean = false
)

enum class WeaponCategory(val label: String) {
    ASSAULT_RIFLE("AR"),
    SNIPER("Sniper"),
    SHOTGUN("Shotgun"),
    SMG("SMG"),
    PISTOL("Pistol"),
    LMG("LMG"),
    MELEE("Melee")
}

data class WeaponDefinition(
    val id: String,
    val name: String,
    val category: WeaponCategory,
    val damage: Int,
    val headshotMult: Float,
    val fireRateRps: Float,
    val magSize: Int,
    val reloadSec: Float,
    val recoilKick: Float,
    val spreadDeg: Float,
    val rangeMeters: Float,
    val pellets: Int = 1,
    val adsZoomFov: Float = 46f,
    val bodyColorHex: Long,
    val accentColorHex: Long,
    val unlockCost: Int,
    val starter: Boolean = false
)

enum class WeatherType {
    SAND_HAZE,
    TROPICAL_BREEZE,
    NEON_RAIN,
    BLIZZARD_SNOW,
    INDUSTRIAL_ASH,
    JUNGLE_MIST
}

data class MapDefinition(
    val id: String,
    val name: String,
    val subtitle: String,
    val weather: WeatherType,
    val skyTopRgb: Triple<Float, Float, Float>,
    val skyHorizonRgb: Triple<Float, Float, Float>,
    val sunColorRgb: Triple<Float, Float, Float>,
    val groundRgb: Triple<Float, Float, Float>,
    val roadRgb: Triple<Float, Float, Float>,
    val buildingPrimaryRgb: Triple<Float, Float, Float>,
    val buildingSecondaryRgb: Triple<Float, Float, Float>,
    val accentRgb: Triple<Float, Float, Float>,
    val waterEnabled: Boolean,
    val waterRgb: Triple<Float, Float, Float>,
    val mapHalfSize: Float,
    val drawableResName: String
)

enum class GameModeType(
    val label: String,
    val shortCode: String,
    val description: String,
    val defaultPlayers: Int,
    val subModes: List<String>
) {
    BATTLE_ROYALE(
        label = "Battle Royale",
        shortCode = "BR",
        description = "50-combatant survival, loot crates, shrinking safe zone, tactical vehicles & aerial drop-in.",
        defaultPlayers = 50,
        subModes = listOf("Solo", "Duo", "Squad")
    ),
    MULTIPLAYER(
        label = "Multiplayer",
        shortCode = "MP",
        description = "Fast tactical gunplay with respawns, capture zones, flags, and ranked MMR.",
        defaultPlayers = 10,
        subModes = listOf("TDM", "FFA", "Domination", "CTF", "Ranked")
    ),
    HERO_ARENA(
        label = "Hero Arena",
        shortCode = "3v3",
        description = "High-energy 3v3 hero skirmish built around tactical abilities and ultimate synergy.",
        defaultPlayers = 6,
        subModes = listOf("Elimination", "Core Control")
    ),
    ZOMBIE_SURVIVAL(
        label = "Zombie Survival",
        shortCode = "ZM",
        description = "Endless cooperative survival waves against infected runners, brutes, and spitters.",
        defaultPlayers = 4,
        subModes = listOf("Outbreak", "Hardcore")
    )
}

data class ScopeOption(
    val id: String,
    val label: String,
    val zoomFov: Float,
    val reticleStyle: String
)

data class CosmeticSkin(
    val id: String,
    val label: String,
    val rarity: String,
    val costCredits: Int,
    val primaryTintHex: Long,
    val accentTintHex: Long
)

data class MissionDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val metric: String,
    val rewardXp: Int,
    val rewardCredits: Int
)

data class BattlePassTierDef(
    val tier: Int,
    val xpRequired: Int,
    val rewardLabel: String,
    val rewardCredits: Int,
    val rewardGems: Int,
    val unlockSkinId: String? = null
)

data class RankTierInfo(
    val name: String,
    val minPoints: Int,
    val maxPoints: Int
)
