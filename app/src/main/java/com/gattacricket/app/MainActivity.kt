package com.gattacricket.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val API = "https://gatta-cricket-api.choudharylumba51.workers.dev"
private val Night = Color(0xFF07131C)
private val Panel = Color(0xFF10232D)
private val Lime = Color(0xFFC7F36B)
private val Mint = Color(0xFF5DE0B1)
private val Muted = Color(0xFF9DB1B8)
private val characterNames = listOf("Kanvraj", "Hitesh", "Ramesh", "Junja", "Jeetu", "Manish")
private val characterIds = listOf("kanvraj", "hitesh", "ramesh", "junja", "jeetu", "manish")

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
                    savedId = prefs.getString("player_id", null),
                    savedKey = prefs.getString("player_key", null),
                    onProfileCreated = { name, playerId, playerKey ->
                        prefs.edit().putString("player_name", name).putString("player_id", playerId)
                            .putString("player_key", playerKey).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun GattaApp(
    savedName: String?, savedId: String?, savedKey: String?,
    onProfileCreated: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(savedName.orEmpty()) }
    var playerId by remember { mutableStateOf(savedId.orEmpty()) }
    var playerKey by remember { mutableStateOf(savedKey.orEmpty()) }
    var screen by remember { mutableStateOf(if (!savedId.isNullOrBlank() && !savedKey.isNullOrBlank()) "characters" else "welcome") }
    var selected by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var leaderboard by remember { mutableStateOf<List<BoardRow>>(emptyList()) }
    var period by remember { mutableStateOf("daily") }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A2028), Night, Color(0xFF050B12))))) {
        Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 26.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SportsCricket, null, tint = Lime, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Text("GATTA CRICKET", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Spacer(Modifier.weight(1f))
                if (screen != "welcome" && screen != "name") {
                    TextButton(onClick = { screen = "leaderboard" }) { Text("LEADERBOARD", color = Mint, fontSize = 10.sp) }
                }
            }
            Spacer(Modifier.height(24.dp))
            when (screen) {
                "welcome" -> {
                    Spacer(Modifier.weight(1f))
                    Text("WELCOME TO", color = Mint, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.Bold)
                    Text("GATTA", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Black, letterSpacing = 5.sp)
                    Text("CRICKET", color = Lime, fontSize = 31.sp, fontWeight = FontWeight.Bold, letterSpacing = 8.sp)
                    Spacer(Modifier.height(18.dp))
                    Text("THE STREET. THE SCHOOL. THE GAME.", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(35.dp))
                    Button(onClick = { screen = "name" }, modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Lime), shape = RoundedCornerShape(15.dp)) {
                        Text("LET'S PLAY", color = Night, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(10.dp)); Icon(Icons.Filled.ArrowForward, null, tint = Night)
                    }
                    Spacer(Modifier.weight(1f))
                }
                "name" -> {
                    Spacer(Modifier.height(35.dp))
                    Text("CREATE YOUR PLAYER", color = Lime, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("What should we call you?", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("अपना नाम लिखो और प्रोफाइल बनाओ।", color = Muted, fontSize = 14.sp)
                    Spacer(Modifier.height(24.dp))
                    BasicTextField(value = name, onValueChange = { if (it.length <= 24) name = it },
                        singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 17.sp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel)
                            .border(1.dp, Lime.copy(alpha = .5f), RoundedCornerShape(14.dp)).padding(18.dp),
                        decorationBox = { inner -> if (name.isBlank()) Text("Enter your name", color = Muted); inner() })
                    error?.let { Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp) }
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = {
                        busy = true; error = null
                        scope.launch {
                            try {
                                val pair = withContext(Dispatchers.IO) { createGuest(name.trim()) }
                                playerId = pair.first; playerKey = pair.second
                                onProfileCreated(name.trim(), playerId, playerKey)
                                screen = "characters"
                            } catch (_: Exception) { error = "Profile save nahi hua. Internet check karke dobara try karein." }
                            finally { busy = false }
                        }
                    }, enabled = name.trim().isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Lime), shape = RoundedCornerShape(15.dp)) {
                        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Night)
                        else Text("CREATE PROFILE", color = Night, fontWeight = FontWeight.ExtraBold)
                    }
                }
                "characters" -> {
                    Text("SELECT YOUR CHARACTER", color = Lime, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Apna player chuno. Har character ka score alag rahega.", color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(18.dp))
                    characterNames.forEachIndexed { index, character ->
                        val active = selected == index
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(15.dp))
                            .background(if (active) Color(0xFF263C31) else Panel)
                            .border(if (active) 2.dp else 1.dp, if (active) Lime else Color.White.copy(alpha = .08f), RoundedCornerShape(15.dp))
                            .clickable { selected = index }.padding(horizontal = 17.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(if (active) "●" else "○", color = if (active) Lime else Muted, fontSize = 19.sp)
                            Spacer(Modifier.width(14.dp))
                            Text(character, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.weight(1f))
                            if (active) Text("SELECTED", color = Lime, fontSize = 9.sp, letterSpacing = 1.sp)
                        }
                    }
                    Spacer(Modifier.height(15.dp))
                    Button(onClick = { screen = "ready" }, modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Lime), shape = RoundedCornerShape(15.dp)) {
                        Text("START GAME", color = Night, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(9.dp)); Icon(Icons.Filled.ArrowForward, null, tint = Night)
                    }
                    TextButton(onClick = { screen = "leaderboard" }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("VIEW LEADERBOARD", color = Mint)
                    }
                }
                "ready" -> {
                    Spacer(Modifier.weight(1f))
                    Text("READY, " + characterNames[selected].uppercase() + "?", color = Lime, fontSize = 24.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Text("Game playing screen agle step mein add hoga.", color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(25.dp))
                    Button(onClick = { screen = "characters" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Lime)) {
                        Text("BACK TO CHARACTERS", color = Night)
                    }
                    Spacer(Modifier.weight(1f))
                }
                "leaderboard" -> {
                    Text("LEADERBOARD", color = Lime, fontSize = 22.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("daily", "weekly", "monthly", "total").forEach { p ->
                            val label = when (p) { "daily" -> "DAILY"; "weekly" -> "WEEKLY"; "monthly" -> "MONTHLY"; else -> "TOTAL" }
                            FilterChip(selected = period == p, onClick = {
                                period = p; busy = true
                                scope.launch { leaderboard = withContext(Dispatchers.IO) { getLeaderboard(p) }; busy = false }
                            }, label = { Text(label, fontSize = 9.sp) })
                        }
                    }
                    LaunchedEffect(period) {
                        busy = true
                        leaderboard = withContext(Dispatchers.IO) { getLeaderboard(period) }
                        busy = false
                    }
                    if (busy) CircularProgressIndicator(color = Lime)
                    else if (leaderboard.isEmpty()) Text("Abhi is period mein koi score nahi hai.", color = Muted, modifier = Modifier.padding(top = 20.dp))
                    else LazyColumn { itemsIndexed(leaderboard) { index, row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(Panel).padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("#" + (index + 1), color = Lime, fontWeight = FontWeight.Black)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(row.characterName + " · " + row.name, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(row.matches.toString() + " matches · Best " + row.bestScore, color = Muted, fontSize = 11.sp)
                            }
                            Text(row.runs.toString() + " runs", color = Lime, fontWeight = FontWeight.ExtraBold)
                        }
                    } }
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { screen = "characters" }) { Text("BACK", color = Mint) }
                }
            }
            Spacer(Modifier.weight(if (screen == "welcome" || screen == "ready") 0.1f else 0f))
            Text("DEVELOPED BY KANVRAJ", color = Muted.copy(alpha = .8f), fontSize = 10.sp,
                letterSpacing = 2.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp))
        }
    }
}

private data class BoardRow(val name: String, val characterName: String, val runs: Int, val matches: Int, val bestScore: Int)

private fun createGuest(name: String): Pair<String, String> {
    val connection = (URL(API + "/api/auth/guest").openConnection() as HttpURLConnection)
    connection.requestMethod = "POST"; connection.connectTimeout = 15000; connection.readTimeout = 15000
    connection.doOutput = true; connection.setRequestProperty("Content-Type", "application/json")
    try {
        connection.outputStream.use { it.write(JSONObject().put("name", name).toString().toByteArray(Charsets.UTF_8)) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader().use { it.readText() }
        if (code !in 200..299) error("Profile request failed")
        val obj = JSONObject(body)
        return obj.getString("playerId") to obj.getString("playerKey")
    } finally { connection.disconnect() }
}

private fun getLeaderboard(period: String): List<BoardRow> {
    val connection = (URL(API + "/api/leaderboard?period=" + period).openConnection() as HttpURLConnection)
    connection.connectTimeout = 12000; connection.readTimeout = 12000
    try {
        val code = connection.responseCode
        if (code !in 200..299) return emptyList()
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val array: JSONArray = JSONObject(body).optJSONArray("players") ?: JSONArray()
        return (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            BoardRow(o.optString("name", "Player"), o.optString("characterName", "Player"),
                o.optInt("runs"), o.optInt("matches"), o.optInt("bestScore"))
        }
    } finally { connection.disconnect() }
}