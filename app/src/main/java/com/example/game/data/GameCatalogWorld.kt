package com.example.game.data

object MapCatalog {
    val all: List<MapDefinition> = listOf(
        MapDefinition(
            id = "map_desert",
            name = "Desert Military City",
            subtitle = "Golden-hour armored citadel with wide sniper lanes & urban compounds.",
            weather = WeatherType.SAND_HAZE,
            skyTopRgb = Triple(0.18f, 0.25f, 0.42f),
            skyHorizonRgb = Triple(0.88f, 0.56f, 0.32f),
            sunColorRgb = Triple(1.0f, 0.80f, 0.52f),
            groundRgb = Triple(0.66f, 0.51f, 0.34f),
            roadRgb = Triple(0.24f, 0.22f, 0.21f),
            buildingPrimaryRgb = Triple(0.56f, 0.47f, 0.36f),
            buildingSecondaryRgb = Triple(0.32f, 0.29f, 0.26f),
            accentRgb = Triple(1.0f, 0.42f, 0.17f),
            waterEnabled = false,
            waterRgb = Triple(0.1f, 0.4f, 0.5f),
            mapHalfSize = 86f,
            drawableResName = "img_map_desert_neon"
        ),
        MapDefinition(
            id = "map_tropical",
            name = "Tropical Survival Island",
            subtitle = "Coastal lagoons, palm bunkers, and elevated resort ridges.",
            weather = WeatherType.TROPICAL_BREEZE,
            skyTopRgb = Triple(0.12f, 0.44f, 0.78f),
            skyHorizonRgb = Triple(0.68f, 0.85f, 0.90f),
            sunColorRgb = Triple(1.0f, 0.95f, 0.80f),
            groundRgb = Triple(0.26f, 0.48f, 0.24f),
            roadRgb = Triple(0.62f, 0.57f, 0.42f),
            buildingPrimaryRgb = Triple(0.76f, 0.72f, 0.64f),
            buildingSecondaryRgb = Triple(0.34f, 0.26f, 0.20f),
            accentRgb = Triple(0.13f, 0.90f, 0.55f),
            waterEnabled = true,
            waterRgb = Triple(0.08f, 0.55f, 0.70f),
            mapHalfSize = 90f,
            drawableResName = "img_lobby_backdrop"
        ),
        MapDefinition(
            id = "map_neon",
            name = "Futuristic Neon City",
            subtitle = "Rain-slicked cyber plaza lit by electric cyan & coral holo towers.",
            weather = WeatherType.NEON_RAIN,
            skyTopRgb = Triple(0.03f, 0.05f, 0.13f),
            skyHorizonRgb = Triple(0.10f, 0.16f, 0.30f),
            sunColorRgb = Triple(0.35f, 0.85f, 1.0f),
            groundRgb = Triple(0.08f, 0.11f, 0.16f),
            roadRgb = Triple(0.05f, 0.07f, 0.11f),
            buildingPrimaryRgb = Triple(0.13f, 0.17f, 0.26f),
            buildingSecondaryRgb = Triple(0.08f, 0.11f, 0.19f),
            accentRgb = Triple(0.0f, 0.90f, 1.0f),
            waterEnabled = false,
            waterRgb = Triple(0.0f, 0.5f, 0.8f),
            mapHalfSize = 78f,
            drawableResName = "img_map_neon_city"
        ),
        MapDefinition(
            id = "map_snow",
            name = "Snow Mountain Base",
            subtitle = "High-altitude radar fortress under arctic twilight and blizzard winds.",
            weather = WeatherType.BLIZZARD_SNOW,
            skyTopRgb = Triple(0.06f, 0.14f, 0.28f),
            skyHorizonRgb = Triple(0.42f, 0.56f, 0.72f),
            sunColorRgb = Triple(0.84f, 0.92f, 1.0f),
            groundRgb = Triple(0.76f, 0.82f, 0.89f),
            roadRgb = Triple(0.28f, 0.32f, 0.38f),
            buildingPrimaryRgb = Triple(0.34f, 0.39f, 0.46f),
            buildingSecondaryRgb = Triple(0.18f, 0.22f, 0.29f),
            accentRgb = Triple(1.0f, 0.58f, 0.22f),
            waterEnabled = false,
            waterRgb = Triple(0.3f, 0.6f, 0.8f),
            mapHalfSize = 84f,
            drawableResName = "img_map_snow_base"
        ),
        MapDefinition(
            id = "map_industrial",
            name = "Abandoned Industrial Zone",
            subtitle = "Rust-steel refineries, warehouse lanes, and drifting amber ash.",
            weather = WeatherType.INDUSTRIAL_ASH,
            skyTopRgb = Triple(0.12f, 0.13f, 0.16f),
            skyHorizonRgb = Triple(0.42f, 0.30f, 0.24f),
            sunColorRgb = Triple(0.95f, 0.68f, 0.44f),
            groundRgb = Triple(0.27f, 0.26f, 0.25f),
            roadRgb = Triple(0.15f, 0.15f, 0.16f),
            buildingPrimaryRgb = Triple(0.36f, 0.28f, 0.23f),
            buildingSecondaryRgb = Triple(0.20f, 0.22f, 0.25f),
            accentRgb = Triple(1.0f, 0.48f, 0.18f),
            waterEnabled = false,
            waterRgb = Triple(0.2f, 0.3f, 0.28f),
            mapHalfSize = 80f,
            drawableResName = "img_map_desert_neon"
        ),
        MapDefinition(
            id = "map_jungle",
            name = "Jungle Military Outpost",
            subtitle = "Dense canopy bunkers, river crossings, and misty ambush corridors.",
            weather = WeatherType.JUNGLE_MIST,
            skyTopRgb = Triple(0.14f, 0.28f, 0.24f),
            skyHorizonRgb = Triple(0.46f, 0.62f, 0.52f),
            sunColorRgb = Triple(0.96f, 0.92f, 0.68f),
            groundRgb = Triple(0.18f, 0.34f, 0.16f),
            roadRgb = Triple(0.32f, 0.27f, 0.19f),
            buildingPrimaryRgb = Triple(0.34f, 0.38f, 0.31f),
            buildingSecondaryRgb = Triple(0.22f, 0.24f, 0.19f),
            accentRgb = Triple(0.98f, 0.76f, 0.22f),
            waterEnabled = true,
            waterRgb = Triple(0.12f, 0.38f, 0.34f),
            mapHalfSize = 84f,
            drawableResName = "img_lobby_backdrop"
        )
    )

    fun byId(id: String): MapDefinition = all.firstOrNull { it.id == id } ?: all.first()
}

object ProgressionCatalog {
    val rankTiers: List<RankTierInfo> = listOf(
        RankTierInfo("BRONZE", 0, 1099),
        RankTierInfo("SILVER", 1100, 1399),
        RankTierInfo("GOLD", 1400, 1799),
        RankTierInfo("PLATINUM", 1800, 2299),
        RankTierInfo("DIAMOND", 2300, 2899),
        RankTierInfo("MASTER", 2900, 3599),
        RankTierInfo("APEX LEGEND", 3600, 100000)
    )

    fun rankForPoints(points: Int): RankTierInfo =
        rankTiers.firstOrNull { points in it.minPoints..it.maxPoints } ?: rankTiers.first()

    fun levelForXp(xp: Int): Int = (xp / 500) + 1
    fun xpInCurrentLevel(xp: Int): Int = xp % 500

    val missions: List<MissionDef> = listOf(
        MissionDef("ms_kills_10", "First Blood", "Eliminate 10 enemies across any mode.", 10, "kills", 250, 180),
        MissionDef("ms_kills_50", "Veteran Marksman", "Score 50 career eliminations.", 50, "kills", 600, 420),
        MissionDef("ms_headshots_10", "Precision Optic", "Land 10 headshot eliminations.", 10, "headshots", 400, 260),
        MissionDef("ms_wins_3", "Victory Streak", "Win 3 matches in any playlist.", 3, "wins", 550, 380),
        MissionDef("ms_matches_5", "Field Active", "Complete 5 matches.", 5, "matches", 320, 220),
        MissionDef("ms_zombies_25", "Outbreak Cleaner", "Defeat 25 infected enemies in Zombie Survival.", 25, "zombies", 450, 300),
        MissionDef("ms_damage_2500", "Heavy Impact", "Deal 2,500 total combat damage.", 2500, "damage", 480, 320)
    )

    val dailyRewards: List<Pair<Int, Int>> = listOf(
        100 to 0, 150 to 10, 200 to 0, 280 to 15, 350 to 0, 450 to 25, 700 to 50
    )

    val battlePassTiers: List<BattlePassTierDef> = (1..20).map { tier ->
        val skin = when (tier) {
            5 -> "ARCTIC_ZERO"
            10 -> "EMERALD_VIPER"
            15 -> "NEON_SYNDICATE"
            20 -> "APEX_GILDED"
            else -> null
        }
        val label = when {
            skin != null -> "Skin: ${WeaponCatalog.skinById(skin).label}"
            tier % 4 == 0 -> "${20 + tier * 2} Gems + 250 Cr"
            else -> "${120 + tier * 25} Credits"
        }
        BattlePassTierDef(
            tier = tier,
            xpRequired = tier * 300,
            rewardLabel = label,
            rewardCredits = if (skin != null) 200 else 120 + tier * 25,
            rewardGems = if (tier % 4 == 0 || skin != null) 20 + tier else 0,
            unlockSkinId = skin
        )
    }
}
