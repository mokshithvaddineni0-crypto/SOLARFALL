package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.game.data.ProgressionCatalog
import com.example.game.engine.MatchResultSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class BattleverseRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Battleverse cloud services.")

    private fun defaultCallsign(): String {
        val raw = auth.currentUser?.displayName?.trim()
        val cleaned = raw?.replace(Regex("[^a-zA-Z0-9_ ]"), "")?.take(18)?.trim()
        return if (!cleaned.isNullOrBlank() && cleaned.length >= 2) cleaned.uppercase() else "VANGUARD"
    }

    private fun friendCodeFor(uid: String): String {
        val digits = abs(uid.hashCode() % 900000) + 100000
        return "BV$digits"
    }

    suspend fun ensureProfileExists(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val callsign = defaultCallsign()
                val payload = mapOf(
                    "userId" to uid,
                    "callsign" to callsign,
                    "friendCode" to friendCodeFor(uid),
                    "xp" to 0L,
                    "level" to 1L,
                    "rankPoints" to 1000L,
                    "credits" to 1200L,
                    "gems" to 150L,
                    "equippedHeroId" to "hero_kestrel",
                    "equippedWeaponId" to "wpn_vx7_carbine",
                    "equippedSecondaryId" to "wpn_pulse_9",
                    "selectedSkin" to "OBS_TACTICAL",
                    "selectedScope" to "HOLO_1X",
                    "graphicsQuality" to "HIGH",
                    "sensitivity" to 1.0,
                    "sfxVolume" to 0.8,
                    "musicVolume" to 0.5,
                    "autoFire" to false,
                    "showFps" to true,
                    "unlockedHeroIds" to listOf("hero_kestrel", "hero_titan", "hero_zephyr", "hero_nova"),
                    "unlockedWeaponIds" to listOf("wpn_vx7_carbine", "wpn_pulse_9", "wpn_krak_12", "wpn_viper_smg", "wpn_blade_mk4"),
                    "unlockedSkins" to listOf("OBS_TACTICAL", "SOLAR_FLARE"),
                    "heroLevels" to mapOf("hero_kestrel" to 1L),
                    "battlePassXp" to 0L,
                    "claimedPassTiers" to emptyList<Long>(),
                    "claimedMissions" to emptyList<String>(),
                    "dailyStreak" to 0L,
                    "lastDailyClaimDay" to 0L,
                    "kills" to 0L,
                    "deaths" to 0L,
                    "headshots" to 0L,
                    "wins" to 0L,
                    "matchesPlayed" to 0L,
                    "zombiesEliminated" to 0L,
                    "totalDamage" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                syncLeaderboard(
                    callsign = callsign,
                    level = 1L,
                    rankPoints = 1000L,
                    kills = 0L,
                    wins = 0L,
                    favoriteHeroId = "hero_kestrel"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboards"
        emitAll(
            db.collection("leaderboards")
                .whereGreaterThanOrEqualTo("rankPoints", 0L)
                .orderBy("rankPoints", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriends(userId: String): Flow<List<FriendEntry>> = flow {
        val path = "users/$userId/friends"
        emitAll(
            db.collection("users").document(userId).collection("friends")
                .snapshots()
                .map { snap -> snap.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchHistoryRecord>> = flow {
        val path = "users/$userId/matches"
        emitAll(
            db.collection("users").document(userId).collection("matches")
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicRooms(userId: String): Flow<List<MatchRoom>> = flow {
        val path = "match_rooms"
        emitAll(
            db.collection("match_rooms")
                .whereEqualTo("privateRoom", false)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status != "FINISHED" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoomPlayers(roomId: String, userId: String): Flow<List<RoomPlayerState>> = flow {
        val path = "match_rooms/$roomId/players"
        emitAll(
            db.collection("match_rooms").document(roomId).collection("players")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(RoomPlayerState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfileFields(fields: Map<String, Any?>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val clean = HashMap<String, Any>()
            fields.forEach { (k, v) -> if (v != null) clean[k] = v }
            clean["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(clean).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMatchResult(
        profile: PlayerProfile,
        summary: MatchResultSummary,
        heroId: String,
        weaponId: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val matchRef = db.collection("users").document(uid).collection("matches").document()
            path = matchRef.path
            val matchData = mapOf(
                "userId" to uid,
                "mode" to summary.mode.name,
                "mapName" to summary.mapName,
                "heroId" to heroId,
                "weaponId" to weaponId,
                "victory" to summary.victory,
                "placement" to summary.placement.toLong(),
                "kills" to summary.kills.toLong(),
                "deaths" to summary.deaths.toLong(),
                "headshots" to summary.headshots.toLong(),
                "damage" to summary.damage.toLong(),
                "xpEarned" to summary.xpEarned.toLong(),
                "creditsEarned" to summary.creditsEarned.toLong(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            matchRef.set(matchData).await()

            val newXp = profile.xp + summary.xpEarned
            val newLevel = ProgressionCatalog.levelForXp(newXp.toInt()).toLong()
            val newRank = (profile.rankPoints + summary.rankDelta).coerceAtLeast(0L)
            val newKills = profile.kills + summary.kills
            val newWins = profile.wins + (if (summary.victory) 1L else 0L)

            updateProfileFields(
                mapOf(
                    "xp" to newXp,
                    "level" to newLevel,
                    "rankPoints" to newRank,
                    "credits" to (profile.credits + summary.creditsEarned),
                    "battlePassXp" to (profile.battlePassXp + summary.xpEarned),
                    "kills" to newKills,
                    "deaths" to (profile.deaths + summary.deaths),
                    "headshots" to (profile.headshots + summary.headshots),
                    "wins" to newWins,
                    "matchesPlayed" to (profile.matchesPlayed + 1L),
                    "zombiesEliminated" to (profile.zombiesEliminated + summary.zombiesKilled),
                    "totalDamage" to (profile.totalDamage + summary.damage)
                )
            ).getOrThrow()

            syncLeaderboard(profile.callsign, newLevel, newRank, newKills, newWins, heroId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLeaderboard(
        callsign: String,
        level: Long,
        rankPoints: Long,
        kills: Long,
        wins: Long,
        favoriteHeroId: String
    ): Result<Unit> {
        var path = "leaderboards"
        return try {
            val uid = requireUserId()
            val ref = db.collection("leaderboards").document(uid)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "callsign" to callsign.take(24).ifBlank { "VANGUARD" },
                "level" to level.coerceAtLeast(1L),
                "rankPoints" to rankPoints.coerceAtLeast(0L),
                "rankTier" to ProgressionCatalog.rankForPoints(rankPoints.toInt()).name,
                "kills" to kills.coerceAtLeast(0L),
                "wins" to wins.coerceAtLeast(0L),
                "favoriteHeroId" to favoriteHeroId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addFriend(code: String, callsign: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim().uppercase().take(16)
            val cleanName = callsign.trim().take(24)
            require(cleanCode.length >= 4) { "Friend code must be at least 4 characters." }
            require(cleanName.length >= 2) { "Callsign must be at least 2 characters." }
            val ref = db.collection("users").document(uid).collection("friends").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "friendCode" to cleanCode,
                    "friendCallsign" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMatchRoom(
        roomName: String,
        mode: String,
        subMode: String,
        mapId: String,
        maxPlayers: Int,
        privateRoom: Boolean,
        hostCallsign: String,
        heroId: String
    ): Result<MatchRoom> {
        var path = "match_rooms"
        return try {
            val uid = requireUserId()
            val ref = db.collection("match_rooms").document()
            path = ref.path
            val roomCode = "BV${(1000..9999).random()}"
            val cleanName = roomName.trim().take(40).ifBlank { "$hostCallsign Lobby" }
            val payload = mapOf(
                "hostId" to uid,
                "roomCode" to roomCode,
                "roomName" to cleanName,
                "mode" to mode,
                "subMode" to subMode,
                "mapId" to mapId,
                "status" to "WAITING",
                "maxPlayers" to maxPlayers.coerceIn(2, 100).toLong(),
                "memberUids" to listOf(uid),
                "memberNames" to mapOf(uid to hostCallsign.take(24)),
                "privateRoom" to privateRoom,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()

            ref.collection("players").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "callsign" to hostCallsign.take(24),
                    "heroId" to heroId,
                    "ready" to true,
                    "posX" to 0.0,
                    "posY" to 0.0,
                    "posZ" to 0.0,
                    "yaw" to 0.0,
                    "hp" to 100L,
                    "kills" to 0L,
                    "deaths" to 0L,
                    "score" to 0L,
                    "team" to "ALPHA",
                    "memberUids" to listOf(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(
                MatchRoom(
                    id = ref.id,
                    hostId = uid,
                    roomCode = roomCode,
                    roomName = cleanName,
                    mode = mode,
                    subMode = subMode,
                    mapId = mapId,
                    status = "WAITING",
                    maxPlayers = maxPlayers.toLong(),
                    memberUids = listOf(uid),
                    memberNames = mapOf(uid to hostCallsign.take(24)),
                    privateRoom = privateRoom
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinMatchRoom(room: MatchRoom, callsign: String, heroId: String): Result<Unit> {
        var path = "match_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("match_rooms").document(room.id)
            path = ref.path
            val updatedMembers = (room.memberUids + uid).distinct()
            val updatedNames = room.memberNames.toMutableMap().apply { put(uid, callsign.take(24)) }
            ref.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "memberNames" to updatedNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            ref.collection("players").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "callsign" to callsign.take(24),
                    "heroId" to heroId,
                    "ready" to true,
                    "posX" to 0.0,
                    "posY" to 0.0,
                    "posZ" to 0.0,
                    "yaw" to 0.0,
                    "hp" to 100L,
                    "kills" to 0L,
                    "deaths" to 0L,
                    "score" to 0L,
                    "team" to if (updatedMembers.size % 2 == 0) "BRAVO" else "ALPHA",
                    "memberUids" to updatedMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startMatchRoom(roomId: String): Result<Unit> {
        val path = "match_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("match_rooms").document(roomId).update(
                mapOf(
                    "status" to "IN_PROGRESS",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishRoomTelemetry(
        roomId: String,
        x: Float, y: Float, z: Float, yaw: Float,
        hp: Int, kills: Int, deaths: Int, score: Int,
        memberUids: List<String>
    ): Result<Unit> {
        var path = "match_rooms/$roomId/players"
        return try {
            val uid = requireUserId()
            val ref = db.collection("match_rooms").document(roomId).collection("players").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "posX" to x.toDouble().coerceIn(-490.0, 490.0),
                    "posY" to y.toDouble().coerceIn(-50.0, 250.0),
                    "posZ" to z.toDouble().coerceIn(-490.0, 490.0),
                    "yaw" to yaw.toDouble(),
                    "hp" to hp.coerceIn(0, 1000).toLong(),
                    "kills" to kills.coerceIn(0, 500).toLong(),
                    "deaths" to deaths.coerceIn(0, 500).toLong(),
                    "score" to score.coerceIn(0, 100000).toLong(),
                    "memberUids" to memberUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
