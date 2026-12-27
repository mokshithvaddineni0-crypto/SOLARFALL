package com.example.game.data

object HeroCatalog {
    val all: List<HeroDefinition> = listOf(
        HeroDefinition(
            id = "hero_kestrel", name = "KESTREL", role = HeroRole.ASSAULT,
            tagline = "Precision breach commander with rapid tactical tempo.",
            maxHp = 110, armor = 60, moveSpeed = 8.4f,
            primaryColorHex = 0xFF2B4C7E, accentColorHex = 0xFFFF6B2B,
            tacticalName = "Phase Dash", tacticalType = AbilityType.DASH_BURST, tacticalCooldownSec = 7f,
            ultimateName = "Valkyrie Overdrive", ultimateType = AbilityType.OVERDRIVE_FIRE,
            voiceLine = "Vector locked. Moving on contact.", unlockCost = 0, starter = true
        ),
        HeroDefinition(
            id = "hero_titan", name = "BASTION-9", role = HeroRole.VANGUARD,
            tagline = "Heavy exo-suit anchor holding chokepoints under fire.",
            maxHp = 145, armor = 90, moveSpeed = 7.4f,
            primaryColorHex = 0xFF394B59, accentColorHex = 0xFF00E5FF,
            tacticalName = "Aegis Dome", tacticalType = AbilityType.SHIELD_DOME, tacticalCooldownSec = 10f,
            ultimateName = "Seismic Cryo", ultimateType = AbilityType.CRYO_SLAM,
            voiceLine = "Hold the line. Nothing breaks my wall.", unlockCost = 0, starter = true
        ),
        HeroDefinition(
            id = "hero_zephyr", name = "ZEPHYR", role = HeroRole.RECON,
            tagline = "High-mobility skirmisher specializing in flanking eliminations.",
            maxHp = 95, armor = 45, moveSpeed = 9.4f,
            primaryColorHex = 0xFF1F3B4D, accentColorHex = 0xFF22E58B,
            tacticalName = "Ghost Cloak", tacticalType = AbilityType.SHADOW_CLOAK, tacticalCooldownSec = 9f,
            ultimateName = "Storm Surge", ultimateType = AbilityType.GRAPPLE_SURGE,
            voiceLine = "Blink and you missed your opening.", unlockCost = 0, starter = true
        ),
        HeroDefinition(
            id = "hero_nova", name = "SOLARIS", role = HeroRole.SUPPORT,
            tagline = "Combat bio-engineer sustaining squads in late zones.",
            maxHp = 105, armor = 55, moveSpeed = 8.2f,
            primaryColorHex = 0xFF4A2F63, accentColorHex = 0xFFFFC13D,
            tacticalName = "Vital Pulse", tacticalType = AbilityType.HEAL_PULSE, tacticalCooldownSec = 9f,
            ultimateName = "Sunflare Strike", ultimateType = AbilityType.ORBITAL_STRIKE,
            voiceLine = "Armor synced. Stay in the fight.", unlockCost = 0, starter = true
        ),
        HeroDefinition(
            id = "hero_ironclad", name = "IRONCLAD", role = HeroRole.VANGUARD,
            tagline = "Thermal siege operative built for domination control.",
            maxHp = 140, armor = 85, moveSpeed = 7.6f,
            primaryColorHex = 0xFF543326, accentColorHex = 0xFFFF5533,
            tacticalName = "Forge Barrier", tacticalType = AbilityType.SHIELD_DOME, tacticalCooldownSec = 10f,
            ultimateName = "Hellfire Call", ultimateType = AbilityType.ORBITAL_STRIKE,
            voiceLine = "Turning concrete into cover.", unlockCost = 600
        ),
        HeroDefinition(
            id = "hero_wraith", name = "SPECTRE", role = HeroRole.RECON,
            tagline = "Zero-signature sniper hunter built for solo survival.",
            maxHp = 95, armor = 50, moveSpeed = 9.0f,
            primaryColorHex = 0xFF23273A, accentColorHex = 0xFFA06BFF,
            tacticalName = "Veil Step", tacticalType = AbilityType.SHADOW_CLOAK, tacticalCooldownSec = 8.5f,
            ultimateName = "Void EMP", ultimateType = AbilityType.EMP_BLAST,
            voiceLine = "Silent barrel. Confirmed elimination.", unlockCost = 800
        ),
        HeroDefinition(
            id = "hero_volt", name = "VOLT", role = HeroRole.SPECIALIST,
            tagline = "Arc-capacitor tactician shutting down shields and vehicles.",
            maxHp = 105, armor = 60, moveSpeed = 8.6f,
            primaryColorHex = 0xFF143D52, accentColorHex = 0xFF00F0FF,
            tacticalName = "Arc Pulse", tacticalType = AbilityType.EMP_BLAST, tacticalCooldownSec = 8f,
            ultimateName = "Tesla Nova", ultimateType = AbilityType.SHOCK_NOVA,
            voiceLine = "Shields offline. Engaging now.", unlockCost = 900
        ),
        HeroDefinition(
            id = "hero_valkyr", name = "VALKYR", role = HeroRole.ASSAULT,
            tagline = "Airborne drop specialist thriving in open-world rotations.",
            maxHp = 115, armor = 55, moveSpeed = 8.9f,
            primaryColorHex = 0xFF3A4E3C, accentColorHex = 0xFFFFB830,
            tacticalName = "Jet Lunge", tacticalType = AbilityType.GRAPPLE_SURGE, tacticalCooldownSec = 7.5f,
            ultimateName = "Sky Barrage", ultimateType = AbilityType.ORBITAL_STRIKE,
            voiceLine = "Clear the LZ, coming in hot!", unlockCost = 950
        ),
        HeroDefinition(
            id = "hero_frost", name = "GLACIER", role = HeroRole.SPECIALIST,
            tagline = "Sub-zero containment expert slowing zombie waves and rushers.",
            maxHp = 120, armor = 70, moveSpeed = 8.0f,
            primaryColorHex = 0xFF234D6B, accentColorHex = 0xFF7BE8FF,
            tacticalName = "Cryo Shock", tacticalType = AbilityType.CRYO_SLAM, tacticalCooldownSec = 9f,
            ultimateName = "Permafrost", ultimateType = AbilityType.SHOCK_NOVA,
            voiceLine = "Temperature dropping. Hold steady.", unlockCost = 1100
        ),
        HeroDefinition(
            id = "hero_ember", name = "CINDER", role = HeroRole.ASSAULT,
            tagline = "Close-quarters breacher melting armor inside buildings.",
            maxHp = 115, armor = 65, moveSpeed = 8.5f,
            primaryColorHex = 0xFF5A211F, accentColorHex = 0xFFFF8822,
            tacticalName = "Nitro Rush", tacticalType = AbilityType.DASH_BURST, tacticalCooldownSec = 6.5f,
            ultimateName = "Blaze Core", ultimateType = AbilityType.OVERDRIVE_FIRE,
            voiceLine = "Light 'em up, push inside.", unlockCost = 1200
        ),
        HeroDefinition(
            id = "hero_aegis", name = "WARDEN", role = HeroRole.SUPPORT,
            tagline = "Armored field medic deploying rapid shield regeneration.",
            maxHp = 125, armor = 80, moveSpeed = 7.8f,
            primaryColorHex = 0xFF2B4A4A, accentColorHex = 0xFF39FFAA,
            tacticalName = "Nano Mend", tacticalType = AbilityType.HEAL_PULSE, tacticalCooldownSec = 8.5f,
            ultimateName = "Citadel Dome", ultimateType = AbilityType.SHIELD_DOME,
            voiceLine = "Squad integrity restored.", unlockCost = 1250
        ),
        HeroDefinition(
            id = "hero_onyx", name = "ONYX", role = HeroRole.RECON,
            tagline = "Night-ops tracker excelling across Neon City rooftops.",
            maxHp = 100, armor = 55, moveSpeed = 9.2f,
            primaryColorHex = 0xFF1A1E29, accentColorHex = 0xFFFF385C,
            tacticalName = "Blink Dash", tacticalType = AbilityType.DASH_BURST, tacticalCooldownSec = 6.8f,
            ultimateName = "Phantom Veil", ultimateType = AbilityType.SHADOW_CLOAK,
            voiceLine = "Targets painted across sector four.", unlockCost = 1350
        ),
        HeroDefinition(
            id = "hero_drake", name = "CORSAIR", role = HeroRole.ASSAULT,
            tagline = "Aggressive dual-pace marksman rewarding consecutive headshots.",
            maxHp = 110, armor = 60, moveSpeed = 8.7f,
            primaryColorHex = 0xFF423626, accentColorHex = 0xFFFFC13D,
            tacticalName = "Rapid Lock", tacticalType = AbilityType.OVERDRIVE_FIRE, tacticalCooldownSec = 9.5f,
            ultimateName = "Bounty Barrage", ultimateType = AbilityType.ORBITAL_STRIKE,
            voiceLine = "Every shot counts on the board.", unlockCost = 1400
        ),
        HeroDefinition(
            id = "hero_lyra", name = "PULSE", role = HeroRole.SUPPORT,
            tagline = "Harmonic support tactician accelerating team ability tempo.",
            maxHp = 100, armor = 50, moveSpeed = 8.8f,
            primaryColorHex = 0xFF35285A, accentColorHex = 0xFFFF59C7,
            tacticalName = "Echo Heal", tacticalType = AbilityType.HEAL_PULSE, tacticalCooldownSec = 7.5f,
            ultimateName = "Resonance Nova", ultimateType = AbilityType.SHOCK_NOVA,
            voiceLine = "Frequency clean. Pushing tempo!", unlockCost = 1500
        ),
        HeroDefinition(
            id = "hero_raptor", name = "TALON", role = HeroRole.RECON,
            tagline = "Vertical skirmisher striking swiftly from blind angles.",
            maxHp = 100, armor = 50, moveSpeed = 9.5f,
            primaryColorHex = 0xFF2D3C2E, accentColorHex = 0xFF9DF24B,
            tacticalName = "Hook Surge", tacticalType = AbilityType.GRAPPLE_SURGE, tacticalCooldownSec = 7.0f,
            ultimateName = "Apex Rush", ultimateType = AbilityType.OVERDRIVE_FIRE,
            voiceLine = "High ground secured.", unlockCost = 1600
        ),
        HeroDefinition(
            id = "hero_atlas", name = "COLOSSUS", role = HeroRole.VANGUARD,
            tagline = "Shock-absorbing juggernaut dominating zombie outbreak waves.",
            maxHp = 155, armor = 100, moveSpeed = 7.1f,
            primaryColorHex = 0xFF3B3D47, accentColorHex = 0xFFFF935C,
            tacticalName = "Quake Slam", tacticalType = AbilityType.CRYO_SLAM, tacticalCooldownSec = 9.5f,
            ultimateName = "Titan Bulwark", ultimateType = AbilityType.SHIELD_DOME,
            voiceLine = "Heavy frame online. Bring the horde.", unlockCost = 1750
        ),
        HeroDefinition(
            id = "hero_nyx", name = "CIPHER", role = HeroRole.SPECIALIST,
            tagline = "Cyber-warfare specialist disrupting enemy electronics.",
            maxHp = 105, armor = 60, moveSpeed = 8.6f,
            primaryColorHex = 0xFF1D243C, accentColorHex = 0xFF33F2FF,
            tacticalName = "Grid Jammer", tacticalType = AbilityType.EMP_BLAST, tacticalCooldownSec = 7.8f,
            ultimateName = "Blackout", ultimateType = AbilityType.SHADOW_CLOAK,
            voiceLine = "Comms severed. Execute breach.", unlockCost = 1850
        ),
        HeroDefinition(
            id = "hero_dune", name = "MIRAGE", role = HeroRole.SPECIALIST,
            tagline = "Desert guerrilla combining speed boosts with tactical smoke.",
            maxHp = 105, armor = 55, moveSpeed = 8.9f,
            primaryColorHex = 0xFF664F33, accentColorHex = 0xFFFFD166,
            tacticalName = "Sand Slip", tacticalType = AbilityType.SHADOW_CLOAK, tacticalCooldownSec = 8.2f,
            ultimateName = "Solar Tempest", ultimateType = AbilityType.SHOCK_NOVA,
            voiceLine = "Now you see me—now you're out.", unlockCost = 1950
        ),
        HeroDefinition(
            id = "hero_knox", name = "STRYKER", role = HeroRole.ASSAULT,
            tagline = "Veteran heavy rifleman built for ranked domination.",
            maxHp = 120, armor = 70, moveSpeed = 8.3f,
            primaryColorHex = 0xFF2B353F, accentColorHex = 0xFFFF4D6D,
            tacticalName = "Stim Surge", tacticalType = AbilityType.OVERDRIVE_FIRE, tacticalCooldownSec = 9.0f,
            ultimateName = "Breaker Dash", ultimateType = AbilityType.DASH_BURST,
            voiceLine = "Stay sharp, check those corners.", unlockCost = 2100
        ),
        HeroDefinition(
            id = "hero_apex", name = "CHRONOS", role = HeroRole.SPECIALIST,
            tagline = "Experimental vanguard syncing kinetic overdrive and orbital fire.",
            maxHp = 120, armor = 75, moveSpeed = 9.0f,
            primaryColorHex = 0xFF231F3D, accentColorHex = 0xFFFFC13D,
            tacticalName = "Warp Surge", tacticalType = AbilityType.GRAPPLE_SURGE, tacticalCooldownSec = 6.5f,
            ultimateName = "Singularity", ultimateType = AbilityType.ORBITAL_STRIKE,
            voiceLine = "Time bends to the fastest trigger.", unlockCost = 2600
        )
    )

    fun byId(id: String): HeroDefinition = all.firstOrNull { it.id == id } ?: all.first()
}
