package com.wordconquest.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordconquest.R
import com.wordconquest.online.FirebaseManager
import com.wordconquest.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun OnlineScreen(
    onStartGame: (code: String, isHost: Boolean) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val firebase = remember { FirebaseManager() }

    var tab by remember { mutableStateOf(0) }  // 0=Create, 1=Join
    var joinCode by remember { mutableStateOf("") }
    var createdCode by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(modifier = Modifier.fillMaxSize().background(Color(0xCC0f172a)))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Back
            Row(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark)
                ) {
                    Text("← Back", fontFamily = FredokaFamily, color = JungleGold)
                }
            }

            Text(
                "Online Multiplayer",
                color = JungleGold,
                fontSize = 28.sp,
                fontFamily = FredokaFamily,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )

            // Tab selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TabButton("Create Game", selected = tab == 0) { tab = 0 }
                TabButton("Join Game",   selected = tab == 1) { tab = 1 }
            }

            // Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC1e293b), RoundedCornerShape(16.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (tab == 0) {
                    // Create game
                    Text(
                        "Create a new game and share your code with a friend.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )

                    if (createdCode.isNotEmpty()) {
                        Text("Your game code:", color = TextSecondary, fontSize = 14.sp)
                        Text(
                            createdCode,
                            color = JungleGold,
                            fontSize = 40.sp,
                            fontFamily = FredokaFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 6.sp
                        )
                        Text(
                            "Waiting for opponent to join…",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        if (loading) CircularProgressIndicator(color = JungleGold, modifier = Modifier.size(32.dp))
                    } else {
                        Button(
                            onClick = {
                                loading = true
                                statusMsg = "Creating game…"
                                scope.launch {
                                    try {
                                        // Generate a dummy 11x11 grid for the code
                                        val tempGrid = Array(11) { Array(11) { "A" } }
                                        val code = firebase.createGame(tempGrid)
                                        createdCode = code
                                        // Wait for guest
                                        firebase.observeLobby().collect { lobby ->
                                            if (lobby.guestJoined) {
                                                loading = false
                                                onStartGame(code, true)
                                            }
                                        }
                                    } catch (e: Exception) {
                                        statusMsg = "Error: ${e.message}"
                                        loading = false
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Text("Create Game", fontFamily = FredokaFamily, fontSize = 18.sp, color = JungleGold)
                        }
                    }
                } else {
                    // Join game
                    Text(
                        "Enter the 6-character code from your friend.",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(6) },
                        label = { Text("Game Code", fontFamily = FredokaFamily) },
                        placeholder = { Text("ABCDEF") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Text
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JungleGold,
                            focusedLabelColor = JungleGold,
                            cursorColor = JungleGold
                        ),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 28.sp,
                            fontFamily = FredokaFamily,
                            letterSpacing = 6.sp,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (loading) {
                        CircularProgressIndicator(color = JungleGold, modifier = Modifier.size(32.dp))
                    }

                    Button(
                        onClick = {
                            if (joinCode.length < 4) {
                                statusMsg = "Enter a valid code."
                                return@Button
                            }
                            loading = true
                            statusMsg = "Joining…"
                            scope.launch {
                                try {
                                    firebase.joinGame(joinCode)
                                    loading = false
                                    onStartGame(joinCode, false)
                                } catch (e: Exception) {
                                    statusMsg = "Error: ${e.message}"
                                    loading = false
                                }
                            }
                        },
                        enabled = joinCode.length >= 4 && !loading,
                        colors = ButtonDefaults.buttonColors(containerColor = JungleGreenDark),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        Text("Join Game", fontFamily = FredokaFamily, fontSize = 18.sp, color = JungleGold)
                    }
                }

                if (statusMsg.isNotEmpty()) {
                    Text(statusMsg, color = Color(0xFFfbbf24), fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }

            Text(
                "Both players must have the app installed.\nFirebase account required — add google-services.json.",
                color = TextSecondary.copy(alpha = 0.6f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun TabButton(text: String, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) JungleGreenDark else Color(0xFF334155)
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(text, fontFamily = FredokaFamily, color = if (selected) JungleGold else TextSecondary)
    }
}
