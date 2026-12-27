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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.firebase.PlayerProfile
import com.example.game.data.CosmeticSkin
import com.example.game.data.HeroCatalog
import com.example.game.data.HeroDefinition
import com.example.game.data.HeroRole
import com.example.game.data.WeaponCatalog
import com.example.game.data.WeaponCategory
import com.example.game.data.WeaponDefinition
import com.example.ui.theme.ApexGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SolarAmber

@Composable
fun HeroesWeaponsScreen(
    profile: PlayerProfile,
    onEquipOrUnlockHero: (HeroDefinition) -> Unit,
    onUpgradeHero: (HeroDefinition) -> Unit,
    onEquipOrUnlockWeapon: (WeaponDefinition) -> Unit,
    onSelectScope: (String) -> Unit,
    onEquipOrBuySkin: (CosmeticSkin) -> Unit
) {
    var section by remember { mutableIntStateOf(0) } // 0=Heroes, 1=Weapons, 2=Optics & Skins
    var selectedRole by remember { mutableStateOf<HeroRole?>(null) }
    var selectedCat by remember { mutableStateOf<WeaponCategory?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("ARMORY", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(
                    "20 Heroes · 32 Weapons · Optics & Cosmetic Skins",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ApexGold.copy(alpha = 0.5f))
            ) {
                Text(
                    "${profile.credits} CR",
                    style = MaterialTheme.typography.labelMedium,
                    color = ApexGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            listOf("Heroes (20)", "Weapons (32)", "Customize").forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = section == idx,
                    onClick = { section = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                    modifier = Modifier.testTag("armory_tab_$idx")
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        when (section) {
            0 -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedRole == null,
                            onClick = { selectedRole = null },
                            label = { Text("All") }
                        )
                    }
                    items(HeroRole.entries) { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val list = remember(selectedRole) {
                    if (selectedRole == null) HeroCatalog.all else HeroCatalog.all.filter { it.role == selectedRole }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(list, key = { it.id }) { hero ->
                        val unlocked = hero.id in profile.unlockedHeroIds
                        val equipped = hero.id == profile.equippedHeroId
                        val skillLvl = profile.heroLevels[hero.id] ?: 1L
                        HeroArmoryCard(
                            hero = hero,
                            unlocked = unlocked,
                            equipped = equipped,
                            skillLvl = skillLvl,
                            onAction = { onEquipOrUnlockHero(hero) },
                            onUpgrade = { onUpgradeHero(hero) }
                        )
                    }
                }
            }

            1 -> {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCat == null,
                            onClick = { selectedCat = null },
                            label = { Text("All") }
                        )
                    }
                    items(WeaponCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val list = remember(selectedCat) {
                    if (selectedCat == null) WeaponCatalog.all else WeaponCatalog.all.filter { it.category == selectedCat }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(list, key = { it.id }) { weapon ->
                        val unlocked = weapon.id in profile.unlockedWeaponIds
                        val equipped = weapon.id == profile.equippedWeaponId || weapon.id == profile.equippedSecondaryId
                        WeaponArmoryCard(
                            weapon = weapon,
                            unlocked = unlocked,
                            equipped = equipped,
                            onAction = { onEquipOrUnlockWeapon(weapon) }
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text("OPTIC SCOPES", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                        Spacer(Modifier.height(8.dp))
                    }
                    items(WeaponCatalog.scopes, key = { it.id }) { scope ->
                        val active = profile.selectedScope == scope.id
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (active) ElectricCyan else SlateBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectScope(scope.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(scope.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("ADS FOV ${scope.zoomFov.toInt()}° · Reticle: ${scope.reticleStyle.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (active) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = ElectricCyan)
                                }
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("COSMETIC SKINS (ZERO PAY-TO-WIN)", style = MaterialTheme.typography.titleLarge, color = SolarAmber)
                        Spacer(Modifier.height(6.dp))
                    }
                    items(WeaponCatalog.skins, key = { it.id }) { skin ->
                        val owned = skin.id in profile.unlockedSkins
                        val active = profile.selectedSkin == skin.id
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (active) SolarAmber else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(skin.primaryTintHex))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .align(Alignment.BottomCenter)
                                                .background(Color(skin.accentTintHex))
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(skin.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                        Text(skin.rarity.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color(skin.accentTintHex))
                                    }
                                }
                                Button(
                                    onClick = { onEquipOrBuySkin(skin) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (active) EmeraldSafe else if (owned) ElectricCyan else SolarAmber,
                                        contentColor = Color(0xFF070C14)
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (active) "EQUIPPED" else if (owned) "EQUIP" else "${skin.costCredits} CR")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroArmoryCard(
    hero: HeroDefinition,
    unlocked: Boolean,
    equipped: Boolean,
    skillLvl: Long,
    onAction: () -> Unit,
    onUpgrade: () -> Unit
) {
    val accent = Color(hero.accentColorHex)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (equipped) accent else SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(hero.primaryColorHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(hero.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("${hero.role.label.uppercase()} · SKILL LV.$skillLvl", style = MaterialTheme.typography.labelSmall, color = accent)
                    }
                }
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (equipped) EmeraldSafe else if (unlocked) ElectricCyan else SolarAmber,
                        contentColor = Color(0xFF070C14)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    if (!unlocked) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(if (equipped) "ACTIVE" else if (unlocked) "EQUIP" else "${hero.unlockCost} CR")
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(hero.tagline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBar("HP ${hero.maxHp}", hero.maxHp / 160f, EmeraldSafe, Modifier.weight(1f))
                StatBar("ARM ${hero.armor}", hero.armor / 100f, ElectricCyan, Modifier.weight(1f))
                StatBar("SPD", (hero.moveSpeed - 6f) / 4f, SolarAmber, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tactical: ${hero.tacticalName} · Ultimate: ${hero.ultimateName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("\"${hero.voiceLine}\"", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (unlocked) {
                    OutlinedButton(
                        onClick = onUpgrade,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${skillLvl * 250} CR", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponArmoryCard(
    weapon: WeaponDefinition,
    unlocked: Boolean,
    equipped: Boolean,
    onAction: () -> Unit
) {
    val accent = Color(weapon.accentColorHex)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (equipped) accent else SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(weapon.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "${weapon.category.label.uppercase()} · MAG ${weapon.magSize} · ${weapon.rangeMeters.toInt()}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (equipped) EmeraldSafe else if (unlocked) ElectricCyan else SolarAmber,
                        contentColor = Color(0xFF070C14)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (equipped) "EQUIPPED" else if (unlocked) "EQUIP" else "${weapon.unlockCost} CR")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBar("DMG ${weapon.damage * weapon.pellets}", (weapon.damage * weapon.pellets) / 140f, SolarAmber, Modifier.weight(1f))
                StatBar("ROF ${weapon.fireRateRps}", weapon.fireRateRps / 16f, ElectricCyan, Modifier.weight(1f))
                StatBar("ACC", (1f - (weapon.spreadDeg / 7f)).coerceIn(0.1f, 1f), EmeraldSafe, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatBar(label: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0.05f, 1f) },
            color = color,
            trackColor = SlateBorder,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}
