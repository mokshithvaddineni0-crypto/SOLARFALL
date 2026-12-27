package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "VANGUARD",
    val friendCode: String = "BV100001",
    val xp: Long = 0L,
    val level: Long = 1L,
    val rankPoints: Long = 1000L,
    val credits: Long = 1200L,
    val gems: Long = 150L,
    val equippedHeroId: String = "hero_kestrel",
    val equippedWeaponId: String = "wpn_vx7_carbine",
    val equippedSecondaryId: String = "wpn_pulse_9",
    val selectedSkin: String = "OBS_TACTICAL",
    val selectedScope: String = "HOLO_1X",
    val graphicsQuality: String = "HIGH",
    val sensitivity: Double = 1.0,
    val sfxVolume: Double = 0.8,
    val musicVolume: Double = 0.5,
    val autoFire: Boolean = false,
    val showFps: Boolean = true,
    val unlockedHeroIds: List<String> = listOf("hero_kestrel", "hero_titan", "hero_zephyr", "hero_nova"),
    val unlockedWeaponIds: List<String> = listOf("wpn_vx7_carbine", "wpn_pulse_9", "wpn_krak_12", "wpn_viper_smg", "wpn_blade_mk4"),
    val unlockedSkins: List<String> = listOf("OBS_TACTICAL", "SOLAR_FLARE"),
    val heroLevels: Map<String, Long> = mapOf("hero_kestrel" to 1L),
    val battlePassXp: Long = 0L,
    val claimedPassTiers: List<Long> = emptyList(),
    val claimedMissions: List<String> = emptyList(),
    val dailyStreak: Long = 0L,
    val lastDailyClaimDay: Long = 0L,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val headshots: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val zombiesEliminated: Long = 0L,
    val totalDamage: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "VANGUARD",
    val level: Long = 1L,
    val rankPoints: Long = 1000L,
    val rankTier: String = "BRONZE",
    val kills: Long = 0L,
    val wins: Long = 0L,
    val favoriteHeroId: String = "hero_kestrel",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendCode: String = "",
    val friendCallsign: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "BATTLE_ROYALE",
    val mapName: String = "Desert Military City",
    val heroId: String = "hero_kestrel",
    val weaponId: String = "wpn_vx7_carbine",
    val victory: Boolean = false,
    val placement: Long = 1L,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val headshots: Long = 0L,
    val damage: Long = 0L,
    val xpEarned: Long = 0L,
    val creditsEarned: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val roomCode: String = "",
    val roomName: String = "",
    val mode: String = "MULTIPLAYER",
    val subMode: String = "TDM",
    val mapId: String = "map_desert",
    val status: String = "WAITING",
    val maxPlayers: Long = 10L,
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val privateRoom: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayerState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "",
    val heroId: String = "hero_kestrel",
    val ready: Boolean = true,
    val posX: Double = 0.0,
    val posY: Double = 0.0,
    val posZ: Double = 0.0,
    val yaw: Double = 0.0,
    val hp: Long = 100L,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val score: Long = 0L,
    val team: String = "ALPHA",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)
