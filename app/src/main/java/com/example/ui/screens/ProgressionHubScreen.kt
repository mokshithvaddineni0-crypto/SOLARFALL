package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.firebase.FriendEntry
import com.example.data.firebase.LeaderboardEntry
import com.example.data.firebase.PlayerProfile
import com.example.game.data.MissionDef
import com.example.game.data.ProgressionCatalog
import com.example.ui.theme.ApexGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SolarAmber

@Composable
fun ProgressionHubScreen(
    profile: PlayerProfile,
    leaderboard: List<LeaderboardEntry>,
    friends: List<FriendEntry>,
    onClaimDaily: () -> Unit,
    onClaimMission: (MissionDef) -> Unit,
    onClaimPassTier: (Int) -> Unit,
    onAddFriend: (String, String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Pass, 1=Missions, 2=Ranks, 3=Friends
    var friendCodeInput by remember { mutableStateOf("") }
    var friendNameInput by remember { mutableStateOf("") }
    val today = remember { System.currentTimeMillis() / 86_400_000L }
    val dailyReady = profile.lastDailyClaimDay < today

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("SEASON HUB", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Text("Battle Pass · Daily Rewards · Missions · Leaderboard · Friends", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Pass", "Missions", "Ranks", "Friends").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    shape = SegmentedButtonDefaults.itemShape(idx, 4)
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when (tab) {
            0 -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, ApexGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = ApexGold, modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("DAILY LOGIN STREAK · DAY ${profile.dailyStreak}", style = MaterialTheme.typography.labelMedium, color = ApexGold)
                                        Text(if (dailyReady) "Reward ready to claim!" else "Come back tomorrow", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Button(
                                    onClick = onClaimDaily,
                                    enabled = dailyReady,
                                    colors = ButtonDefaults.buttonColors(containerColor = ApexGold, contentColor = Color(0xFF070C14)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp).testTag("claim_daily_button")
                                ) {
                                    Text(if (dailyReady) "CLAIM" else "DONE")
                                }
                            }
                        }
                    }

                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Stars, contentDescription = null, tint = SolarAmber)
                            Spacer(Modifier.width(6.dp))
                            Text("BATTLE PASS · ${profile.battlePassXp} XP", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    items(ProgressionCatalog.battlePassTiers, key = { it.tier }) { tier ->
                        val unlocked = profile.battlePassXp >= tier.xpRequired
                        val claimed = tier.tier.toLong() in profile.claimedPassTiers
                        val prog = (profile.battlePassXp.toFloat() / tier.xpRequired).coerceIn(0f, 1f)
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (claimed) EmeraldSafe else if (unlocked) ApexGold else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("TIER ${tier.tier} — ${tier.rewardLabel}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { prog },
                                        color = if (unlocked) ApexGold else ElectricCyan,
                                        trackColor = SlateBorder,
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                    Text("${tier.xpRequired} Pass XP required", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = { onClaimPassTier(tier.tier) },
                                    enabled = unlocked && !claimed,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (claimed) "CLAIMED" else if (unlocked) "CLAIM" else "LOCKED")
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    items(ProgressionCatalog.missions, key = { it.id }) { m ->
                        val currentVal = when (m.metric) {
                            "kills" -> profile.kills
                            "headshots" -> profile.headshots
                            "wins" -> profile.wins
                            "matches" -> profile.matchesPlayed
                            "zombies" -> profile.zombiesEliminated
                            "damage" -> profile.totalDamage
                            else -> 0L
                        }.toInt()
                        val done = currentVal >= m.target
                        val claimed = m.id in profile.claimedMissions
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (claimed) EmeraldSafe else if (done) SolarAmber else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = if (done) EmeraldSafe else ElectricCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Text(m.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (currentVal.toFloat() / m.target).coerceIn(0f, 1f) },
                                        color = if (done) EmeraldSafe else SolarAmber,
                                        trackColor = SlateBorder,
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                                    )
                                    Text("$currentVal / ${m.target} · +${m.rewardXp} XP · +${m.rewardCredits} Cr", style = MaterialTheme.typography.labelSmall, color = ApexGold)
                                }
                                Button(
                                    onClick = { onClaimMission(m) },
                                    enabled = done && !claimed,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(if (claimed) "DONE" else if (done) "CLAIM" else "ACTIVE")
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = ApexGold)
                            Spacer(Modifier.width(6.dp))
                            Text("GLOBAL RANKED LEADERBOARD", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    if (leaderboard.isEmpty()) {
                        item {
                            Text("Play your first match to appear on the live global leaderboard.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 16.dp))
                        }
                    } else {
                        itemsIndexed(leaderboard, key = { _, e -> e.userId }) { idx, entry ->
                            val isMe = entry.userId == profile.userId
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isMe) SolarAmber else SlateBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("#${idx + 1}", style = MaterialTheme.typography.titleLarge, color = if (idx < 3) ApexGold else ElectricCyan, modifier = Modifier.width(38.dp))
                                        Column {
                                            Text(entry.callsign + if (isMe) " (YOU)" else "", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                            Text("${entry.rankTier} · LV ${entry.level} · ${entry.kills} Kills · ${entry.wins} Wins", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Text("${entry.rankPoints}", style = MaterialTheme.typography.titleLarge, color = SolarAmber)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("YOUR FRIEND CODE: ${profile.friendCode}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                                OutlinedTextField(
                                    value = friendCodeInput,
                                    onValueChange = { friendCodeInput = it },
                                    label = { Text("Friend Code (e.g. BV881204)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = friendNameInput,
                                    onValueChange = { friendNameInput = it },
                                    label = { Text("Squadmate Callsign") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onAddFriend(friendCodeInput, friendNameInput)
                                        friendCodeInput = ""
                                        friendNameInput = ""
                                    },
                                    enabled = friendCodeInput.trim().length >= 4 && friendNameInput.trim().length >= 2,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("ADD TO SQUAD LIST")
                                }
                            }
                        }
                    }
                    if (friends.isEmpty()) {
                        item {
                            Text("No squadmates added yet. Share your friend code or add a friend above.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(friends, key = { it.id }) { f ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(f.friendCallsign, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Code: ${f.friendCode}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                    }
                                    Text("SQUAD", style = MaterialTheme.typography.labelSmall, color = EmeraldSafe)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
