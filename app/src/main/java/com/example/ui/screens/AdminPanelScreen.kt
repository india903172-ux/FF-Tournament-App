package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.OwnerConfigEntity
import com.example.data.RegistrationEntity
import com.example.data.RequestStatus
import com.example.data.TournamentCategory
import com.example.data.TournamentEntity
import com.example.data.TournamentStatus
import com.example.data.TournamentUiModel
import com.example.data.TransactionType
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
import com.example.ui.components.QrCodeCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BurntOrangeContainer
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmberContainer

@Composable
fun AdminPanelScreen(
    tournaments: List<TournamentUiModel>,
    allUsers: List<UserEntity>,
    allTransactions: List<WalletTransactionEntity>,
    allRegistrations: List<RegistrationEntity>,
    ownerConfig: OwnerConfigEntity?,
    onPublishRoom: (tournamentId: String, roomId: String, roomPass: String, status: TournamentStatus) -> Unit,
    onResetRoom: (tournamentId: String) -> Unit,
    onCreateTournament: (
        category: TournamentCategory,
        title: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        roomId: String,
        roomPassword: String
    ) -> Unit,
    onUpdateTournament: (
        tournamentId: String,
        category: TournamentCategory,
        title: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        roomId: String,
        roomPassword: String
    ) -> Unit,
    onDeleteTournament: (tournamentId: String) -> Unit,
    onApproveAddCoins: (txId: Long) -> Unit,
    onRejectAddCoins: (txId: Long, reason: String) -> Unit,
    onApproveWithdraw: (txId: Long, payoutNote: String) -> Unit,
    onRejectWithdraw: (txId: Long, reason: String) -> Unit,
    onAwardPrize: (phone: String, coins: Int, tournamentTitle: String, reason: String) -> Unit,
    onAdjustUserCoins: (userId: Long, newCoins: Int, reason: String) -> Unit,
    onUpdatePaymentConfig: (upiId: String, merchantName: String, qrSeed: String) -> Unit,
    onUploadQrPhoto: (Uri) -> Unit,
    onClearQrPhoto: () -> Unit,
    onChangeControlKey: (newKey: String) -> Unit,
    onExitAdmin: () -> Unit
) {
    BackHandler { onExitAdmin() }

    var adminTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tournaments", "UPI & QR", "Add Coins", "Withdraws", "Prizes & Players")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Surface(color = CarbonSurface, tonalElevation = 4.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onExitAdmin,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit Admin Panel",
                            tint = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ADMIN PANEL CONTROL",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = FlameAmber
                        )
                        Text(
                            text = "${tournaments.size} Matches • ${allUsers.size} Players • ${allRegistrations.size} Entries",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = adminTab,
                    containerColor = CarbonSurface,
                    contentColor = EmberOrange,
                    edgePadding = 12.dp,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[adminTab]),
                            color = EmberOrange
                        )
                    }
                ) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = adminTab == idx,
                            onClick = { adminTab = idx },
                            text = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (adminTab == idx) EmberOrange else TextSecondary
                                )
                            },
                            modifier = Modifier.testTag("admin_tab_$idx")
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (adminTab) {
                0 -> AdminTournamentsTab(
                    tournaments = tournaments,
                    allRegistrations = allRegistrations,
                    onPublishRoom = onPublishRoom,
                    onResetRoom = onResetRoom,
                    onCreateTournament = onCreateTournament,
                    onUpdateTournament = onUpdateTournament,
                    onDeleteTournament = onDeleteTournament
                )
                1 -> AdminUpiAndQrTab(
                    ownerConfig = ownerConfig,
                    onUpdatePaymentConfig = onUpdatePaymentConfig,
                    onUploadQrPhoto = onUploadQrPhoto,
                    onClearQrPhoto = onClearQrPhoto,
                    onChangeControlKey = onChangeControlKey
                )
                2 -> AdminAddCoinsTab(
                    transactions = allTransactions.filter { it.type == TransactionType.ADD_COINS },
                    onApprove = onApproveAddCoins,
                    onReject = onRejectAddCoins
                )
                3 -> AdminWithdrawsTab(
                    transactions = allTransactions.filter { it.type == TransactionType.WITHDRAW },
                    onApprove = onApproveWithdraw,
                    onReject = onRejectWithdraw
                )
                4 -> AdminPrizesAndPlayersTab(
                    tournaments = tournaments,
                    allUsers = allUsers,
                    onAwardPrize = onAwardPrize,
                    onAdjustUserCoins = onAdjustUserCoins
                )
            }
        }
    }
}

@Composable
private fun AdminTournamentsTab(
    tournaments: List<TournamentUiModel>,
    allRegistrations: List<RegistrationEntity>,
    onPublishRoom: (String, String, String, TournamentStatus) -> Unit,
    onResetRoom: (String) -> Unit,
    onCreateTournament: (
        TournamentCategory, String, Int, Int, Int, Int, String, TournamentStatus, String, String
    ) -> Unit,
    onUpdateTournament: (
        String, TournamentCategory, String, Int, Int, Int, Int, String, TournamentStatus, String, String
    ) -> Unit,
    onDeleteTournament: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTournament by remember { mutableStateOf<TournamentEntity?>(null) }
    var deletingTournament by remember { mutableStateOf<TournamentEntity?>(null) }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                color = BurntOrangeContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Create, edit, or delete any tournament directly inside the app. Edit fees, prizes, schedule, max slots, or Room ID & Password anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FlameAmber,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            Button(
                onClick = { showCreateDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmberOrange,
                    contentColor = ObsidianBlack
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("admin_create_tournament_button")
            ) {
                Icon(Icons.Filled.AddCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("CREATE NEW TOURNAMENT", fontWeight = FontWeight.Bold)
            }
        }

        items(tournaments, key = { it.tournament.id }) { model ->
            val t = model.tournament
            val joinedPlayers = allRegistrations.filter { it.tournamentId == t.id }
            var roomId by remember(t.id, t.roomId) { mutableStateOf(t.roomId) }
            var roomPass by remember(t.id, t.roomPassword) { mutableStateOf(t.roomPassword) }
            var status by remember(t.id, t.status) { mutableStateOf(t.status) }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CharcoalCard,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${t.category.displayName} • ${t.title}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Joined: ${model.joinedCount}/${t.maxPlayers} • Entry: ${t.entryCoins} • Kill: ${t.perKillCoins} • Booyah: ${t.booyahCoins}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(
                            text = t.scheduleText.uppercase(),
                            containerColor = if (t.status == TournamentStatus.LIVE) SuccessContainer else WarmAmberContainer,
                            contentColor = if (t.status == TournamentStatus.LIVE) SuccessEmerald else FlameAmber
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { editingTournament = t },
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, EmberOrange.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("admin_edit_tournament_${t.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = EmberOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Match Details", color = EmberOrange, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { deletingTournament = t },
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_delete_tournament_${t.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Match", tint = DangerRed)
                        }
                    }

                    val fieldColors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmberOrange,
                        unfocusedBorderColor = SlateBorder,
                        focusedLabelColor = EmberOrange
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = roomId,
                            onValueChange = { roomId = it },
                            label = { Text("Room ID") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_room_id_${t.id}")
                        )
                        OutlinedTextField(
                            value = roomPass,
                            onValueChange = { roomPass = it },
                            label = { Text("Password") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_room_pass_${t.id}")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(TournamentStatus.LIVE, TournamentStatus.UPCOMING, TournamentStatus.COMPLETED).forEach { opt ->
                            FilterChip(
                                selected = status == opt,
                                onClick = { status = opt },
                                label = { Text(opt.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmberOrange,
                                    selectedLabelColor = ObsidianBlack,
                                    containerColor = ObsidianBlack,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val targetStatus = if (status == TournamentStatus.UPCOMING) {
                                    TournamentStatus.LIVE
                                } else {
                                    status
                                }
                                onPublishRoom(t.id, roomId, roomPass, targetStatus)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmberOrange,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("admin_publish_room_${t.id}")
                        ) {
                            Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Publish & Push Alert", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { onResetRoom(t.id) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reset", tint = TextSecondary)
                        }
                    }

                    if (joinedPlayers.isNotEmpty()) {
                        Text(
                            text = "Joined Players: " + joinedPlayers.joinToString { "${it.playerName} (${it.playerFfUid})" },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        TournamentEditorDialog(
            existing = null,
            onDismiss = { showCreateDialog = false },
            onSave = { category, title, entry, perKill, booyah, maxPlayers, schedule, status, roomId, roomPass ->
                onCreateTournament(category, title, entry, perKill, booyah, maxPlayers, schedule, status, roomId, roomPass)
                showCreateDialog = false
            }
        )
    }

    editingTournament?.let { current ->
        TournamentEditorDialog(
            existing = current,
            onDismiss = { editingTournament = null },
            onSave = { category, title, entry, perKill, booyah, maxPlayers, schedule, status, roomId, roomPass ->
                onUpdateTournament(
                    current.id,
                    category,
                    title,
                    entry,
                    perKill,
                    booyah,
                    maxPlayers,
                    schedule,
                    status,
                    roomId,
                    roomPass
                )
                editingTournament = null
            }
        )
    }

    deletingTournament?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { deletingTournament = null },
            containerColor = CharcoalCard,
            title = {
                Text("Delete Tournament?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Are you sure you want to delete '${toDelete.title}'? All player registrations for this match will also be removed.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTournament(toDelete.id)
                        deletingTournament = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_delete_tournament_button")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTournament = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TournamentEditorDialog(
    existing: TournamentEntity?,
    onDismiss: () -> Unit,
    onSave: (
        category: TournamentCategory,
        title: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus,
        roomId: String,
        roomPassword: String
    ) -> Unit
) {
    var category by remember(existing) { mutableStateOf(existing?.category ?: TournamentCategory.BATTLE_ROYALE) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var entryText by remember(existing) { mutableStateOf((existing?.entryCoins ?: 10).toString()) }
    var perKillText by remember(existing) { mutableStateOf((existing?.perKillCoins ?: 5).toString()) }
    var booyahText by remember(existing) { mutableStateOf((existing?.booyahCoins ?: 50).toString()) }
    var maxPlayersText by remember(existing) { mutableStateOf((existing?.maxPlayers ?: 30).toString()) }
    var scheduleText by remember(existing) { mutableStateOf(existing?.scheduleText ?: "Upcoming 8 PM") }
    var status by remember(existing) { mutableStateOf(existing?.status ?: TournamentStatus.UPCOMING) }
    var roomId by remember(existing) { mutableStateOf(existing?.roomId ?: "") }
    var roomPassword by remember(existing) { mutableStateOf(existing?.roomPassword ?: "") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = SlateBorder,
        focusedLabelColor = EmberOrange
    )

    val entryVal = entryText.toIntOrNull() ?: -1
    val killVal = perKillText.toIntOrNull() ?: 0
    val booyahVal = booyahText.toIntOrNull() ?: 0
    val maxPlayersVal = maxPlayersText.toIntOrNull() ?: 30
    val isValid = title.trim().length >= 3 && entryVal >= 0 && killVal >= 0 && booyahVal > 0 && maxPlayersVal in 2..100

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalCard,
        title = {
            Text(
                text = if (existing == null) "Create Tournament" else "Edit Tournament",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Mode / Category", style = MaterialTheme.typography.labelLarge, color = FlameAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TournamentCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.displayName, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmberOrange,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianBlack,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Match Title") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_tournament_title")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = entryText,
                        onValueChange = { entryText = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Entry Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_tournament_entry")
                    )
                    OutlinedTextField(
                        value = perKillText,
                        onValueChange = { perKillText = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Per Kill") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_tournament_kill")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = booyahText,
                        onValueChange = { booyahText = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Booyah Prize") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_tournament_booyah")
                    )
                    OutlinedTextField(
                        value = maxPlayersText,
                        onValueChange = { maxPlayersText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Max Players") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_tournament_max_players")
                    )
                }

                OutlinedTextField(
                    value = scheduleText,
                    onValueChange = { scheduleText = it },
                    label = { Text("Schedule / Time Label") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_tournament_schedule")
                )

                Text("Status", style = MaterialTheme.typography.labelLarge, color = FlameAmber)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TournamentStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmberOrange,
                                selectedLabelColor = ObsidianBlack,
                                containerColor = ObsidianBlack,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roomId,
                        onValueChange = { roomId = it },
                        label = { Text("Room ID (Optional)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = roomPassword,
                        onValueChange = { roomPassword = it },
                        label = { Text("Room Pass (Optional)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        category,
                        title,
                        entryVal,
                        killVal,
                        booyahVal,
                        maxPlayersVal,
                        scheduleText,
                        status,
                        roomId,
                        roomPassword
                    )
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmberOrange,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier.testTag("editor_tournament_save_button")
            ) {
                Text(if (existing == null) "Create Match" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun AdminUpiAndQrTab(
    ownerConfig: OwnerConfigEntity?,
    onUpdatePaymentConfig: (upiId: String, merchantName: String, qrSeed: String) -> Unit,
    onUploadQrPhoto: (Uri) -> Unit,
    onClearQrPhoto: () -> Unit,
    onChangeControlKey: (newKey: String) -> Unit
) {
    var upiId by remember(ownerConfig?.upiId) { mutableStateOf(ownerConfig?.upiId ?: "ffarena.owner@okaxis") }
    var merchantName by remember(ownerConfig?.merchantName) {
        mutableStateOf(ownerConfig?.merchantName ?: "Free Fire Tournament")
    }
    var qrSeed by remember(ownerConfig?.qrSeed) { mutableStateOf(ownerConfig?.qrSeed ?: "TIGER-ARENA-QR-001") }
    var newAdminKey by remember { mutableStateOf("") }

    val qrPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadQrPhoto(uri)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = SlateBorder,
        focusedLabelColor = EmberOrange
    )

    val qrImagePath = ownerConfig?.qrImagePath.orEmpty()
    val hasCustomQr = qrImagePath.isNotBlank()
    val previewPayload = "upi://pay?pa=$upiId&pn=$merchantName&am=20&cu=INR&tn=$qrSeed"

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CharcoalCard,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, EmberOrange.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = EmberOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "QR CODE PHOTO & LIVE PREVIEW",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        StatusBadge(
                            text = if (hasCustomQr) "CUSTOM PHOTO" else "AUTO QR",
                            containerColor = if (hasCustomQr) SuccessContainer else WarmAmberContainer,
                            contentColor = if (hasCustomQr) SuccessEmerald else FlameAmber
                        )
                    }

                    Text(
                        text = "Upload your PhonePe / GPay / Paytm QR code screenshot or photo. Users will see this exact QR and UPI ID on the Join Match & Add Coins screens.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    QrCodeCard(
                        payload = previewPayload,
                        subtitle = if (hasCustomQr) "CUSTOM OWNER QR • $upiId" else "AUTO UPI QR • $upiId",
                        qrImagePath = qrImagePath,
                        qrSize = 184.dp
                    )

                    Button(
                        onClick = {
                            qrPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmberOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_upload_qr_photo_button")
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasCustomQr) "CHANGE QR CODE PHOTO" else "UPLOAD QR CODE PHOTO",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (hasCustomQr) {
                        OutlinedButton(
                            onClick = onClearQrPhoto,
                            border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("admin_clear_qr_photo_button")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, tint = TextSecondary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset to Auto-Generated UPI QR", color = TextSecondary)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CharcoalCard,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "EDIT OWNER UPI ID & DETAILS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Owner UPI ID (e.g. yourname@okaxis)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_upi_id_input")
                    )
                    OutlinedTextField(
                        value = merchantName,
                        onValueChange = { merchantName = it },
                        label = { Text("Merchant / Payee Display Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_merchant_name_input")
                    )
                    OutlinedTextField(
                        value = qrSeed,
                        onValueChange = { qrSeed = it },
                        label = { Text("QR Note / Seed Reference") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_qr_seed_input")
                    )
                    Button(
                        onClick = { onUpdatePaymentConfig(upiId, merchantName, qrSeed) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmberOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("admin_save_upi_button")
                    ) {
                        Text("SAVE UPI SETTINGS", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CharcoalCard,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CHANGE ADMIN CONTROL KEY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = newAdminKey,
                        onValueChange = { newAdminKey = it },
                        label = { Text("New Control Key (Min 6 chars)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            onChangeControlKey(newAdminKey)
                            newAdminKey = ""
                        },
                        enabled = newAdminKey.trim().length >= 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("UPDATE ADMIN KEY", color = FlameAmber, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAddCoinsTab(
    transactions: List<WalletTransactionEntity>,
    onApprove: (Long) -> Unit,
    onReject: (Long, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (transactions.isEmpty()) {
            item {
                Text(
                    text = "No Add Coins requests yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CharcoalCard,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tx.userName} (${tx.userPhone})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "+${tx.amountCoins} Coins (₹${tx.amountCoins}) • ${tx.details}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FlameAmber
                                )
                            }
                            StatusBadge(
                                text = tx.status.label.uppercase(),
                                containerColor = when (tx.status) {
                                    RequestStatus.APPROVED -> SuccessContainer
                                    RequestStatus.REJECTED -> DangerContainer
                                    else -> WarmAmberContainer
                                },
                                contentColor = when (tx.status) {
                                    RequestStatus.APPROVED -> SuccessEmerald
                                    RequestStatus.REJECTED -> DangerRed
                                    else -> FlameAmber
                                }
                            )
                        }

                        if (tx.status == RequestStatus.PENDING) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onApprove(tx.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SuccessEmerald,
                                        contentColor = ObsidianBlack
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_approve_add_${tx.id}")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Approve & Credit", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onReject(tx.id, "UTR not received") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, tint = DangerRed)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", color = DangerRed)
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
private fun AdminWithdrawsTab(
    transactions: List<WalletTransactionEntity>,
    onApprove: (Long, String) -> Unit,
    onReject: (Long, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (transactions.isEmpty()) {
            item {
                Text(
                    text = "No Withdraw requests yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                var payoutNote by remember(tx.id) { mutableStateOf("") }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CharcoalCard,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tx.userName} (${tx.userPhone})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${tx.amountCoins} Coins (₹${tx.amountCoins}) • ${tx.method}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FlameAmber
                                )
                                Text(
                                    text = "Target: ${tx.details}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            StatusBadge(
                                text = tx.status.label.uppercase(),
                                containerColor = when (tx.status) {
                                    RequestStatus.APPROVED -> SuccessContainer
                                    RequestStatus.REJECTED -> DangerContainer
                                    else -> WarmAmberContainer
                                },
                                contentColor = when (tx.status) {
                                    RequestStatus.APPROVED -> SuccessEmerald
                                    RequestStatus.REJECTED -> DangerRed
                                    else -> FlameAmber
                                }
                            )
                        }

                        if (tx.status == RequestStatus.PENDING) {
                            OutlinedTextField(
                                value = payoutNote,
                                onValueChange = { payoutNote = it },
                                label = {
                                    Text(
                                        if (tx.method.contains("Redeem", ignoreCase = true)) {
                                            "Enter Play Store Redeem Code"
                                        } else {
                                            "Enter UPI / Paytm Payout Ref"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onApprove(tx.id, payoutNote) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SuccessEmerald,
                                        contentColor = ObsidianBlack
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text("Approve Payout", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onReject(tx.id, "Declined by Admin") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                ) {
                                    Text("Reject & Refund", color = DangerRed)
                                }
                            }
                        } else if (tx.adminNote.isNotBlank()) {
                            Text(
                                text = "Note: ${tx.adminNote}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SuccessEmerald
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPrizesAndPlayersTab(
    tournaments: List<TournamentUiModel>,
    allUsers: List<UserEntity>,
    onAwardPrize: (phone: String, coins: Int, tournamentTitle: String, reason: String) -> Unit,
    onAdjustUserCoins: (userId: Long, newCoins: Int, reason: String) -> Unit
) {
    var prizePhone by remember { mutableStateOf("") }
    var prizeCoins by remember { mutableStateOf("") }
    var prizeMatch by remember { mutableStateOf(tournaments.firstOrNull()?.tournament?.title ?: "BR Solo Match #1") }
    var prizeReason by remember { mutableStateOf("Booyah + Kills") }
    var editingPlayer by remember { mutableStateOf<UserEntity?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = SlateBorder,
        focusedLabelColor = EmberOrange
    )

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CharcoalCard,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = FlameAmber)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "AWARD KILL / BOOYAH COINS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    OutlinedTextField(
                        value = prizePhone,
                        onValueChange = { prizePhone = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("Winner Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = prizeCoins,
                        onValueChange = { prizeCoins = it.filter { c -> c.isDigit() }.take(5) },
                        label = { Text("Prize Coins to Credit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = prizeMatch,
                        onValueChange = { prizeMatch = it },
                        label = { Text("Match Title") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = prizeReason,
                        onValueChange = { prizeReason = it },
                        label = { Text("Reason (e.g., 4 Kills + Booyah)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onAwardPrize(
                                prizePhone,
                                prizeCoins.toIntOrNull() ?: 0,
                                prizeMatch,
                                prizeReason
                            )
                        },
                        enabled = prizePhone.length >= 10 && (prizeCoins.toIntOrNull() ?: 0) > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmberOrange,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("CREDIT PRIZE COINS", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (allUsers.isNotEmpty()) {
            item {
                Text(
                    text = "REGISTERED PLAYERS (${allUsers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )
            }
            items(allUsers, key = { it.id }) { player ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CharcoalCard,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${player.ffName} (UID: ${player.ffUid})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Phone: ${player.phoneNumber} • ${player.walletCoins} Coins",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FlameAmber
                            )
                        }
                        OutlinedButton(
                            onClick = { editingPlayer = player },
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Player Coins", tint = EmberOrange, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit Coins", color = EmberOrange, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    editingPlayer?.let { player ->
        var coinText by remember(player.id) { mutableStateOf(player.walletCoins.toString()) }
        var reasonText by remember(player.id) { mutableStateOf("Admin wallet adjustment") }
        AlertDialog(
            onDismissRequest = { editingPlayer = null },
            containerColor = CharcoalCard,
            title = {
                Text("Edit ${player.ffName}'s Coins", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = coinText,
                        onValueChange = { coinText = it.filter { c -> c.isDigit() }.take(6) },
                        label = { Text("New Wallet Balance (Coins)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it },
                        label = { Text("Reason / Note") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newCoins = coinText.toIntOrNull() ?: player.walletCoins
                        onAdjustUserCoins(player.id, newCoins, reasonText)
                        editingPlayer = null
                    },
                    enabled = coinText.toIntOrNull() != null,
                    colors = ButtonDefaults.buttonColors(containerColor = EmberOrange, contentColor = ObsidianBlack)
                ) {
                    Text("Save Balance", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlayer = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
