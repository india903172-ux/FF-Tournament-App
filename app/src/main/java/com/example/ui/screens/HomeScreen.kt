package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FirestorePaymentConfig
import com.example.data.FirestoreUser
import com.example.data.TournamentCategory
import com.example.data.TournamentStatus
import com.example.data.TournamentUiModel
import com.example.ui.components.CoinBalancePill
import com.example.ui.components.CopyableFieldRow
import com.example.ui.components.QrCodeCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.TigerLogoAvatar
import com.example.ui.theme.BurntOrangeContainer
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmberContainer

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.KeyboardType

@Composable
fun HomeScreen(
    user: FirestoreUser,
    tournaments: List<TournamentUiModel>,
    unreadNotificationsCount: Int,
    ownerConfig: FirestorePaymentConfig? = null,
    onOpenWallet: () -> Unit,
    onOpenMyMatches: () -> Unit,
    onJoinTournament: (String) -> Unit,
    onSubmitAddCoins: (Int, String) -> Unit = { _, _ -> }
) {
    var selectedCategory by remember { mutableStateOf(TournamentCategory.BATTLE_ROYALE) }
    var pendingJoinModel by remember { mutableStateOf<TournamentUiModel?>(null) }

    val globalJoiningEnabled = ownerConfig?.globalJoiningEnabled ?: true
    val filtered = remember(tournaments, selectedCategory) {
        tournaments.filter { it.tournament.categoryEnum == selectedCategory }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TopArenaHeader(
                    user = user,
                    unreadNotificationsCount = unreadNotificationsCount,
                    onOpenWallet = onOpenWallet,
                    onOpenNotifications = onOpenMyMatches
                )
            }

            item {
                HeroArenaBanner()
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "TOURNAMENT SECTIONS",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(TournamentCategory.entries) { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCategory = category },
                                label = {
                                    Text(
                                        text = category.displayName.uppercase(),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmberOrange,
                                    selectedLabelColor = ObsidianBlack,
                                    selectedLeadingIconColor = ObsidianBlack,
                                    containerColor = CharcoalCard,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = SlateBorder,
                                    selectedBorderColor = EmberOrange
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("category_chip_${category.name.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = selectedCategory.ruleSubtitle + "  •  Max 30 Players",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FlameAmber
                    )
                }
            }

            items(filtered, key = { it.tournament.id }) { item ->
                TournamentMatchCard(
                    model = item,
                    globalJoiningEnabled = globalJoiningEnabled,
                    onJoinClick = { pendingJoinModel = item }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    pendingJoinModel?.let { model ->
        val t = model.tournament
        val needsCoins = user.walletCoinsInt < t.entryCoinsInt
        var showQrPayment by remember(t.id, needsCoins) { mutableStateOf(needsCoins) }
        var utrInput by remember(t.id) { mutableStateOf("") }
        var addAmountText by remember(t.id) {
            mutableStateOf((t.entryCoinsInt - user.walletCoinsInt).coerceAtLeast(10).toString())
        }
        val upiId = ownerConfig?.upiId ?: "ffarena.owner@okaxis"
        val merchantName = ownerConfig?.merchantName ?: "Free Fire Tournament"
        val qrSeed = ownerConfig?.qrSeed ?: "TIGER-ARENA-QR-001"
        val qrImageBase64 = ownerConfig?.qrImageBase64.orEmpty()
        val amountForQr = (addAmountText.toIntOrNull() ?: t.entryCoinsInt).coerceAtLeast(10)
        val qrPayload = "upi://pay?pa=$upiId&pn=$merchantName&am=$amountForQr&cu=INR&tn=$qrSeed"

        AlertDialog(
            onDismissRequest = { pendingJoinModel = null },
            containerColor = CharcoalCard,
            title = {
                Text(
                    text = "Join Match • Solo Entry",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${t.categoryEnum.displayName} • ${t.title} (${t.mapName})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = FlameAmber
                    )
                    Text(
                        text = "Entry Fee: ${t.entryCoinsInt} Coins (₹${t.entryCoinsInt})  •  Available: ${user.walletCoinsInt} Coins",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Player: ${user.ffName} (UID: ${user.ffUid})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.QrCode2,
                                        contentDescription = null,
                                        tint = EmberOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (needsCoins) "Pay via Owner UPI / QR" else "Owner UPI & QR Details",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = FlameAmber
                                    )
                                }
                                TextButton(
                                    onClick = { showQrPayment = !showQrPayment },
                                    modifier = Modifier.testTag("join_toggle_qr_button")
                                ) {
                                    Text(
                                        text = if (showQrPayment) "Hide" else "Show QR",
                                        color = EmberOrange
                                    )
                                }
                            }

                            if (showQrPayment) {
                                QrCodeCard(
                                    payload = qrPayload,
                                    subtitle = if (qrImageBase64.isNotBlank()) "SCAN OWNER QR • $merchantName" else "UPI QR • $qrSeed",
                                    qrImageBase64 = qrImageBase64,
                                    qrSize = 148.dp
                                )
                                CopyableFieldRow(
                                    label = "Owner UPI ID",
                                    value = upiId,
                                    testTag = "join_copy_owner_upi"
                                )
                                if (needsCoins) {
                                    Text(
                                        text = "You need ${t.entryCoinsInt - user.walletCoinsInt} more Coins. Pay via QR/UPI (min 10 Coins) and submit UTR below:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = FlameAmber
                                    )
                                    OutlinedTextField(
                                        value = addAmountText,
                                        onValueChange = { input -> addAmountText = input.filter { it.isDigit() }.take(5) },
                                        label = { Text("Coins Paid (Min 10)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = EmberOrange,
                                            unfocusedBorderColor = SlateBorder,
                                            focusedLabelColor = EmberOrange
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("join_add_amount_input")
                                    )
                                    OutlinedTextField(
                                        value = utrInput,
                                        onValueChange = { utrInput = it },
                                        label = { Text("UTR / Reference ID") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = EmberOrange,
                                            unfocusedBorderColor = SlateBorder,
                                            focusedLabelColor = EmberOrange
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("join_utr_input")
                                    )
                                    Button(
                                        onClick = {
                                            val amt = addAmountText.toIntOrNull() ?: 0
                                            onSubmitAddCoins(amt, utrInput)
                                            pendingJoinModel = null
                                        },
                                        enabled = (addAmountText.toIntOrNull() ?: 0) >= 10 && utrInput.trim().length >= 4,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SuccessContainer,
                                            contentColor = SuccessEmerald
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("join_submit_utr_button")
                                    ) {
                                        Text("SUBMIT PAYMENT REQUEST", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onJoinTournament(t.id)
                        pendingJoinModel = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberOrange,
                        contentColor = ObsidianBlack
                    ),
                    modifier = Modifier.testTag("confirm_join_button")
                ) {
                    Text("Pay ${t.entryCoinsInt} Coins & Join", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingJoinModel = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TopArenaHeader(
    user: FirestoreUser,
    unreadNotificationsCount: Int,
    onOpenWallet: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            TigerLogoAvatar(size = 44.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "FF TOURNAMENT",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${user.ffName} • UID ${user.ffUid}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadNotificationsCount > 0) {
                            Badge(containerColor = EmberOrange, contentColor = ObsidianBlack) {
                                Text(unreadNotificationsCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = TextPrimary
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            CoinBalancePill(
                coins = user.walletCoinsInt,
                onClick = onOpenWallet
            )
        }
    }
}

@Composable
private fun HeroArenaBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, EmberOrange.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_arena_banner),
            contentDescription = "Free Fire Arena Banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ObsidianBlack.copy(alpha = 0.92f),
                            ObsidianBlack.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            StatusBadge(
                text = "SOLO ONLY • MAX 30 PLAYERS",
                containerColor = BurntOrangeContainer,
                contentColor = FlameAmber
            )
            Column {
                Text(
                    text = "TIGER SOLO CHAMPIONSHIP",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "1 Coin = ₹1  •  Default Slot: Upcoming 8 PM  •  Push Room Alerts",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun TournamentMatchCard(
    model: TournamentUiModel,
    globalJoiningEnabled: Boolean = true,
    onJoinClick: () -> Unit
) {
    val t = model.tournament
    val isFull = model.joinedCount >= t.maxPlayersInt
    val joiningPaused = !globalJoiningEnabled || !t.joiningEnabled
    val progress = (model.joinedCount.toFloat() / t.maxPlayersInt.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tournament_card_${t.id}"),
        color = CharcoalCard,
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (model.isJoined) 1.5.dp else 1.dp,
            color = if (model.isJoined) EmberOrange else SlateBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = FlameAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${t.scheduleText} • Map: ${t.mapName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = FlameAmber
                        )
                    }
                }

                when (t.statusEnum) {
                    TournamentStatus.UPCOMING -> StatusBadge(
                        text = t.scheduleText.uppercase(),
                        containerColor = WarmAmberContainer,
                        contentColor = FlameAmber
                    )
                    TournamentStatus.LIVE -> StatusBadge(
                        text = "ROOM LIVE",
                        containerColor = SuccessContainer,
                        contentColor = SuccessEmerald
                    )
                    TournamentStatus.COMPLETED -> StatusBadge(
                        text = "COMPLETED",
                        containerColor = ElevatedCard,
                        contentColor = TextSecondary
                    )
                }
            }

            // Prize & Entry Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricBox(
                    label = "ENTRY FEE",
                    value = "${t.entryCoinsInt} Coins",
                    accentColor = EmberOrange,
                    modifier = Modifier.weight(1f)
                )
                if (t.perKillCoinsInt > 0) {
                    MetricBox(
                        label = "PER KILL",
                        value = "${t.perKillCoinsInt} Coins",
                        accentColor = FlameAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                MetricBox(
                    label = "BOOYAH PRIZE",
                    value = "${t.booyahCoinsInt} Coins",
                    accentColor = SuccessEmerald,
                    modifier = Modifier.weight(1f)
                )
            }

            // Player Slots Progress
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Solo Slots: ${model.joinedCount} / ${t.maxPlayersInt}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Text(
                        text = if (isFull) "FULL" else "${(t.maxPlayersInt - model.joinedCount).coerceAtLeast(0)} left",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isFull) FlameAmber else SuccessEmerald
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = EmberOrange,
                    trackColor = ObsidianBlack
                )
            }

            // Room ID & Password visibility for joined players once Admin publishes
            if (model.isJoined && t.roomId.isNotBlank() && t.roomPassword.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ROOM DETAILS UNLOCKED",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SuccessEmerald
                    )
                    CopyableFieldRow(
                        label = "Room ID",
                        value = t.roomId,
                        testTag = "copy_room_id_${t.id}"
                    )
                    CopyableFieldRow(
                        label = "Room Password",
                        value = t.roomPassword,
                        testTag = "copy_room_pass_${t.id}"
                    )
                }
            }

            // Join / Joined CTA
            if (model.isJoined) {
                Surface(
                    color = BurntOrangeContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = FlameAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (t.roomId.isBlank()) {
                                "JOINED • Room ID & Pass arrives via Notification"
                            } else {
                                "JOINED • Room Credentials Ready Above"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = FlameAmber
                        )
                    }
                }
            } else {
                Button(
                    onClick = onJoinClick,
                    enabled = !isFull && t.statusEnum != TournamentStatus.COMPLETED && !joiningPaused,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberOrange,
                        contentColor = ObsidianBlack,
                        disabledContainerColor = ElevatedCard,
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("join_button_${t.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            t.statusEnum == TournamentStatus.COMPLETED -> "MATCH COMPLETED"
                            joiningPaused -> "JOINING PAUSED BY ADMIN"
                            isFull -> "MATCH FULL (${t.maxPlayersInt}/${t.maxPlayersInt})"
                            else -> "JOIN MATCH • ${t.entryCoinsInt} COINS"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = ObsidianBlack,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
