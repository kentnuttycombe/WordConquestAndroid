package com.wordconquest.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wordconquest.R
import com.wordconquest.Screen
import com.wordconquest.game.GameMode
import com.wordconquest.ui.theme.*

@Composable
fun MenuScreen(
    onNavigate: (Screen) -> Unit,
    onStartGame: (GameMode) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Background image
        Image(
            painter = painterResource(R.drawable.background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Dark overlay gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x44000000),
                            Color(0x88000000),
                            Color(0xAA000000)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Title
            Text(
                text = "Word",
                color = JungleGold,
                fontSize = 72.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FredokaFamily,
                textAlign = TextAlign.Center,
                lineHeight = 72.sp
            )
            Text(
                text = "Conquest",
                color = JungleGold,
                fontSize = 48.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FredokaFamily,
                textAlign = TextAlign.Center,
                lineHeight = 52.sp,
                modifier = Modifier.offset(y = (-12).dp)
            )

            Spacer(Modifier.height(40.dp))

            // Menu buttons
            MenuButton("Player vs Player") { onStartGame(GameMode.PVP) }
            Spacer(Modifier.height(14.dp))
            MenuButton("Player vs CPU")   { onStartGame(GameMode.PVC) }
            Spacer(Modifier.height(14.dp))
            MenuButton("Tutorial")        { onStartGame(GameMode.TUTORIAL) }
            Spacer(Modifier.height(14.dp))
            MenuButton("Quest Mode")      { onNavigate(Screen.Quest) }
            Spacer(Modifier.height(14.dp))
            MenuButton("Online")          { onNavigate(Screen.Online) }

            Spacer(Modifier.height(24.dp))

            // Options gear button
            Button(
                onClick = { onNavigate(Screen.Options) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0x88000000)),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(12.dp)
            ) {
                Text("⚙ Options", color = JungleGold, fontSize = 16.sp, fontFamily = FredokaFamily)
            }
        }
    }
}

@Composable
private fun MenuButton(text: String, onClick: () -> Unit) {
    // Try to use the tropical button image; fall back to styled button
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .width(280.dp)
            .height(60.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xDD5a8a20),
                            Color(0xDD3d6b18),
                            Color(0xDD5a8a20)
                        )
                    ),
                    RoundedCornerShape(12.dp)
                )
                .clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = JungleGold,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FredokaFamily,
                textAlign = TextAlign.Center
            )
        }
    }
}
