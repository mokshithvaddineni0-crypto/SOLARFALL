package com.example.game.data

object WeaponCatalog {
    val all: List<WeaponDefinition> = listOf(
        // Assault Rifles (6)
        WeaponDefinition("wpn_vx7_carbine", "VX-7 Carbine", WeaponCategory.ASSAULT_RIFLE, 26, 1.85f, 9.5f, 30, 1.65f, 0.9f, 1.1f, 95f, 1, 44f, 0xFF2B3442, 0xFFFF6B2B, 0, true),
        WeaponDefinition("wpn_phantom_m4", "Phantom M4A", WeaponCategory.ASSAULT_RIFLE, 24, 1.9f, 10.5f, 32, 1.55f, 0.72f, 0.9f, 90f, 1, 42f, 0xFF2E3A47, 0xFF00E5FF, 400),
        WeaponDefinition("wpn_kodiak_ak", "Kodiak AK-9", WeaponCategory.ASSAULT_RIFLE, 33, 1.95f, 7.6f, 28, 1.85f, 1.45f, 1.4f, 98f, 1, 45f, 0xFF47372B, 0xFFFF935C, 550),
        WeaponDefinition("wpn_atlas_burst", "Atlas 3-Burst", WeaponCategory.ASSAULT_RIFLE, 30, 2.0f, 8.8f, 27, 1.6f, 0.85f, 0.8f, 105f, 1, 40f, 0xFF28323F, 0xFFFFC13D, 750),
        WeaponDefinition("wpn_solstice_ar", "Solstice Mk-II", WeaponCategory.ASSAULT_RIFLE, 28, 1.9f, 9.8f, 34, 1.5f, 0.68f, 0.85f, 100f, 1, 42f, 0xFF342A4F, 0xFFA06BFF, 1050),
        WeaponDefinition("wpn_valkyrie_xr", "Valkyrie XR-12", WeaponCategory.ASSAULT_RIFLE, 31, 2.0f, 9.2f, 30, 1.55f, 0.8f, 0.75f, 110f, 1, 40f, 0xFF1F2A38, 0xFF22E58B, 1400),

        // Sniper Rifles (5)
        WeaponDefinition("wpn_barrett_v", "Vanguard .50", WeaponCategory.SNIPER, 92, 2.5f, 0.9f, 5, 2.4f, 3.8f, 0.12f, 220f, 1, 18f, 0xFF2D343E, 0xFFFFC13D, 500),
        WeaponDefinition("wpn_frost_dmr", "Frostline DMR", WeaponCategory.SNIPER, 58, 2.2f, 2.4f, 10, 1.9f, 2.0f, 0.25f, 175f, 1, 26f, 0xFF234157, 0xFF00E5FF, 650),
        WeaponDefinition("wpn_rail_nova", "Helios Rail", WeaponCategory.SNIPER, 110, 2.4f, 0.75f, 4, 2.5f, 3.4f, 0.08f, 240f, 1, 16f, 0xFF2E2242, 0xFFA06BFF, 1250),
        WeaponDefinition("wpn_kestrel_sr", "Kestrel Scout", WeaponCategory.SNIPER, 78, 2.45f, 1.3f, 7, 1.95f, 2.4f, 0.15f, 195f, 1, 22f, 0xFF3A4435, 0xFF9DF24B, 900),
        WeaponDefinition("wpn_eclipse_lr", "Eclipse LR-9", WeaponCategory.SNIPER, 86, 2.6f, 1.05f, 6, 2.1f, 2.9f, 0.1f, 230f, 1, 17f, 0xFF1F222E, 0xFFFF385C, 1500),

        // Shotguns (4)
        WeaponDefinition("wpn_krak_12", "Krak-12 Pump", WeaponCategory.SHOTGUN, 17, 1.5f, 1.5f, 6, 2.0f, 3.2f, 5.8f, 28f, 7, 52f, 0xFF3A302B, 0xFFFF6B2B, 0, true),
        WeaponDefinition("wpn_breach_auto", "Breacher Auto", WeaponCategory.SHOTGUN, 14, 1.4f, 3.4f, 10, 2.2f, 2.4f, 6.4f, 24f, 6, 54f, 0xFF2B3540, 0xFFFF935C, 600),
        WeaponDefinition("wpn_nova_slug", "Nova Slug-8", WeaponCategory.SHOTGUN, 66, 1.9f, 1.8f, 6, 1.85f, 2.8f, 1.6f, 44f, 2, 46f, 0xFF2B3D52, 0xFF00E5FF, 850),
        WeaponDefinition("wpn_cerberus", "Cerberus Quad", WeaponCategory.SHOTGUN, 19, 1.5f, 2.1f, 8, 2.3f, 3.1f, 5.5f, 26f, 8, 52f, 0xFF422126, 0xFFFF385C, 1150),

        // SMGs (5)
        WeaponDefinition("wpn_viper_smg", "Viper-9 SMG", WeaponCategory.SMG, 18, 1.65f, 13.5f, 36, 1.35f, 0.55f, 1.9f, 48f, 1, 48f, 0xFF2A313D, 0xFF22E58B, 0, true),
        WeaponDefinition("wpn_vector_arc", "Vector Arc", WeaponCategory.SMG, 16, 1.65f, 16.0f, 32, 1.3f, 0.48f, 2.1f, 42f, 1, 48f, 0xFF1A3A4A, 0xFF00E5FF, 450),
        WeaponDefinition("wpn_hornet_p90", "Hornet P-55", WeaponCategory.SMG, 19, 1.7f, 12.2f, 48, 1.65f, 0.62f, 1.7f, 52f, 1, 46f, 0xFF3E3B2B, 0xFFFFC13D, 700),
        WeaponDefinition("wpn_sting_mp", "Sting MP-X", WeaponCategory.SMG, 21, 1.75f, 11.4f, 30, 1.3f, 0.65f, 1.4f, 56f, 1, 45f, 0xFF292B3D, 0xFFFF59C7, 880),
        WeaponDefinition("wpn_pulse_pdw", "Chrono PDW", WeaponCategory.SMG, 22, 1.75f, 13.0f, 40, 1.4f, 0.52f, 1.5f, 55f, 1, 46f, 0xFF2A1F42, 0xFFA06BFF, 1200),

        // Pistols (4)
        WeaponDefinition("wpn_pulse_9", "Pulse-9 Tactical", WeaponCategory.PISTOL, 22, 1.85f, 5.8f, 15, 1.05f, 0.7f, 1.2f, 55f, 1, 50f, 0xFF2B323C, 0xFF00E5FF, 0, true),
        WeaponDefinition("wpn_hawk_deagle", "Desert Hawk .44", WeaponCategory.PISTOL, 48, 2.3f, 2.8f, 7, 1.35f, 2.1f, 0.9f, 75f, 1, 46f, 0xFF4F463B, 0xFFFFC13D, 350),
        WeaponDefinition("wpn_burst_g", "Spark 3-Side", WeaponCategory.PISTOL, 20, 1.75f, 9.2f, 21, 1.15f, 0.8f, 1.5f, 48f, 1, 50f, 0xFF2A3244, 0xFFFF6B2B, 520),
        WeaponDefinition("wpn_whisper_p", "Whisper .22S", WeaponCategory.PISTOL, 27, 2.2f, 5.0f, 14, 1.0f, 0.45f, 0.7f, 65f, 1, 48f, 0xFF1D2430, 0xFF22E58B, 640),

        // LMGs (4)
        WeaponDefinition("wpn_hammer_lmg", "Hammer-249", WeaponCategory.LMG, 29, 1.75f, 9.0f, 80, 2.85f, 1.25f, 2.2f, 92f, 1, 46f, 0xFF394038, 0xFFFFB830, 620),
        WeaponDefinition("wpn_goliath_mg", "Goliath Minigun", WeaponCategory.LMG, 24, 1.65f, 14.5f, 100, 3.1f, 1.05f, 2.8f, 82f, 1, 48f, 0xFF333640, 0xFFFF385C, 1100),
        WeaponDefinition("wpn_bastion_lmg", "Bastion Saw", WeaponCategory.LMG, 32, 1.8f, 8.2f, 75, 2.65f, 1.15f, 1.9f, 100f, 1, 44f, 0xFF253C4D, 0xFF00E5FF, 980),
        WeaponDefinition("wpn_titan_hmg", "Titan .308H", WeaponCategory.LMG, 38, 1.85f, 6.8f, 60, 2.6f, 1.55f, 1.7f, 112f, 1, 43f, 0xFF473026, 0xFFFF6B2B, 1380),

        // Melee (4)
        WeaponDefinition("wpn_blade_mk4", "Pulse Blade Mk-4", WeaponCategory.MELEE, 68, 1.4f, 2.2f, 1, 0.2f, 0.2f, 0.5f, 4.5f, 1, 60f, 0xFF374759, 0xFF00E5FF, 0, true),
        WeaponDefinition("wpn_katana_vx", "Neon Katana VX", WeaponCategory.MELEE, 82, 1.5f, 2.0f, 1, 0.2f, 0.2f, 0.5f, 5.4f, 1, 60f, 0xFF231F3D, 0xFFFF385C, 500),
        WeaponDefinition("wpn_axe_thermal", "Thermal Cleaver", WeaponCategory.MELEE, 95, 1.45f, 1.4f, 1, 0.2f, 0.3f, 0.5f, 4.9f, 1, 60f, 0xFF4A251B, 0xFFFF6B2B, 680),
        WeaponDefinition("wpn_baton_arc", "Arc Tonfa", WeaponCategory.MELEE, 74, 1.45f, 2.5f, 1, 0.2f, 0.18f, 0.5f, 4.6f, 1, 60f, 0xFF1F3847, 0xFF22E58B, 780)
    )

    val scopes: List<ScopeOption> = listOf(
        ScopeOption("IRON", "Iron Sights", 50f, "dot"),
        ScopeOption("HOLO_1X", "Holo 1.5x", 44f, "holo"),
        ScopeOption("TAC_2X", "Tac Reflex 2x", 36f, "chev"),
        ScopeOption("MARK_4X", "Marksman 4x", 24f, "cross"),
        ScopeOption("APEX_8X", "Apex Sniper 8x", 15f, "sniper")
    )

    val skins: List<CosmeticSkin> = listOf(
        CosmeticSkin("OBS_TACTICAL", "Obsidian Spec", "Common", 0, 0xFF232B38, 0xFF00E5FF),
        CosmeticSkin("SOLAR_FLARE", "Solar Vanguard", "Rare", 0, 0xFF3E261C, 0xFFFF6B2B),
        CosmeticSkin("ARCTIC_ZERO", "Arctic Zero", "Rare", 350, 0xFFD9E6F2, 0xFF2B7BFF),
        CosmeticSkin("NEON_SYNDICATE", "Neon Syndicate", "Epic", 750, 0xFF1E173B, 0xFFFF38AA),
        CosmeticSkin("APEX_GILDED", "Apex Gilded", "Legendary", 1200, 0xFF262018, 0xFFFFC13D),
        CosmeticSkin("EMERALD_VIPER", "Emerald Viper", "Epic", 800, 0xFF14382A, 0xFF22E58B)
    )

    fun byId(id: String): WeaponDefinition = all.firstOrNull { it.id == id } ?: all.first()
    fun scopeById(id: String): ScopeOption = scopes.firstOrNull { it.id == id } ?: scopes[1]
    fun skinById(id: String): CosmeticSkin = skins.firstOrNull { it.id == id } ?: skins.first()
}
