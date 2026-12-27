package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.BattleverseRepository
import com.example.data.firebase.signOutFromBattleverse
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.HeroesWeaponsScreen
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.ModesMapsScreen
import com.example.ui.screens.ProgressionHubScreen
import com.example.ui.screens.SettingsProfileScreen
import com.example.ui.theme.BasaltSurface
import com.example.ui.theme.BattleverseTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SolarAmber
import com.example.ui.viewmodel.BattleverseViewModel
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BattleverseTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            BattleverseAuthenticatedApp(currentUserId = user.uid)
        }
    }
}

@Composable
private fun BattleverseAuthenticatedApp(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: BattleverseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                BattleverseViewModel(BattleverseRepository(db), currentUserId)
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val friendsState by vm.friendsState.collectAsStateWithLifecycle()
    val historyState by vm.matchHistoryState.collectAsStateWithLifecycle()
    val roomsState by vm.publicRoomsState.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val selectedSubMode by vm.selectedSubMode.collectAsStateWithLifecycle()
    val selectedMapId by vm.selectedMapId.collectAsStateWithLifecycle()
    val inMatch by vm.inMatch.collectAsStateWithLifecycle()
    val activeRoom by vm.activeRoom.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        val msg = toastMsg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    when (val pState = profileState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SolarAmber)
                    Text(
                        "SYNCING BATTLEVERSE PROFILE...",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Unable to sync cloud profile: ${pState.message}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (inMatch) {
                BattleScreen(
                    profile = profile,
                    mode = selectedMode,
                    subMode = selectedSubMode,
                    mapId = selectedMapId,
                    onMatchFinishedSave = vm::completeMatch,
                    onExitToLobby = vm::exitMatch
                )
            } else {
                val leaderboard = (leaderboardState as? UiState.Success)?.data ?: emptyList()
                val friends = (friendsState as? UiState.Success)?.data ?: emptyList()
                val history = (historyState as? UiState.Success)?.data ?: emptyList()
                val rooms = (roomsState as? UiState.Success)?.data ?: emptyList()

                BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
                    val useRail = maxWidth >= 700.dp

                    val contentBody: @Composable (Modifier) -> Unit = { mod ->
                        Box(modifier = mod) {
                            when (activeTab) {
                                MainTab.LOBBY -> HomeLobbyScreen(
                                    profile = profile,
                                    selectedMode = selectedMode,
                                    selectedSubMode = selectedSubMode,
                                    selectedMapId = selectedMapId,
                                    onPlayClicked = vm::launchMatch,
                                    onOpenDeploy = { vm.selectTab(MainTab.DEPLOY) },
                                    onOpenArmory = { vm.selectTab(MainTab.ARMORY) },
                                    onOpenHub = { vm.selectTab(MainTab.HUB) },
                                    onOpenSettings = { vm.selectTab(MainTab.PROFILE) }
                                )
                                MainTab.ARMORY -> HeroesWeaponsScreen(
                                    profile = profile,
                                    onEquipOrUnlockHero = vm::equipOrUnlockHero,
                                    onUpgradeHero = vm::upgradeHeroSkill,
                                    onEquipOrUnlockWeapon = vm::equipOrUnlockWeapon,
                                    onSelectScope = vm::selectScope,
                                    onEquipOrBuySkin = vm::equipOrBuySkin
                                )
                                MainTab.DEPLOY -> ModesMapsScreen(
                                    selectedMode = selectedMode,
                                    selectedSubMode = selectedSubMode,
                                    selectedMapId = selectedMapId,
                                    rooms = rooms,
                                    activeRoom = activeRoom,
                                    onSelectMode = vm::selectMode,
                                    onSelectSubMode = vm::selectSubMode,
                                    onSelectMap = vm::selectMap,
                                    onCreateRoom = vm::createRoom,
                                    onJoinRoom = vm::joinRoom,
                                    onLaunchSoloOrSquad = vm::launchMatch,
                                    onLaunchRoom = vm::launchRoomMatch
                                )
                                MainTab.HUB -> ProgressionHubScreen(
                                    profile = profile,
                                    leaderboard = leaderboard,
                                    friends = friends,
                                    onClaimDaily = vm::claimDailyReward,
                                    onClaimMission = vm::claimMission,
                                    onClaimPassTier = vm::claimPassTier,
                                    onAddFriend = vm::addFriend
                                )
                                MainTab.PROFILE -> SettingsProfileScreen(
                                    profile = profile,
                                    history = history,
                                    onUpdateSettings = vm::updateSettings,
                                    onSignOut = { signOutFromBattleverse(credentialManager, scope) }
                                )
                            }
                        }
                    }

                    if (useRail) {
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            containerColor = ObsidianVoid,
                            contentWindowInsets = WindowInsets.safeDrawing
                        ) { padding ->
                            Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                                NavigationRail(containerColor = BasaltSurface) {
                                    MainTab.entries.forEach { tab ->
                                        NavigationRailItem(
                                            selected = activeTab == tab,
                                            onClick = { vm.selectTab(tab) },
                                            icon = { Icon(tabIcon(tab, activeTab == tab), contentDescription = tab.label) },
                                            label = { Text(tab.label) }
                                        )
                                    }
                                }
                                contentBody(Modifier.weight(1f).fillMaxSize())
                            }
                        }
                    } else {
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            containerColor = ObsidianVoid,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                NavigationBar(
                                    containerColor = BasaltSurface,
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        NavigationBarItem(
                                            selected = activeTab == tab,
                                            onClick = { vm.selectTab(tab) },
                                            icon = { Icon(tabIcon(tab, activeTab == tab), contentDescription = tab.label) },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = SolarAmber,
                                                selectedTextColor = SolarAmber,
                                                unselectedIconColor = InkMuted,
                                                unselectedTextColor = InkMuted,
                                                indicatorColor = SolarAmber.copy(alpha = 0.16f)
                                            )
                                        )
                                    }
                                }
                            }
                        ) { padding ->
                            contentBody(Modifier.fillMaxSize().padding(padding).windowInsetsPadding(WindowInsets(0, 0, 0, 0)))
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.LOBBY -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    MainTab.ARMORY -> if (selected) Icons.Rounded.Shield else Icons.Outlined.Shield
    MainTab.DEPLOY -> if (selected) Icons.Rounded.Public else Icons.Outlined.Public
    MainTab.HUB -> if (selected) Icons.Rounded.EmojiEvents else Icons.Outlined.EmojiEvents
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
