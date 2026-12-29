package com.ourspace.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ourspace.app.ui.theme.*

@Composable
fun PairingScreen(
    inviteCode: String?,
    isLoading: Boolean,
    error: String?,
    onCreateInvite: () -> Unit,
    onRedeemInvite: (String) -> Unit,
    onConnectByUsername: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    var usernameInput by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBackground)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = OledCard),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Pair with Your Partner", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = PinkAccent)
                Text(
                    "Connect two private accounts using an 8-character invite code.",
                    color = TextSecondary,
                    fontSize = 14.sp
                )

                if (!inviteCode.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OledBackground),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Your Invite Code", color = TextSecondary, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = inviteCode,
                                color = BlueAccent,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 4.sp
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("Share this with your partner", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                } else {
                    Button(
                        onClick = onCreateInvite,
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = BlueAccent, contentColor = OledBackground),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Generate 8-Char Invite Code", fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider(color = TextSecondary.copy(alpha = 0.2f))

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { if (it.length <= 8) codeInput = it.uppercase() },
                    label = { Text("Enter Partner's 8-Char Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!error.isNullOrBlank()) {
                    Text(text = error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                }

                Button(
                    onClick = { onRedeemInvite(codeInput) },
                    enabled = !isLoading && codeInput.length == 8,
                    colors = ButtonDefaults.buttonColors(containerColor = PinkAccent, contentColor = OledBackground),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Connect with Code", fontWeight = FontWeight.SemiBold)
                }

                HorizontalDivider(color = TextSecondary.copy(alpha = 0.2f))

                OutlinedTextField(
                    value = usernameInput,
                    onValueChange = { usernameInput = it },
                    label = { Text("Or Partner's Name / Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onConnectByUsername(usernameInput) },
                    enabled = !isLoading && usernameInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BlueAccent, contentColor = OledBackground),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Connect by Name / Email", fontWeight = FontWeight.SemiBold)
                }

                TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Sign Out", color = TextSecondary)
                }
            }
        }
    }
}
