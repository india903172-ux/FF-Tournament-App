package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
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
import com.example.data.TournamentStatus
import com.example.data.TournamentUiModel
import com.example.data.TransactionType
import com.example.data.UserEntity
import com.example.data.WalletTransactionEntity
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
    onApproveAddCoins: (txId: Long) -> Unit,
    onRejectAddCoins: (txId: Long, reason: String) -> Unit,
    onApproveWithdraw: (txId: Long, payoutNote: String) -> Unit,
    onRejectWithdraw: (txId: Long, reason: String) -> Unit,
    onAwardPrize: (phone: String, coins: Int, tournamentTitle: String, reason: String) -> Unit,
    onUpdatePaymentConfig: (upiId: String, merchantName: String, qrSeed: String) -> Unit,
    onChangeControlKey: (newKey: String) -> Unit,
    onExitAdmin: () -> Unit
) {
    BackHandler { onExitAdmin() }

    var adminTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Rooms & Push", "Add Coins", "Withdraws", "Prizes & UPI")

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
                            text = "${allUsers.size} Players • ${allRegistrations.size} Entries",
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
                0 -> AdminRoomsTab(
                    tournaments = tournaments,
                    allRegistrations = allRegistrations,
                    onPublishRoom = onPublishRoom,
                    onResetRoom = onResetRoom
                )
                1 -> AdminAddCoinsTab(
                    transactions = allTransactions.filter { it.type == TransactionType.ADD_COINS },
                    onApprove = onApproveAddCoins,
                    onReject = onRejectAddCoins
                )
                2 -> AdminWithdrawsTab(
                    transactions = allTransactions.filter { it.type == TransactionType.WITHDRAW },
                    onApprove = onApproveWithdraw,
                    onReject = onRejectWithdraw
                )
                3 -> AdminPrizesAndConfigTab(
                    tournaments = tournaments,
                    allUsers = allUsers,
                    ownerConfig = ownerConfig,
                    onAwardPrize = onAwardPrize,
                    onUpdatePaymentConfig = onUpdatePaymentConfig,
                    onChangeControlKey = onChangeControlKey
                )
            }
        }
    }
}

@Composable
private fun AdminRoomsTab(
    tournaments: List<TournamentUiModel>,
    allRegistrations: List<RegistrationEntity>,
    onPublishRoom: (String, String, String, TournamentStatus) -> Unit,
    onResetRoom: (String) -> Unit
) {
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
                    text = "Matches stay 'Upcoming 8 PM' until you edit Room ID & Password. Saving immediately sends an Offline Push Notification to the Phone Notification Panel!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FlameAmber,
                    modifier = Modifier.padding(12.dp)
                )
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
                        Column {
                            Text(
                                text = "${t.category.displayName} • ${t.title}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Joined: ${model.joinedCount}/30 • Entry: ${t.entryCoins} Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                        StatusBadge(
                            text = t.scheduleText.uppercase(),
                            containerColor = if (t.status == TournamentStatus.LIVE) SuccessContainer else WarmAmberContainer,
                            contentColor = if (t.status == TournamentStatus.LIVE) SuccessEmerald else FlameAmber
                        )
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
                            Column {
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
private fun AdminPrizesAndConfigTab(
    tournaments: List<TournamentUiModel>,
    allUsers: List<UserEntity>,
    ownerConfig: OwnerConfigEntity?,
    onAwardPrize: (phone: String, coins: Int, tournamentTitle: String, reason: String) -> Unit,
    onUpdatePaymentConfig: (upiId: String, merchantName: String, qrSeed: String) -> Unit,
    onChangeControlKey: (newKey: String) -> Unit
) {
    var prizePhone by remember { mutableStateOf("") }
    var prizeCoins by remember { mutableStateOf("") }
    var prizeMatch by remember { mutableStateOf(tournaments.firstOrNull()?.tournament?.title ?: "BR Solo Match #1") }
    var prizeReason by remember { mutableStateOf("Booyah + Kills") }

    var upiId by remember(ownerConfig) { mutableStateOf(ownerConfig?.upiId ?: "ffarena.owner@okaxis") }
    var merchantName by remember(ownerConfig) { mutableStateOf(ownerConfig?.merchantName ?: "Free Fire Tournament") }
    var qrSeed by remember(ownerConfig) { mutableStateOf(ownerConfig?.qrSeed ?: "TIGER-ARENA-QR-001") }

    var newAdminKey by remember { mutableStateOf("") }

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
                        text = "OWNER UPI & QR SETTINGS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Owner UPI ID") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = merchantName,
                        onValueChange = { merchantName = it },
                        label = { Text("Merchant / Display Name") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = qrSeed,
                        onValueChange = { qrSeed = it },
                        label = { Text("QR Code Seed / Reference") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onUpdatePaymentConfig(upiId, merchantName, qrSeed) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmberOrange,
                            contentColor = ObsidianBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("SAVE UPI & QR SETTINGS", fontWeight = FontWeight.Bold)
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
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${player.ffName} (UID: ${player.ffUid})",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Phone: ${player.phoneNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = "${player.walletCoins} Coins",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = FlameAmber
                        )
                    }
                }
            }
        }
    }
}
