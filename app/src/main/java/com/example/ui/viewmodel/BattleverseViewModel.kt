package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.BattleverseRepository
import com.example.data.firebase.FriendEntry
import com.example.data.firebase.LeaderboardEntry
import com.example.data.firebase.MatchHistoryRecord
import com.example.data.firebase.MatchRoom
import com.example.data.firebase.PlayerProfile
import com.example.game.data.CosmeticSkin
import com.example.game.data.GameModeType
import com.example.game.data.GraphicsQuality
import com.example.game.data.HeroDefinition
import com.example.game.data.MapCatalog
import com.example.game.data.MissionDef
import com.example.game.data.ProgressionCatalog
import com.example.game.data.WeaponDefinition
import com.example.game.engine.MatchResultSummary
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab(val label: String) {
    LOBBY("Lobby"),
    ARMORY("Armory"),
    DEPLOY("Deploy"),
    HUB("Hub"),
    PROFILE("Profile")
}

class BattleverseViewModel(
    private val repository: BattleverseRepository,
    val currentUserId: String
) : ViewModel() {

    private val _activeTab = MutableStateFlow(MainTab.LOBBY)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameModeType.BATTLE_ROYALE)
    val selectedMode: StateFlow<GameModeType> = _selectedMode.asStateFlow()

    private val _selectedSubMode = MutableStateFlow(GameModeType.BATTLE_ROYALE.subModes.first())
    val selectedSubMode: StateFlow<String> = _selectedSubMode.asStateFlow()

    private val _selectedMapId = MutableStateFlow(MapCatalog.all.first().id)
    val selectedMapId: StateFlow<String> = _selectedMapId.asStateFlow()

    private val _inMatch = MutableStateFlow(false)
    val inMatch: StateFlow<Boolean> = _inMatch.asStateFlow()

    private val _activeRoom = MutableStateFlow<MatchRoom?>(null)
    val activeRoom: StateFlow<MatchRoom?> = _activeRoom.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val profileState: StateFlow<UiState<PlayerProfile>> = repository.observeProfile(currentUserId)
        .map<PlayerProfile?, UiState<PlayerProfile>> { p ->
            if (p != null) UiState.Success(p) else UiState.Loading
        }
        .catch { err -> emitError("profile", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard(currentUserId)
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { err -> emitError("leaderboard", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val friendsState: StateFlow<UiState<List<FriendEntry>>> = repository.observeFriends(currentUserId)
        .map<List<FriendEntry>, UiState<List<FriendEntry>>> { UiState.Success(it) }
        .catch { err -> emitError("friends", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val matchHistoryState: StateFlow<UiState<List<MatchHistoryRecord>>> = repository.observeMatchHistory(currentUserId)
        .map<List<MatchHistoryRecord>, UiState<List<MatchHistoryRecord>>> { UiState.Success(it) }
        .catch { err -> emitError("matches", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicRoomsState: StateFlow<UiState<List<MatchRoom>>> = repository.observePublicRooms(currentUserId)
        .map<List<MatchRoom>, UiState<List<MatchRoom>>> { UiState.Success(it) }
        .catch { err -> emitError("rooms", err) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureProfileExists().onFailure {
                _toastMessage.value = "Offline profile sync warning: ${it.localizedMessage}"
            }
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<UiState<Nothing>>.emitError(tag: String, error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        Log.w("BattleverseVM", "Stream error ($tag)", root)
        emit(UiState.Error(root.message ?: "Unable to sync $tag"))
    }

    fun selectTab(tab: MainTab) { _activeTab.value = tab }

    fun selectMode(mode: GameModeType) {
        _selectedMode.value = mode
        _selectedSubMode.value = mode.subModes.first()
    }

    fun selectSubMode(sub: String) { _selectedSubMode.value = sub }
    fun selectMap(mapId: String) { _selectedMapId.value = mapId }

    fun launchMatch() { _inMatch.value = true }
    fun exitMatch() { _inMatch.value = false }
    fun clearToast() { _toastMessage.value = null }

    private fun currentProfile(): PlayerProfile? =
        (profileState.value as? UiState.Success)?.data

    fun equipOrUnlockHero(hero: HeroDefinition) {
        val p = currentProfile() ?: return
        viewModelScope.launch {
            if (hero.id in p.unlockedHeroIds) {
                repository.updateProfileFields(mapOf("equippedHeroId" to hero.id))
                _toastMessage.value = "${hero.name} equipped"
            } else if (p.credits >= hero.unlockCost) {
                repository.updateProfileFields(
                    mapOf(
                        "credits" to (p.credits - hero.unlockCost),
                        "unlockedHeroIds" to (p.unlockedHeroIds + hero.id).distinct(),
                        "equippedHeroId" to hero.id
                    )
                ).onSuccess { _toastMessage.value = "Unlocked ${hero.name}!" }
            } else {
                _toastMessage.value = "Need ${hero.unlockCost - p.credits} more Credits"
            }
        }
    }

    fun upgradeHeroSkill(hero: HeroDefinition) {
        val p = currentProfile() ?: return
        val lvl = p.heroLevels[hero.id] ?: 1L
        val cost = lvl * 250L
        if (p.credits < cost) {
            _toastMessage.value = "Need $cost Credits to upgrade"
            return
        }
        viewModelScope.launch {
            val updated = p.heroLevels.toMutableMap().apply { put(hero.id, lvl + 1L) }
            repository.updateProfileFields(
                mapOf("credits" to (p.credits - cost), "heroLevels" to updated)
            ).onSuccess { _toastMessage.value = "${hero.name} upgraded to Skill Lv.${lvl + 1}" }
        }
    }

    fun equipOrUnlockWeapon(weapon: WeaponDefinition) {
        val p = currentProfile() ?: return
        viewModelScope.launch {
            if (weapon.id in p.unlockedWeaponIds) {
                val field = if (weapon.category == com.example.game.data.WeaponCategory.PISTOL) "equippedSecondaryId" else "equippedWeaponId"
                repository.updateProfileFields(mapOf(field to weapon.id))
                _toastMessage.value = "${weapon.name} equipped"
            } else if (p.credits >= weapon.unlockCost) {
                val field = if (weapon.category == com.example.game.data.WeaponCategory.PISTOL) "equippedSecondaryId" else "equippedWeaponId"
                repository.updateProfileFields(
                    mapOf(
                        "credits" to (p.credits - weapon.unlockCost),
                        "unlockedWeaponIds" to (p.unlockedWeaponIds + weapon.id).distinct(),
                        field to weapon.id
                    )
                ).onSuccess { _toastMessage.value = "Unlocked ${weapon.name}!" }
            } else {
                _toastMessage.value = "Need ${weapon.unlockCost - p.credits} more Credits"
            }
        }
    }

    fun equipOrBuySkin(skin: CosmeticSkin) {
        val p = currentProfile() ?: return
        viewModelScope.launch {
            if (skin.id in p.unlockedSkins) {
                repository.updateProfileFields(mapOf("selectedSkin" to skin.id))
                _toastMessage.value = "Skin ${skin.label} equipped"
            } else if (p.credits >= skin.costCredits) {
                repository.updateProfileFields(
                    mapOf(
                        "credits" to (p.credits - skin.costCredits),
                        "unlockedSkins" to (p.unlockedSkins + skin.id).distinct(),
                        "selectedSkin" to skin.id
                    )
                ).onSuccess { _toastMessage.value = "Purchased ${skin.label}!" }
            } else {
                _toastMessage.value = "Need ${skin.costCredits - p.credits} more Credits"
            }
        }
    }

    fun selectScope(scopeId: String) {
        viewModelScope.launch {
            repository.updateProfileFields(mapOf("selectedScope" to scopeId))
            _toastMessage.value = "Optic updated"
        }
    }

    fun updateSettings(
        graphics: GraphicsQuality? = null,
        sensitivity: Float? = null,
        sfxVolume: Float? = null,
        musicVolume: Float? = null,
        autoFire: Boolean? = null,
        showFps: Boolean? = null,
        callsign: String? = null
    ) {
        val map = mutableMapOf<String, Any?>()
        graphics?.let { map["graphicsQuality"] = it.name }
        sensitivity?.let { map["sensitivity"] = it.toDouble().coerceIn(0.1, 4.0) }
        sfxVolume?.let { map["sfxVolume"] = it.toDouble().coerceIn(0.0, 1.0) }
        musicVolume?.let { map["musicVolume"] = it.toDouble().coerceIn(0.0, 1.0) }
        autoFire?.let { map["autoFire"] = it }
        showFps?.let { map["showFps"] = it }
        callsign?.trim()?.takeIf { it.length in 2..24 }?.let { map["callsign"] = it.uppercase() }
        if (map.isEmpty()) return
        viewModelScope.launch {
            repository.updateProfileFields(map)
        }
    }

    fun claimDailyReward() {
        val p = currentProfile() ?: return
        val today = System.currentTimeMillis() / 86_400_000L
        if (p.lastDailyClaimDay >= today) {
            _toastMessage.value = "Today's reward already claimed"
            return
        }
        val nextStreak = if (p.lastDailyClaimDay == today - 1) ((p.dailyStreak % 7) + 1) else 1L
        val (cr, gm) = ProgressionCatalog.dailyRewards[(nextStreak.toInt() - 1).coerceIn(0, 6)]
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "credits" to (p.credits + cr),
                    "gems" to (p.gems + gm),
                    "dailyStreak" to nextStreak,
                    "lastDailyClaimDay" to today
                )
            ).onSuccess { _toastMessage.value = "Day $nextStreak reward: +$cr Cr" + if (gm > 0) " +$gm Gems" else "" }
        }
    }

    fun claimMission(mission: MissionDef) {
        val p = currentProfile() ?: return
        if (mission.id in p.claimedMissions) return
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "credits" to (p.credits + mission.rewardCredits),
                    "xp" to (p.xp + mission.rewardXp),
                    "battlePassXp" to (p.battlePassXp + mission.rewardXp),
                    "claimedMissions" to (p.claimedMissions + mission.id).distinct()
                )
            ).onSuccess { _toastMessage.value = "Claimed ${mission.title}!" }
        }
    }

    fun claimPassTier(tier: Int) {
        val p = currentProfile() ?: return
        val def = ProgressionCatalog.battlePassTiers.firstOrNull { it.tier == tier } ?: return
        if (p.battlePassXp < def.xpRequired || tier.toLong() in p.claimedPassTiers) return
        val newSkins = def.unlockSkinId?.let { (p.unlockedSkins + it).distinct() } ?: p.unlockedSkins
        viewModelScope.launch {
            repository.updateProfileFields(
                mapOf(
                    "credits" to (p.credits + def.rewardCredits),
                    "gems" to (p.gems + def.rewardGems),
                    "unlockedSkins" to newSkins,
                    "claimedPassTiers" to (p.claimedPassTiers + tier.toLong()).distinct()
                )
            ).onSuccess { _toastMessage.value = "Tier $tier unlocked: ${def.rewardLabel}" }
        }
    }

    fun addFriend(code: String, callsign: String) {
        viewModelScope.launch {
            repository.addFriend(code, callsign)
                .onSuccess { _toastMessage.value = "Added $callsign to squad list" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to add friend" }
        }
    }

    fun createRoom(name: String, privateRoom: Boolean) {
        val p = currentProfile() ?: return
        viewModelScope.launch {
            repository.createMatchRoom(
                roomName = name,
                mode = _selectedMode.value.name,
                subMode = _selectedSubMode.value,
                mapId = _selectedMapId.value,
                maxPlayers = _selectedMode.value.defaultPlayers,
                privateRoom = privateRoom,
                hostCallsign = p.callsign,
                heroId = p.equippedHeroId
            ).onSuccess { room ->
                _activeRoom.value = room
                _toastMessage.value = "Room ${room.roomCode} created"
            }.onFailure { _toastMessage.value = it.localizedMessage ?: "Room creation failed" }
        }
    }

    fun joinRoom(room: MatchRoom) {
        val p = currentProfile() ?: return
        viewModelScope.launch {
            repository.joinMatchRoom(room, p.callsign, p.equippedHeroId)
                .onSuccess {
                    _activeRoom.value = room
                    GameModeType.entries.firstOrNull { it.name == room.mode }?.let { selectMode(it) }
                    selectSubMode(room.subMode)
                    selectMap(room.mapId)
                    _toastMessage.value = "Joined ${room.roomName}"
                }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Unable to join room" }
        }
    }

    fun launchRoomMatch() {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repository.startMatchRoom(room.id)
            _inMatch.value = true
        }
    }

    fun completeMatch(summary: MatchResultSummary) {
        val p = currentProfile() ?: return
        viewModelScope.launch {
            repository.recordMatchResult(p, summary, p.equippedHeroId, p.equippedWeaponId)
                .onSuccess { _toastMessage.value = "Match stats synced to Battleverse Cloud" }
        }
    }
}
