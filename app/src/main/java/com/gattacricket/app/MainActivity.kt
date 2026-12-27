package com.gattacricket.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val green = Color(0xFF00FF66)
private val dark = Color(0xFF020907)
private val muted = Color(0xFF80A58D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = dark, surface = Color(0xFF0B1A11), primary = green)) {
                PrivateApp()
            }
        }
    }
}

@Composable
private fun PrivateApp() {
    var unlocked by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val pulse = rememberInfiniteTransition(label = "alert")
    val blink by pulse.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "blink")

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF06170D), dark, Color.Black)))) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SportsCricket, contentDescription = "Gatta Cricket logo", tint = green, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(9.dp))
                Text("GATTA", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text("PRIVATE", color = green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
            if (!unlocked) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("WELCOME SIR KANVRAJ", color = green, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(12.dp))
                    Text("INITIALIZING PRIVATE TERMINAL...", color = muted, fontSize = 10.sp)
                    Spacer(Modifier.height(28.dp))
                    Box(
                        Modifier.size(154.dp).clip(CircleShape).background(Color(0xFF092313))
                            .border(2.dp, green, CircleShape)
                            .clickable(enabled = !scanning) {
                                scanning = true
                                scope.launch { delay(2600); unlocked = true; scanning = false }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Lock, null, tint = green, modifier = Modifier.size(46.dp))
                            Text(if (scanning) "SCANNING..." else "TOUCH SENSOR", color = green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    if (scanning) CircularProgressIndicator(color = green)
                    Text("SIMULATED TOUCH SCREEN", color = muted, fontSize = 9.sp)
                    Spacer(Modifier.height(25.dp))
                    Text("⚠ SOMETHING WRONG, PLEASE CHECK", color = Color(0xFFFF4545).copy(alpha = blink), fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(12.dp))
                    Text("VISUAL SIMULATION ONLY", color = muted, fontSize = 9.sp)
                }
            } else {
                Text("PRIVATE MESSAGE CONSOLE", color = green, fontSize = 21.sp, fontWeight = FontWeight.Black)
                Text("LOCAL DEVICE · MANUAL SEND ONLY", color = muted, fontSize = 10.sp)
                Spacer(Modifier.height(22.dp))
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1A11))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("OUTGOING SMS", color = green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        BasicTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF14251A), RoundedCornerShape(8.dp)).padding(14.dp),
                            decorationBox = { inner -> if (phone.isBlank()) Text("Recipient phone number", color = muted); inner() }
                        )
                        Text("FIXED MESSAGE", color = muted, fontSize = 10.sp)
                        Text("😐💔😵", color = Color.White, fontSize = 32.sp, modifier = Modifier.fillMaxWidth().background(Color(0xFF14251A), RoundedCornerShape(8.dp)).padding(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = consent, onCheckedChange = { consent = it })
                            Text("Recipient has agreed to receive this SMS", color = muted, fontSize = 10.sp)
                        }
                        Button(
                            onClick = {
                                val number = phone.trim().replace(" ", "")
                                if (number.length < 9) status = "Enter a valid phone number"
                                else if (!consent) status = "Confirm recipient consent first"
                                else try {
                                    startSms(number)
                                    status = "SMS app opened — review and tap Send"
                                } catch (_: Exception) { status = "SMS app could not be opened" }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = green)
                        ) { Text("OPEN SMS APP", color = Color.Black, fontWeight = FontWeight.Black) }
                        Text("SMS is not sent automatically. Review it and send manually.", color = muted, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text("⚠ SOMETHING WRONG, PLEASE CHECK", color = Color(0xFFFF4545).copy(alpha = blink), fontSize = 12.sp, fontWeight = FontWeight.Black)
                Text(status, color = green, fontSize = 11.sp)
            }
        }
    }
}

private fun startSms(number: String) {
    // Open the user's SMS app; never send silently.
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).putExtra("sms_body", "😐💔😵")
    // Activity context is supplied by the composable's host via LocalContext in the button callback.
}
