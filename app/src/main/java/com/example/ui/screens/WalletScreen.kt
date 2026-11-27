package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FirestorePaymentConfig
import com.example.data.FirestoreTransaction
import com.example.data.FirestoreUser
import com.example.data.RequestStatus
import com.example.data.TransactionType
import com.example.ui.components.CopyableFieldRow
import com.example.ui.components.QrCodeCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BurntOrangeContainer
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.DangerContainer
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmAmberContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    user: FirestoreUser,
    ownerConfig: FirestorePaymentConfig?,
    transactions: List<FirestoreTransaction>,
    onSubmitAddCoins: (amountCoins: Int, utrRef: String) -> Unit,
    onSubmitWithdraw: (amountCoins: Int, method: String, destination: String) -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var showWithdrawSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WalletHeroCard(
                    user = user,
                    onAddCoinsClick = { showAddSheet = true },
                    onWithdrawClick = { showWithdrawSheet = true }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InfoRulePill(
                        title = "1 COIN = ₹1",
                        subtitle = "Direct Rupee Value",
                        modifier = Modifier.weight(1f)
                    )
                    InfoRulePill(
                        title = "MIN ADD: 10",
                        subtitle = "QR & UPI Supported",
                        modifier = Modifier.weight(1f)
                    )
                    InfoRulePill(
                        title = "MIN WITHDRAW: 50",
                        subtitle = "Within 24h Approval",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Text(
                    text = "TRANSACTION HISTORY",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            if (transactions.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = CharcoalCard,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = null,
                                tint = EmberOrange,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No Transactions Yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Add Coins (min 10 Coins) to load your wallet and enter solo tournaments.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(transactions, key = { it.id }) { tx ->
                    WalletTransactionRow(tx)
                }
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = sheetState,
            containerColor = CharcoalCard
        ) {
            AddCoinsSheetContent(
                ownerConfig = ownerConfig,
                onSubmit = { amount, utr ->
                    onSubmitAddCoins(amount, utr)
                    showAddSheet = false
                }
            )
        }
    }

    if (showWithdrawSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWithdrawSheet = false },
            sheetState = sheetState,
            containerColor = CharcoalCard
        ) {
            WithdrawSheetContent(
                availableCoins = user.walletCoinsInt,
                defaultPhone = user.phoneNumber,
                onSubmit = { amount, method, destination ->
                    onSubmitWithdraw(amount, method, destination)
                    showWithdrawSheet = false
                }
            )
        }
    }
}

@Composable
private fun WalletHeroCard(
    user: FirestoreUser,
    onAddCoinsClick: () -> Unit,
    onWithdrawClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CharcoalCard,
        border = androidx.compose.foundation.BorderStroke(1.5.dp, EmberOrange.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(BurntOrangeContainer, CharcoalCard, ObsidianBlack)
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AVAILABLE BALANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = FlameAmber
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${user.walletCoinsInt} Coins",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.testTag("wallet_balance_text")
                    )
                    Text(
                        text = "Equivalent to ₹${user.walletCoinsInt}.00  (1 Coin = 1 Rupee)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = EmberOrange,
                    modifier = Modifier.size(44.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("TOTAL ADDED", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            "${user.totalAddedCoinsInt} Coins",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                }
                Surface(
                    color = ObsidianBlack.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("TOTAL WINNINGS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(
                            "${user.totalWinningsCoinsInt} Coins",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SuccessEmerald
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onAddCoinsClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberOrange,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("add_coins_button")
                ) {
                    Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ADD COINS", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onWithdrawClick,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, FlameAmber),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("withdraw_button")
                ) {
                    Icon(
                        Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = FlameAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WITHDRAW", color = FlameAmber, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun InfoRulePill(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CharcoalCard,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = FlameAmber
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun AddCoinsSheetContent(
    ownerConfig: FirestorePaymentConfig?,
    onSubmit: (amountCoins: Int, utrRef: String) -> Unit
) {
    var amountText by remember { mutableStateOf("20") }
    var utrRef by remember { mutableStateOf("") }
    val amountVal = amountText.toIntOrNull() ?: 0
    val upiId = ownerConfig?.upiId ?: "ffarena.owner@okaxis"
    val merchant = ownerConfig?.merchantName ?: "Free Fire Tournament"
    val seed = ownerConfig?.qrSeed ?: "TIGER-ARENA-QR-001"
    val qrPayload = "upi://pay?pa=$upiId&pn=$merchant&am=${amountVal.coerceAtLeast(10)}&cu=INR&tn=$seed"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, tint = EmberOrange)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ADD COINS (MIN 10 COINS)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        Text(
            text = "1 Coin = ₹1. Scan QR Code or copy Owner UPI ID, pay ₹${amountVal.coerceAtLeast(10)}, then submit UTR / Reference ID.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        val qrImageBase64 = ownerConfig?.qrImageBase64.orEmpty()
        val hasCustomQr = qrImageBase64.isNotBlank()
        QrCodeCard(
            payload = qrPayload,
            subtitle = if (hasCustomQr) {
                "OWNER QR • $merchant"
            } else {
                "QR CODE ($seed) • Owner Editable"
            },
            qrImageBase64 = qrImageBase64
        )

        CopyableFieldRow(
            label = "Owner UPI ID",
            value = upiId,
            testTag = "copy_owner_upi"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(10, 20, 50, 100).forEach { preset ->
                val selected = amountText == preset.toString()
                FilterChip(
                    selected = selected,
                    onClick = { amountText = preset.toString() },
                    label = { Text("+$preset") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmberOrange,
                        selectedLabelColor = ObsidianBlack,
                        containerColor = ObsidianBlack,
                        labelColor = TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = SlateBorder,
            focusedLabelColor = EmberOrange,
            cursorColor = EmberOrange
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { input -> amountText = input.filter { it.isDigit() }.take(5) },
            label = { Text("Coins to Add (Min 10 Coins)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = fieldColors,
            supportingText = {
                if (amountText.isNotEmpty() && amountVal < 10) {
                    Text("Minimum add is 10 Coins (₹10)", color = DangerRed)
                } else {
                    Text("Payable Amount: ₹$amountVal", color = FlameAmber)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_coins_amount_input")
        )

        OutlinedTextField(
            value = utrRef,
            onValueChange = { utrRef = it },
            label = { Text("UPI Transaction / UTR Reference ID") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_coins_utr_input")
        )

        Button(
            onClick = { onSubmit(amountVal, utrRef) },
            enabled = amountVal >= 10 && utrRef.trim().length >= 4,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmberOrange,
                contentColor = ObsidianBlack
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .minimumInteractiveComponentSize()
                .testTag("submit_add_coins_button")
        ) {
            Text("SUBMIT ADD COINS REQUEST", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun WithdrawSheetContent(
    availableCoins: Int,
    defaultPhone: String,
    onSubmit: (amountCoins: Int, method: String, destination: String) -> Unit
) {
    var selectedMethod by remember { mutableStateOf("Play Store Redeem Code") }
    var amountText by remember { mutableStateOf("50") }
    var destination by remember { mutableStateOf(defaultPhone) }
    val amountVal = amountText.toIntOrNull() ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "WITHDRAW COINS (MIN 50 COINS)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Surface(
            color = WarmAmberContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = FlameAmber)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Approval: Within 24 Hours  •  Available: $availableCoins Coins (₹$availableCoins)",
                    style = MaterialTheme.typography.labelLarge,
                    color = FlameAmber
                )
            }
        }

        Text(
            text = "Select Payout Option",
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("Play Store Redeem Code", "Paytm / UPI").forEach { option ->
                val isSelected = selectedMethod == option
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            selectedMethod = option
                            destination = if (option == "Play Store Redeem Code") defaultPhone else ""
                        }
                        .border(
                            width = 1.5.dp,
                            color = if (isSelected) EmberOrange else SlateBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .testTag("withdraw_method_${option.take(6).lowercase()}"),
                    color = if (isSelected) BurntOrangeContainer else ObsidianBlack
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (option.contains("Redeem")) {
                                Icons.Filled.CardGiftcard
                            } else {
                                Icons.Filled.AccountBalanceWallet
                            },
                            contentDescription = null,
                            tint = if (isSelected) FlameAmber else TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) TextPrimary else TextSecondary
                        )
                    }
                }
            }
        }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = EmberOrange,
            unfocusedBorderColor = SlateBorder,
            focusedLabelColor = EmberOrange,
            cursorColor = EmberOrange
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { input -> amountText = input.filter { it.isDigit() }.take(5) },
            label = { Text("Withdraw Coins (Min 50 Coins)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = fieldColors,
            supportingText = {
                when {
                    amountText.isNotEmpty() && amountVal < 50 ->
                        Text("Minimum withdraw is 50 Coins", color = DangerRed)
                    amountVal > availableCoins ->
                        Text("Exceeds wallet balance ($availableCoins Coins)", color = DangerRed)
                    else ->
                        Text("Payout Value: ₹$amountVal", color = SuccessEmerald)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("withdraw_amount_input")
        )

        OutlinedTextField(
            value = destination,
            onValueChange = { destination = it },
            label = {
                Text(
                    if (selectedMethod == "Play Store Redeem Code") {
                        "Delivery Phone / Contact Note"
                    } else {
                        "Paytm Number or UPI ID"
                    }
                )
            },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("withdraw_destination_input")
        )

        Button(
            onClick = { onSubmit(amountVal, selectedMethod, destination) },
            enabled = amountVal >= 50 && amountVal <= availableCoins && destination.trim().length >= 4,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmberOrange,
                contentColor = ObsidianBlack
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .minimumInteractiveComponentSize()
                .testTag("submit_withdraw_button")
        ) {
            Text("REQUEST WITHDRAW (24H APPROVAL)", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun WalletTransactionRow(tx: FirestoreTransaction) {
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    val txType = tx.typeEnum
    val txStatus = tx.statusEnum
    val isCredit = txType == TransactionType.ADD_COINS ||
        txType == TransactionType.PRIZE_WON ||
        txType == TransactionType.REFUND

    val (badgeBg, badgeFg) = when (txStatus) {
        RequestStatus.APPROVED, RequestStatus.COMPLETED -> SuccessContainer to SuccessEmerald
        RequestStatus.PENDING -> WarmAmberContainer to FlameAmber
        RequestStatus.REJECTED -> DangerContainer to DangerRed
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CharcoalCard,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (isCredit) SuccessContainer else ElevatedCard,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = if (isCredit) SuccessEmerald else EmberOrange,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${txType.label} • ${tx.method}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = tx.details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isCredit) "+" else "-"}${tx.amountCoinsInt} Coins",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isCredit) SuccessEmerald else FlameAmber
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    StatusBadge(
                        text = txStatus.label.uppercase(),
                        containerColor = badgeBg,
                        contentColor = badgeFg
                    )
                }
            }

            if (tx.adminNote.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = FlameAmber,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tx.adminNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = FlameAmber
                    )
                }
            }

            val createdMs = tx.createdAt?.toDate()?.time ?: 0L
            if (createdMs > 0L) {
                Text(
                    text = formatter.format(Date(createdMs)),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}
