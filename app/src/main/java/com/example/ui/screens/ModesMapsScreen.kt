package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.firebase.MatchRoom
import com.example.game.data.GameModeType
import com.example.game.data.MapCatalog
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SolarAmber

@Composable
fun ModesMapsScreen(
    selectedMode: GameModeType,
    selectedSubMode: String,
    selectedMapId: String,
    rooms: List<MatchRoom>,
    activeRoom: MatchRoom?,
    onSelectMode: (GameModeType) -> Unit,
    onSelectSubMode: (String) -> Unit,
    onSelectMap: (String) -> Unit,
    onCreateRoom: (String, Boolean) -> Unit,
    onJoinRoom: (MatchRoom) -> Unit,
    onLaunchSoloOrSquad: () -> Unit,
    onLaunchRoom: () -> Unit
) {
    var roomName by remember { mutableStateOf("") }
    var privateRoom by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("DEPLOY & MULTIPLAYER", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Text("Choose game mode, open-world map, or create/join live Firestore match rooms.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // 4 Game Modes
        item {
            Text("GAME MODES", style = MaterialTheme.typography.labelLarge, color = SolarAmber)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GameModeType.entries.forEach { mode ->
                    val active = mode == selectedMode
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (active) SolarAmber else SlateBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectMode(mode) }
                            .testTag("mode_card_${mode.name}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(mode.label.uppercase(), style = MaterialTheme.typography.titleLarge, color = if (active) SolarAmber else MaterialTheme.colorScheme.onSurface)
                                Surface(
                                    color = (if (active) SolarAmber else ElectricCyan).copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "${mode.shortCode} · ${mode.defaultPlayers}P",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) SolarAmber else ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(mode.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (active) {
                                Spacer(Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(mode.subModes) { sub ->
                                        FilterChip(
                                            selected = sub == selectedSubMode,
                                            onClick = { onSelectSubMode(sub) },
                                            label = { Text(sub) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6 Open-World Maps
        item {
            Text("SELECT MAP (6 ENVIRONMENTS)", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
            Spacer(Modifier.height(6.dp))
        }
        items(MapCatalog.all, key = { it.id }) { map ->
            val active = map.id == selectedMapId
            val drawable = mapDrawableFor(map.id)
            val preview = if (LocalInspectionMode.current) painterResource(drawable) else null
            Surface(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, if (active) ElectricCyan else SlateBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clickable { onSelectMap(map.id) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = drawable,
                        contentDescription = map.name,
                        placeholder = preview,
                        error = preview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(ObsidianVoid.copy(alpha = 0.92f), ObsidianVoid.copy(alpha = 0.35f))))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(map.name.uppercase(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text(map.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            Text(
                                "${map.weather.name.replace('_', ' ')} · ${(map.mapHalfSize * 2).toInt()}m²",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                        if (active) {
                            Surface(color = ElectricCyan, shape = RoundedCornerShape(8.dp)) {
                                Text("SELECTED", style = MaterialTheme.typography.labelSmall, color = Color(0xFF070C14), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        // Instant Launch
        item {
            Button(
                onClick = onLaunchSoloOrSquad,
                colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = Color(0xFF070C14)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("deploy_launch_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("DEPLOY TO ${selectedMode.label.uppercase()} (${selectedSubMode.uppercase()})", style = MaterialTheme.typography.labelLarge)
            }
        }

        // Active Room banner
        if (activeRoom != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, EmeraldSafe),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("ACTIVE ROOM · ${activeRoom.roomCode}", style = MaterialTheme.typography.labelMedium, color = EmeraldSafe)
                        Text(activeRoom.roomName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("Players (${activeRoom.memberUids.size}/${activeRoom.maxPlayers}): ${activeRoom.memberNames.values.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onLaunchRoom,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSafe, contentColor = Color(0xFF070C14)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("START SQUAD MATCH", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Create Online Match Room
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("CREATE MULTIPLAYER ROOM", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    OutlinedTextField(
                        value = roomName,
                        onValueChange = { roomName = it },
                        label = { Text("Room Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (privateRoom) Icons.Rounded.Lock else Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (privateRoom) "Private Invite Room" else "Public Discovery", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Switch(checked = privateRoom, onCheckedChange = { privateRoom = it })
                    }
                    Button(
                        onClick = {
                            onCreateRoom(roomName, privateRoom)
                            roomName = ""
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_room_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("HOST ROOM ON FIREBASE")
                    }
                }
            }
        }

        // Public Rooms List
        item {
            Text("LIVE PUBLIC LOBBIES (${rooms.size})", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
        }
        if (rooms.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No public rooms open right now. Host one above to invite friends & squadmates!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(rooms, key = { it.id }) { room ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(room.roomName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${room.mode} · ${room.roomCode} · ${room.memberUids.size}/${room.maxPlayers} · ${room.status}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        Button(
                            onClick = { onJoinRoom(room) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("JOIN")
                        }
                    }
                }
            }
        }
    }
}
