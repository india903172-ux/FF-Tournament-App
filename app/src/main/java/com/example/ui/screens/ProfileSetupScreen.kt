package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FirestoreUser
import com.example.ui.components.TigerLogoAvatar
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.FlameAmber
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileSetupScreen(
    existingUser: FirestoreUser?,
    email: String,
    isBusy: Boolean,
    onSaveProfile: (phone: String, ffUid: String, ffName: String) -> Unit,
    onSignOut: () -> Unit
) {
    var phone by remember(existingUser) { mutableStateOf(existingUser?.phoneNumber ?: "") }
    var ffUid by remember(existingUser) { mutableStateOf(existingUser?.ffUid ?: "") }
    var ffName by remember(existingUser) { mutableStateOf(existingUser?.ffName ?: "") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = EmberOrange,
        unfocusedBorderColor = SlateBorder,
        focusedLabelColor = EmberOrange,
        cursorColor = EmberOrange
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonSurface)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TigerLogoAvatar(size = 76.dp)
            Text(
                text = "COMPLETE FREE FIRE PROFILE",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Signed in as $email. Enter your Free Fire details to join tournaments & receive prizes.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CharcoalCard,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, SlateBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = ffName,
                        onValueChange = { ffName = it.take(50) },
                        label = { Text("Free Fire In-Game Name") },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = EmberOrange) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_ff_name_input")
                    )

                    OutlinedTextField(
                        value = ffUid,
                        onValueChange = { ffUid = it.filter { c -> c.isDigit() }.take(20) },
                        label = { Text("Free Fire UID (Numeric)") },
                        leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = EmberOrange) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_ff_uid_input")
                    )

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("Phone Number (10 digits)") },
                        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = EmberOrange) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_phone_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = { onSaveProfile(phone, ffUid, ffName) },
                        enabled = !isBusy && phone.length == 10 && ffUid.length >= 5 && ffName.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmberOrange,
                            contentColor = ObsidianBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("save_profile_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = ObsidianBlack,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("SAVE & ENTER ARENA", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            TextButton(onClick = onSignOut) {
                Text("Use another Google account", color = FlameAmber)
            }
        }
    }
}
