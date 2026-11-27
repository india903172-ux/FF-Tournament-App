package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.FirestorePaymentConfig
import com.example.data.FirestoreTransaction
import com.example.data.FirestoreUser
import com.example.data.NotificationUiModel
import com.example.data.TournamentUiModel
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyMatchesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.signOutFromFirebase
import com.example.ui.theme.BurntOrangeContainer
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.FFArenaTheme
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiFeedback

enum class ArenaTab(
    val routeId: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TOURNAMENTS("tournaments", "Arena", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    MY_MATCHES("my_matches", "Matches", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    WALLET("wallet", "Wallet", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FFArenaTheme {
                FreeFireTournamentApp()
            }
        }
    }
}

@Composable
fun FreeFireTournamentApp(
    viewModel: AppViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authUser by viewModel.authUser.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val profileSnapshot by viewModel.userProfileSnapshot.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val tournaments by viewModel.tournaments.collectAsStateWithLifecycle()
    val userTransactions by viewModel.userTransactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val paymentConfig by viewModel.paymentConfig.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allRegistrations by viewModel.allRegistrations.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(ArenaTab.TOURNAMENTS) }
    var showAdminScreen by rememberSaveable { mutableStateOf(false) }
    var lastFeedbackIsError by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(viewModel.hasNotificationPermission())
    }
    var promptedNotifOnce by rememberSaveable { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || viewModel.hasNotificationPermission()
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { event ->
            when (event) {
                is UiFeedback.Success -> {
                    lastFeedbackIsError = false
                    snackbarHostState.showSnackbar(event.message, duration = SnackbarDuration.Short)
                }
                is UiFeedback.Error -> {
                    lastFeedbackIsError = true
                    snackbarHostState.showSnackbar(event.message, duration = SnackbarDuration.Long)
                }
            }
        }
    }

    val currentUser = profileSnapshot.user

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null && !promptedNotifOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!viewModel.hasNotificationPermission()) {
                promptedNotifOnce = true
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val performLogout: () -> Unit = {
        showAdminScreen = false
        currentTab = ArenaTab.TOURNAMENTS
        signOutFromFirebase(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { viewModel.refreshAuth() }
        )
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = if (lastFeedbackIsError) DangerContainer else SuccessContainer,
                    contentColor = if (lastFeedbackIsError) DangerRed else SuccessEmerald
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(ObsidianBlack)
        ) {
            val activeFirebaseUser = authUser
            when {
                activeFirebaseUser == null -> {
                    AuthScreen(
                        onAuthSuccess = { viewModel.refreshAuth() }
                    )
                }

                !profileSnapshot.isLoaded -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmberOrange)
                    }
                }

                currentUser == null || !currentUser.profileCompleted -> {
                    ProfileSetupScreen(
                        existingUser = currentUser,
                        email = activeFirebaseUser.email.orEmpty(),
                        isBusy = isBusy,
                        onSaveProfile = viewModel::saveUserProfile,
                        onSignOut = performLogout
                    )
                }

                showAdminScreen && isAdmin -> {
                    AdminPanelScreen(
                        tournaments = tournaments,
                        allUsers = allUsers,
                        allTransactions = allTransactions,
                        allRegistrations = allRegistrations,
                        ownerConfig = paymentConfig,
                        onPublishRoom = viewModel::adminPublishRoom,
                        onResetRoom = viewModel::adminResetRoom,
                        onCreateTournament = viewModel::adminCreateTournament,
                        onUpdateTournament = viewModel::adminUpdateTournament,
                        onToggleTournamentJoining = viewModel::adminToggleTournamentJoining,
                        onDeleteTournament = viewModel::adminDeleteTournament,
                        onApproveAddCoins = viewModel::adminApproveAddCoins,
                        onRejectAddCoins = viewModel::adminRejectAddCoins,
                        onApproveWithdraw = viewModel::adminApproveWithdraw,
                        onRejectWithdraw = viewModel::adminRejectWithdraw,
                        onAwardPrize = viewModel::adminAwardPrize,
                        onAdjustUserCoins = viewModel::adminAdjustUserCoins,
                        onUpdatePaymentConfig = viewModel::adminUpdatePaymentConfig,
                        onUploadQrPhoto = viewModel::adminUploadQrPhoto,
                        onClearQrPhoto = viewModel::adminClearQrPhoto,
                        onSendBroadcast = viewModel::adminSendBroadcast,
                        onExitAdmin = { showAdminScreen = false }
                    )
                }

                else -> {
                    key(activeFirebaseUser.uid) {
                        val unreadCount = remember(notifications) { notifications.count { !it.isRead } }
                        val joinedTournaments = remember(tournaments) { tournaments.filter { it.isJoined } }

                        if (currentTab != ArenaTab.TOURNAMENTS) {
                            BackHandler { currentTab = ArenaTab.TOURNAMENTS }
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isExpanded = maxWidth >= 700.dp
                            if (isExpanded) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(WindowInsets.safeDrawing)
                                ) {
                                    NavigationRail(
                                        containerColor = CarbonSurface,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Spacer(modifier = Modifier.weight(1f))
                                        ArenaTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = FlameAmber,
                                                    selectedTextColor = FlameAmber,
                                                    indicatorColor = BurntOrangeContainer,
                                                    unselectedIconColor = TextSecondary,
                                                    unselectedTextColor = TextSecondary
                                                ),
                                                modifier = Modifier.testTag("nav_${tab.routeId}")
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        ArenaTabContent(
                                            currentTab = currentTab,
                                            user = currentUser,
                                            isAdmin = isAdmin,
                                            tournaments = tournaments,
                                            joinedTournaments = joinedTournaments,
                                            userTransactions = userTransactions,
                                            notifications = notifications,
                                            unreadCount = unreadCount,
                                            ownerConfig = paymentConfig,
                                            hasNotificationPermission = hasNotificationPermission,
                                            onSelectTab = { currentTab = it },
                                            onJoinTournament = viewModel::joinTournament,
                                            onSubmitAddCoins = viewModel::submitAddCoins,
                                            onSubmitWithdraw = viewModel::submitWithdraw,
                                            onMarkNotificationsRead = viewModel::markNotificationsRead,
                                            onRequestNotificationPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            },
                                            onOpenAdminPanel = { showAdminScreen = true },
                                            onLogout = performLogout
                                        )
                                    }
                                }
                            } else {
                                Scaffold(
                                    containerColor = ObsidianBlack,
                                    contentWindowInsets = WindowInsets.safeDrawing,
                                    bottomBar = {
                                        NavigationBar(
                                            containerColor = CarbonSurface,
                                            tonalElevation = 8.dp
                                        ) {
                                            ArenaTab.entries.forEach { tab ->
                                                val selected = currentTab == tab
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { currentTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                            contentDescription = tab.label
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = tab.label,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = FlameAmber,
                                                        selectedTextColor = FlameAmber,
                                                        indicatorColor = BurntOrangeContainer,
                                                        unselectedIconColor = TextSecondary,
                                                        unselectedTextColor = TextSecondary
                                                    ),
                                                    modifier = Modifier.testTag("nav_${tab.routeId}")
                                                )
                                            }
                                        }
                                    }
                                ) { scaffoldPadding ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(scaffoldPadding)
                                    ) {
                                        ArenaTabContent(
                                            currentTab = currentTab,
                                            user = currentUser,
                                            isAdmin = isAdmin,
                                            tournaments = tournaments,
                                            joinedTournaments = joinedTournaments,
                                            userTransactions = userTransactions,
                                            notifications = notifications,
                                            unreadCount = unreadCount,
                                            ownerConfig = paymentConfig,
                                            hasNotificationPermission = hasNotificationPermission,
                                            onSelectTab = { currentTab = it },
                                            onJoinTournament = viewModel::joinTournament,
                                            onSubmitAddCoins = viewModel::submitAddCoins,
                                            onSubmitWithdraw = viewModel::submitWithdraw,
                                            onMarkNotificationsRead = viewModel::markNotificationsRead,
                                            onRequestNotificationPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                            },
                                            onOpenAdminPanel = { showAdminScreen = true },
                                            onLogout = performLogout
                                        )
                                    }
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
private fun ArenaTabContent(
    currentTab: ArenaTab,
    user: FirestoreUser,
    isAdmin: Boolean,
    tournaments: List<TournamentUiModel>,
    joinedTournaments: List<TournamentUiModel>,
    userTransactions: List<FirestoreTransaction>,
    notifications: List<NotificationUiModel>,
    unreadCount: Int,
    ownerConfig: FirestorePaymentConfig?,
    hasNotificationPermission: Boolean,
    onSelectTab: (ArenaTab) -> Unit,
    onJoinTournament: (String) -> Unit,
    onSubmitAddCoins: (Int, String) -> Unit,
    onSubmitWithdraw: (Int, String, String) -> Unit,
    onMarkNotificationsRead: (List<NotificationUiModel>) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit
) {
    when (currentTab) {
        ArenaTab.TOURNAMENTS -> HomeScreen(
            user = user,
            tournaments = tournaments,
            unreadNotificationsCount = unreadCount,
            ownerConfig = ownerConfig,
            onOpenWallet = { onSelectTab(ArenaTab.WALLET) },
            onOpenMyMatches = { onSelectTab(ArenaTab.MY_MATCHES) },
            onJoinTournament = onJoinTournament,
            onSubmitAddCoins = onSubmitAddCoins
        )
        ArenaTab.MY_MATCHES -> MyMatchesScreen(
            joinedTournaments = joinedTournaments,
            notifications = notifications,
            onMarkNotificationsRead = onMarkNotificationsRead,
            onBrowseTournaments = { onSelectTab(ArenaTab.TOURNAMENTS) }
        )
        ArenaTab.WALLET -> WalletScreen(
            user = user,
            ownerConfig = ownerConfig,
            transactions = userTransactions,
            onSubmitAddCoins = onSubmitAddCoins,
            onSubmitWithdraw = onSubmitWithdraw
        )
        ArenaTab.PROFILE -> ProfileScreen(
            user = user,
            isAdmin = isAdmin,
            hasNotificationPermission = hasNotificationPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
            onOpenAdminPanel = onOpenAdminPanel,
            onLogout = onLogout
        )
    }
}
