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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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
    var title by remember { mutableStateOf("CYBER SECURITY WARNING") }
    var message by remember { mutableStateOf("Possible cyber threat detected. Do not share OTP, UPI PIN, passwords or banking details. Contact your bank using its official number if you notice suspicious activity.") }
    var confirmed by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val alertHistory = remember { mutableStateListOf<String>() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pulse = rememberInfiniteTransition(label = "alert")
    val blink by pulse.animateFloat(0.25f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "blink")

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF06170D), dark, Color.Black)))) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SportsCricket, contentDescription = "Gatta Cricket logo", tint = green, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(9.dp))
                Text("GATTA", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Text("PRIVATE SECURITY", color = green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                                scope.launch { delay(1800); unlocked = true; scanning = false }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = green, modifier = Modifier.size(46.dp))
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
                Text("CYBER EMERGENCY CONSOLE", color = green, fontSize = 21.sp, fontWeight = FontWeight.Black)
                Text("MANUAL ALERT · NO BACKGROUND SENDING", color = muted, fontSize = 10.sp)
                Spacer(Modifier.height(18.dp))
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1A11))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Text("SENDER DISPLAY", color = muted, fontSize = 10.sp)
                        Text("😐💔😵  |  PRIVATE SECURITY ALERT", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Recipient mobile number", color = green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        BasicTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(16) },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF14251A), RoundedCornerShape(8.dp)).padding(14.dp),
                            decorationBox = { inner -> if (phone.isBlank()) Text("+91 mobile number", color = muted); inner() }
                        )
                        Text("ALERT TITLE", color = green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it.take(80) },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth().background(Color(0xFF14251A), RoundedCornerShape(8.dp)).padding(12.dp)
                        )
                        Text("QUICK VERIFIED TEMPLATES", color = green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { title = "OTP / ACCOUNT SAFETY"; message = "Never share OTP, UPI PIN, CVV or passwords. Banks will never ask you to reveal these details. If you suspect fraud, contact your bank through its official app or website." }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) { Text("OTP SAFETY", fontSize = 9.sp) }
                            OutlinedButton(onClick = { title = "SUSPICIOUS LINK ALERT"; message = "Do not open unexpected links or install unknown APK files. Verify the sender through an official channel before sharing information or making a payment." }, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) { Text("LINK ALERT", fontSize = 9.sp) }
                        }
                        OutlinedButton(onClick = { title = "UPI PAYMENT SAFETY"; message = "Never enter your UPI PIN to receive money or approve an unknown collect request. Check recipient and amount before authorizing a payment." }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(7.dp)) { Text("UPI SAFETY TEMPLATE") }
                        Text("WARNING MESSAGE", color = green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        BasicTextField(
                            value = message,
                            onValueChange = { message = it.take(700) },
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp).background(Color(0xFF14251A), RoundedCornerShape(8.dp)).padding(12.dp)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                            Text("I confirm this is a genuine, verified safety warning.", color = muted, fontSize = 10.sp)
                        }
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(title + "\n\n" + message)); status = "Warning copied to clipboard." }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = green)) { Text("COPY WARNING TEXT") }
                        Button(
                            onClick = {
                                val number = phone.trim()
                                when {
                                    number.length < 10 -> status = "Enter a valid mobile number."
                                    title.isBlank() || message.isBlank() -> status = "Enter the alert title and message."
                                    !confirmed -> status = "Confirm the warning is verified."
                                    else -> try {
                                        val body = "$title\n\n$message\n\nDo not share OTP, PIN or passwords."
                                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).putExtra("sms_body", body))
                                        alertHistory.add(0, number + " · " + title)
                                        while (alertHistory.size > 5) alertHistory.removeAt(alertHistory.lastIndex)
                                        status = "SMS app opened. Review and tap Send."
                                    } catch (_: Exception) { status = "Could not open the SMS app." }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = green)
                        ) { Text("PREPARE WARNING SMS", color = Color.Black, fontWeight = FontWeight.Black) }
                        OutlinedButton(
                            onClick = {
                                val number = phone.trim()
                                if (number.length < 10) status = "Enter a valid mobile number."
                                else try {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                                    status = "Phone dialer opened. You choose whether to call."
                                } catch (_: Exception) { status = "Could not open phone dialer." }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = green)
                        ) { Text("OPEN CALL DIALER") }
                        Text("SMS and calls use your normal SIM. The recipient may see your phone number; the emoji is only an in-app label, not an SMS sender ID.", color = muted, fontSize = 10.sp)
                        Text(status, color = green, fontSize = 11.sp)
                        if (alertHistory.isNotEmpty()) {
                            Text("RECENT ALERTS · THIS SESSION", color = green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            alertHistory.forEach { item -> Text("• " + item, color = muted, fontSize = 10.sp) }
                            Text("Session history only; clears when the app process ends.", color = muted, fontSize = 9.sp)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("⚠ Verify the threat before issuing an alert.", color = Color(0xFFFF4545).copy(alpha = blink), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
