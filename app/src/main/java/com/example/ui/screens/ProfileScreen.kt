package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FirestoreUser
import com.example.ui.components.CopyableFieldRow
import com.example.ui.components.StatusBadge
import com.example.ui.components.TigerLogoAvatar
import com.example.ui.theme.BurntOrangeContainer
import com.example.ui.theme.CharcoalCard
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
fun ProfileScreen(
    user: FirestoreUser,
    isAdmin: Boolean,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLogout: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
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
                    modifier = Modifier.fillMaxWidth(),
                    color = CharcoalCard,
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, EmberOrange.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TigerLogoAvatar(size = 64.dp)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.ffName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Phone: ${user.phoneNumber}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            if (user.email.isNotBlank()) {
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            StatusBadge(
                                text = if (isAdmin) "VERIFIED ADMIN & PLAYER" else "VERIFIED GOOGLE PLAYER",
                                containerColor = if (isAdmin) SuccessContainer else BurntOrangeContainer,
                                contentColor = if (isAdmin) SuccessEmerald else FlameAmber
                            )
                        }
                    }
                }
            }

            item {
                CopyableFieldRow(
                    label = "Free Fire UID",
                    value = user.ffUid,
                    testTag = "profile_copy_uid"
                )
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (hasNotificationPermission) {
                                        Icons.Filled.NotificationsActive
                                    } else {
                                        Icons.Filled.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (hasNotificationPermission) SuccessEmerald else FlameAmber
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Room Push Alerts",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            StatusBadge(
                                text = if (hasNotificationPermission) "ENABLED" else "DISABLED",
                                containerColor = if (hasNotificationPermission) SuccessContainer else WarmAmberContainer,
                                contentColor = if (hasNotificationPermission) SuccessEmerald else FlameAmber
                            )
                        }

                        Text(
                            text = "When Admin publishes a Room ID & Password in Firestore, it syncs in real time and appears in your Alerts & notification panel.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        if (!hasNotificationPermission) {
                            Button(
                                onClick = onRequestNotificationPermission,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmberOrange,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("enable_notifications_button")
                            ) {
                                Text("ENABLE PHONE NOTIFICATIONS", fontWeight = FontWeight.Bold)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = EmberOrange)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TOURNAMENT & WALLET RULES",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        RuleBullet("Cloud-synced Google account & Firestore Coin Wallet")
                        RuleBullet("1 Coin = ₹1  •  Starts with 0 Coins")
                        RuleBullet("Min Add: 10 Coins (UPI / QR)  •  Min Withdraw: 50 Coins")
                        RuleBullet("Withdraw Options: Play Store Redeem Code & Paytm/UPI (24h Approval)")
                        RuleBullet("Solo Only • Live Slot Count & Real-time Room Credentials")
                    }
                }
            }

            if (isAdmin) {
                item {
                    Button(
                        onClick = onOpenAdminPanel,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurntOrangeContainer,
                            contentColor = FlameAmber
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("profile_admin_button")
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("OPEN ADMIN PANEL CONTROL", fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onLogout,
                    border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = DangerRed
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("LOG OUT", color = DangerRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RuleBullet(text: String) {
    Text(
        text = "•  $text",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary
    )
}
