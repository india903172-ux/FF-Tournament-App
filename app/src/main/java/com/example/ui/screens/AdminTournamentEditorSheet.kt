package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Tournament
import com.example.data.TournamentCategory
import com.example.data.TournamentStatus
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTournamentEditorSheet(
    editingTournament: Tournament?,
    onDismiss: () -> Unit,
    onSave: (
        category: TournamentCategory,
        title: String,
        entryCoins: Int,
        perKillCoins: Int,
        booyahCoins: Int,
        maxPlayers: Int,
        scheduleText: String,
        status: TournamentStatus
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember(editingTournament) {
        mutableStateOf(editingTournament?.categoryEnum ?: TournamentCategory.BATTLE_ROYALE)
    }
    var title by remember(editingTournament) {
        mutableStateOf(editingTournament?.title ?: "")
    }
    var entryCoinsText by remember(editingTournament) {
        mutableStateOf((editingTournament?.entryCoins ?: 10).toString())
    }
    var perKillText by remember(editingTournament) {
        mutableStateOf((editingTournament?.perKillCoins ?: 5).toString())
    }
    var booyahText by remember(editingTournament) {
        mutableStateOf((editingTournament?.booyahCoins ?: 50).toString())
    }
    var maxPlayersText by remember(editingTournament) {
        mutableStateOf((editingTournament?.maxPlayers ?: 30).toString())
    }
    var scheduleText by remember(editingTournament) {
        mutableStateOf(editingTournament?.scheduleText ?: "Upcoming 8 PM")
    }
    var status by remember(editingTournament) {
        mutableStateOf(editingTournament?.statusEnum ?: TournamentStatus.UPCOMING)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = SlateBorder,
        focusedLabelColor = EmberOrange,
        cursorColor = EmberOrange
    )

    val entryVal = entryCoinsText.toIntOrNull() ?: -1
    val perKillVal = perKillText.toIntOrNull() ?: 0
    val booyahVal = booyahText.toIntOrNull() ?: -1
    val maxPlayersVal = maxPlayersText.toIntOrNull() ?: 0
    val canSave = title.trim().length in 2..80 &&
        entryVal in 0..10000 &&
        perKillVal in 0..10000 &&
        booyahVal in 0..100000 &&
        maxPlayersVal in 2..100 &&
        scheduleText.trim().length in 1..60

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingTournament == null) "CREATE NEW TOURNAMENT" else "EDIT TOURNAMENT",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Text(
                text = "Mode Category",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TournamentCategory.entries.forEach { option ->
                    FilterChip(
                        selected = category == option,
                        onClick = {
                            category = option
                            if (option != TournamentCategory.BATTLE_ROYALE && editingTournament == null) {
                                perKillText = "0"
                            }
                        },
                        label = { Text(option.displayName, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmberOrange,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ObsidianBlack,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Tournament Title (e.g. BR Solo Evening #5)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_tournament_title")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = entryCoinsText,
                    onValueChange = { entryCoinsText = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Entry Coins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_entry_coins")
                )
                OutlinedTextField(
                    value = perKillText,
                    onValueChange = { perKillText = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Per Kill Coins") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_per_kill")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = booyahText,
                    onValueChange = { booyahText = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("Booyah Prize") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_booyah_coins")
                )
                OutlinedTextField(
                    value = maxPlayersText,
                    onValueChange = { maxPlayersText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Max Players (2–100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("editor_max_players")
                )
            }

            OutlinedTextField(
                value = scheduleText,
                onValueChange = { scheduleText = it.take(60) },
                label = { Text("Schedule Label (e.g. Upcoming 8 PM)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_schedule_text")
            )

            Text(
                text = "Match Status",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TournamentStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(option.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmberOrange,
                            selectedLabelColor = ObsidianBlack,
                            containerColor = ObsidianBlack,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Cancel", color = TextSecondary)
                }
                Button(
                    onClick = {
                        onSave(
                            category,
                            title.trim(),
                            entryVal,
                            perKillVal,
                            booyahVal,
                            maxPlayersVal,
                            scheduleText.trim(),
                            status
                        )
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberOrange,
                        contentColor = ObsidianBlack
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("editor_save_tournament")
                ) {
                    Text(
                        text = if (editingTournament == null) "CREATE MATCH" else "SAVE CHANGES",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
