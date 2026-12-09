package com.gattacricket.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private val Night = Color(0xFF07131C)
private val Panel = Color(0xFF10232D)
private val Lime = Color(0xFFC7F36B)
private val Mint = Color(0xFF5DE0B1)
private val Muted = Color(0xFF9DB1B8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("gatta_profile", Context.MODE_PRIVATE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Night, surface = Panel, primary = Lime,
                onPrimary = Night, onBackground = Color.White, onSurface = Color.White
            )) {
                GattaApp(
                    savedName = prefs.getString("player_name", null),
                    onProfileCreated = { name, playerId, playerKey ->
                        prefs.edit().putString("player_name", name)
                            .putString("player_id", playerId)
                            .putString("player_key", playerKey).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun GattaApp(
    savedName: String?,
    onProfileCreated: (String, String, String) -> Unit
) {
    var showName by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(savedName.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var created by remember { mutableStateOf(savedName != null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (savedName == null) {
            delay(2300)
            showName = true
        } else {
            showName = true
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF0A2028), Night, Color(0xFF050B12)))
        )
    ) {
        // Decorative stadium lights and pitch rings
        Box(Modifier.align(Alignment.TopEnd).offset(x = 75.dp, y = (-65).dp).size(230.dp)
            .border(1.dp, Lime.copy(alpha = .12f), CircleShape))
        Box(Modifier.align(Alignment.TopEnd).offset(x = 42.dp, y = (-30).dp).size(165.dp)
            .border(1.dp, Mint.copy(alpha = .10f), CircleShape))
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.Center).padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Lime, Mint))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.SportsCricket, contentDescription = null,
                    tint = Night, modifier = Modifier.size(52.dp))
            }
            Spacer(Modifier.height(25.dp))
            Text("WELCOME TO", fontSize = 11.sp, fontWeight = FontWeight.Bold,\n                letterSpacing = 3.sp, color = Mint)\n            Spacer(Modifier.height(8.dp))\n            Text("GATTA", fontSize = 43.sp, fontWeight = FontWeight.Black,
                letterSpacing = 5.sp, color = Color.White)
            Text("CRICKET", fontSize = 25.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp, color = Lime)
            Spacer(Modifier.height(12.dp))
            Text("THE STREET. THE SCHOOL. THE GAME.",
                fontSize = 10.sp, letterSpacing = 2.sp, color = Muted,
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(34.dp))
            AnimatedVisibility(visible = showName) {
                if (created) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("WELCOME BACK", color = Mint, fontSize = 12.sp,
                            letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(name.ifBlank { savedName.orEmpty() }, color = Color.White,
                            fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        Text("Your profile is ready.", color = Muted, fontSize = 14.sp)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                            .background(Panel.copy(alpha = .92f))
                            .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(26.dp))
                            .padding(22.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text("CREATE YOUR PLAYER", color = Lime, fontSize = 12.sp,
                            letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(9.dp))
                        Text("What should we call you?", color = Color.White,
                            fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(7.dp))
                        Text("बस अपना नाम लिखो और खेल शुरू करने के लिए प्रोफाइल बनाओ।",
                            color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                        Spacer(Modifier.height(20.dp))
                        Text("PLAYER NAME", color = Muted, fontSize = 10.sp,
                            letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(9.dp))
                        Box(
                            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF07171F))
                                .border(1.dp, Lime.copy(alpha = .45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (name.isBlank()) Text("Enter your name", color = Muted)
                            BasicTextField(
                                value = name,
                                onValueChange = { if (it.length <= 24) name = it },
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (error != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(error!!, color = Color(0xFFFF8A80), fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(17.dp))
                        Button(
                            onClick = {
                                if (name.trim().isEmpty()) {
                                    error = "Please enter your name."
                                } else {
                                    busy = true
                                    error = null
                                    scope.launch {
                                        try {
                                            val result = withContext(Dispatchers.IO) { createGuest(name.trim()) }
                                            onProfileCreated(name.trim(), result.first, result.second)
                                            created = true
                                        } catch (e: Exception) {
                                            error = "Profile couldn't be saved. Check your internet and try again."
                                        } finally { busy = false }
                                    }
                                }
                            },
                            enabled = !busy && name.trim().isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Night)
                        ) {
                            if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Night, strokeWidth = 2.dp)
                            else {
                                Text("CREATE PROFILE", fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp)
                                Spacer(Modifier.width(9.dp))
                                Icon(Icons.Filled.ArrowForward, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
        Text(
            "DEVELOPED BY KANVRAJ",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 27.dp),
            color = Muted.copy(alpha = .8f), fontSize = 10.sp, letterSpacing = 2.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun createGuest(name: String): Pair<String, String> {
    val connection = (URL("https://gatta-cricket-api.choudharylumba51.workers.dev/api/auth/guest")
        .openConnection() as HttpURLConnection)
    connection.requestMethod = "POST"
    connection.connectTimeout = 15000
    connection.readTimeout = 15000
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", "application/json")
    try {
        connection.outputStream.use {
            it.write(JSONObject().put("name", name).toString().toByteArray(Charsets.UTF_8))
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader().use { it.readText() }
        if (code !in 200..299) error("Profile request failed: $code")
        val json = JSONObject(body)
        return json.getString("playerId") to json.getString("playerKey")
    } finally { connection.disconnect() }
}
