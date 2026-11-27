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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NotificationUiModel
import com.example.data.TournamentUiModel
import com.example.ui.components.CopyableFieldRow
import com.example.ui.components.StatusBadge
import com.example.ui.theme.BurntOrangeContainer
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyMatchesScreen(
    joinedTournaments: List<TournamentUiModel>,
    notifications: List<NotificationUiModel>,
    onMarkNotificationsRead: (List<NotificationUiModel>) -> Unit,
    onBrowseTournaments: () -> Unit
) {
    LaunchedEffect(notifications.any { !it.isRead }) {
        if (notifications.any { !it.isRead }) {
            onMarkNotificationsRead(notifications)
        }
    }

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
                Text(
                    text = "MY MATCHES & ROOM ALERTS",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Room ID & Password appear here and in your notifications as soon as Admin publishes them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            if (joinedTournaments.isEmpty()) {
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
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = EmberOrange,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Joined Matches Yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Join a Battle Royale, Lone Wolf, or Craftland solo match to unlock Room ID & Password.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            TextButton(
                                onClick = onBrowseTournaments,
                                modifier = Modifier.testTag("browse_tournaments_button")
                            ) {
                                Text("BROWSE TOURNAMENTS", color = EmberOrange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(joinedTournaments, key = { it.tournament.id }) { model ->
                    TournamentMatchCard(
                        model = model,
                        globalJoiningEnabled = true,
                        onJoinClick = {}
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "NOTIFICATION INBOX",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    if (notifications.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = null,
                                tint = SuccessEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${notifications.size} alerts",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            if (notifications.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = CharcoalCard,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Campaign,
                                contentDescription = null,
                                tint = FlameAmber
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "No notifications yet. Admin Room ID & Password alerts will show here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(notifications, key = { it.notification.id }) { item ->
                    NotificationItemCard(item)
                }
            }
        }
    }
}

@Composable
private fun NotificationItemCard(item: NotificationUiModel) {
    val notif = item.notification
    val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CharcoalCard,
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (notif.roomId.isNotBlank()) EmberOrange.copy(alpha = 0.6f) else SlateBorder
        )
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
                Text(
                    text = notif.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                StatusBadge(
                    text = if (notif.roomId.isNotBlank()) "ROOM ALERT" else if (notif.broadcast) "ANNOUNCEMENT" else "WALLET",
                    containerColor = if (notif.roomId.isNotBlank()) SuccessContainer else BurntOrangeContainer,
                    contentColor = if (notif.roomId.isNotBlank()) SuccessEmerald else FlameAmber
                )
            }
            Text(
                text = notif.message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            if (notif.roomId.isNotBlank() && notif.roomPassword.isNotBlank()) {
                CopyableFieldRow(
                    label = "Room ID",
                    value = notif.roomId,
                    testTag = "notif_copy_id_${notif.id}"
                )
                CopyableFieldRow(
                    label = "Password",
                    value = notif.roomPassword,
                    testTag = "notif_copy_pass_${notif.id}"
                )
            }
            if (notif.createdAtMs > 0L) {
                Text(
                    text = formatter.format(Date(notif.createdAtMs)),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}
