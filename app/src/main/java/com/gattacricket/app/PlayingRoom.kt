package com.gattacricket.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

private val netBg = Color(0xFF08171C)
private val netPanel = Color(0xFF173039)
private val netLime = Color(0xFFC7F36B)
private val netMuted = Color(0xFFA8BEC0)

@Composable
fun PlayingRoomScreen(playerName: String, format: String, onBack: () -> Unit) {
    var shot by remember { mutableStateOf("DRIVE") }
    var pull by remember { mutableFloatStateOf(0f) }
    var hint by remember { mutableStateOf("गत्ते को हल्का पीछे खींचें, फिर छोड़ें") }
    Column(Modifier.fillMaxSize().background(netBg).padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ BACK", color = netLime) }
            Spacer(Modifier.weight(1f))
            Text("GATTA CRICKET", color = Color.White, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text("PLAYING ROOM", color = netLime, fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(netPanel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(format.uppercase(), color = netLime, fontWeight = FontWeight.Black)
                Text("COVERED NET · PLAYER VS BOT", color = netMuted, fontSize = 9.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("0/0", color = Color.White, fontWeight = FontWeight.Black, fontSize = 21.sp)
                Text("0.0 OVERS", color = netMuted, fontSize = 9.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        NetGroundScene(playerName, pull, { pull = it }, Modifier.weight(1f).fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Text("SHOT CONTROL", color = netLime, fontSize = 11.sp, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("DEFEND", "DRIVE", "PULL", "CUT").forEach { item ->
                val active = shot == item
                Surface(onClick = { shot = item; hint = "$item चुना गया — अब टाइमिंग से गत्ता चलाएँ" }, modifier = Modifier.weight(1f), color = if (active) netLime else netPanel, shape = RoundedCornerShape(10.dp)) {
                    Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                        Text(item, color = if (active) netBg else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Row(Modifier.padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(hint, color = netMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
            Button(onClick = { hint = "$shot चुना गया — बॉल/स्कोर इंजन अगला चरण है" }, colors = ButtonDefaults.buttonColors(containerColor = netLime), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 7.dp)) {
                Text("SHOT", color = netBg, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun NetGroundScene(playerName: String, pull: Float, onPull: (Float) -> Unit, modifier: Modifier) {
    val animatedPull by animateFloatAsState(pull, label = "gattaPull")
    var drag by remember { mutableFloatStateOf(0f) }
    Box(modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Color(0xFF45636A), RoundedCornerShape(18.dp))) {
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            detectDragGestures(
                onDragEnd = { drag = 0f; onPull(0f) },
                onDragCancel = { drag = 0f; onPull(0f) },
                onDrag = { change, amount ->
                    change.consume()
                    drag = (drag + amount.y / 170f).coerceIn(0f, 1f)
                    onPull(drag)
                }
            )
        }) {
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF172F32))
            // Low covered roof, beams and compact net walls
            drawRect(Color(0xFF344448), size = androidx.compose.ui.geometry.Size(w, h * .11f))
            for (i in 0..5) {
                val x = w * i / 5f
                drawLine(Color(0xFF718080), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x - w * .06f, h * .12f), 5f)
            }
            drawLine(Color(0xFF9BA9A0), androidx.compose.ui.geometry.Offset(0f, h * .11f), androidx.compose.ui.geometry.Offset(w, h * .11f), 5f)
            for (i in 0..20) {
                val x = w * i / 20f
                drawLine(Color(0xFFB3C9B7).copy(alpha = .28f), androidx.compose.ui.geometry.Offset(x, h * .12f), androidx.compose.ui.geometry.Offset(x, h * .84f), 1f)
            }
            for (i in 0..12) {
                val y = h * (.15f + i * .052f)
                drawLine(Color(0xFFB3C9B7).copy(alpha = .2f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), 1f)
            }
            drawLine(Color(0xFF87968C), androidx.compose.ui.geometry.Offset(w * .035f, h * .1f), androidx.compose.ui.geometry.Offset(w * .035f, h * .88f), 8f)
            drawLine(Color(0xFF87968C), androidx.compose.ui.geometry.Offset(w * .965f, h * .1f), androidx.compose.ui.geometry.Offset(w * .965f, h * .88f), 8f)
            drawRect(Color(0xFF286344), topLeft = androidx.compose.ui.geometry.Offset(0f, h * .48f), size = androidx.compose.ui.geometry.Size(w, h * .52f))
            val pitch = Path().apply {
                moveTo(w * .40f, h * .25f); lineTo(w * .60f, h * .25f)
                lineTo(w * .79f, h * .96f); lineTo(w * .21f, h * .96f); close()
            }
            drawPath(pitch, Color(0xFFB9A77F))
            drawLine(Color(0xFFE9D9B4), androidx.compose.ui.geometry.Offset(w * .40f, h * .25f), androidx.compose.ui.geometry.Offset(w * .21f, h * .96f), 2f)
            drawLine(Color(0xFFE9D9B4), androidx.compose.ui.geometry.Offset(w * .60f, h * .25f), androidx.compose.ui.geometry.Offset(w * .79f, h * .96f), 2f)
            // Bowler and far wicket
            for (i in -1..1) drawLine(Color(0xFFFFE8B7), androidx.compose.ui.geometry.Offset(w * .5f + i * w * .018f, h * .31f), androidx.compose.ui.geometry.Offset(w * .5f + i * w * .018f, h * .245f), 3f)
            drawCircle(Color(0xFFE8B891), w * .024f, androidx.compose.ui.geometry.Offset(w * .5f, h * .18f))
            drawRoundRect(Color(0xFF2679B6), androidx.compose.ui.geometry.Offset(w * .46f, h * .205f), androidx.compose.ui.geometry.Size(w * .08f, h * .105f), androidx.compose.ui.geometry.CornerRadius(10f))
            drawLine(Color(0xFFE8B891), androidx.compose.ui.geometry.Offset(w * .46f, h * .23f), androidx.compose.ui.geometry.Offset(w * .42f, h * .30f), 6f)
            drawLine(Color(0xFFE8B891), androidx.compose.ui.geometry.Offset(w * .54f, h * .23f), androidx.compose.ui.geometry.Offset(w * .58f, h * .30f), 6f)
            // Six close fielders, scaled for a small indoor net
            listOf(.22f to .40f, .78f to .40f, .16f to .61f, .84f to .61f, .31f to .34f, .69f to .34f).forEachIndexed { index, p ->
                drawCircle(Color(0xFFE7B68D), w * .014f, androidx.compose.ui.geometry.Offset(w * p.first, h * p.second))
                drawRoundRect(if (index % 2 == 0) Color(0xFFE6A33E) else Color(0xFF39A184), androidx.compose.ui.geometry.Offset(w * p.first - w * .012f, h * p.second + h * .018f), androidx.compose.ui.geometry.Size(w * .024f, h * .055f), androidx.compose.ui.geometry.CornerRadius(7f))
            }
            // Batter and jersey
            drawCircle(Color(0xFFE8B891), w * .032f, androidx.compose.ui.geometry.Offset(w * .5f, h * .70f))
            drawRoundRect(Color(0xFF1D79AD), androidx.compose.ui.geometry.Offset(w * .455f, h * .73f), androidx.compose.ui.geometry.Size(w * .09f, h * .14f), androidx.compose.ui.geometry.CornerRadius(12f))
            drawLine(Color(0xFFE8B891), androidx.compose.ui.geometry.Offset(w * .46f, h * .76f), androidx.compose.ui.geometry.Offset(w * .39f, h * .69f), 8f)
            drawLine(Color(0xFFE8B891), androidx.compose.ui.geometry.Offset(w * .54f, h * .76f), androidx.compose.ui.geometry.Offset(w * .61f, h * .69f), 8f)
            drawLine(Color(0xFF202C38), androidx.compose.ui.geometry.Offset(w * .475f, h * .86f), androidx.compose.ui.geometry.Offset(w * .45f, h * .98f), 10f)
            drawLine(Color(0xFF202C38), androidx.compose.ui.geometry.Offset(w * .525f, h * .86f), androidx.compose.ui.geometry.Offset(w * .55f, h * .98f), 10f)
            // Flat rectangular cardboard, not a bat or shield; both hands grip its top corners.
            val shift = animatedPull * h * .035f
            rotate(-12f - animatedPull * 16f, pivot = androidx.compose.ui.geometry.Offset(w * .5f, h * .72f)) {
                drawRoundRect(Color(0xFF9D642F), androidx.compose.ui.geometry.Offset(w * .465f, h * .55f + shift), androidx.compose.ui.geometry.Size(w * .07f, h * .19f), androidx.compose.ui.geometry.CornerRadius(4f))
                drawRoundRect(Color(0xFFD5A16A), androidx.compose.ui.geometry.Offset(w * .472f, h * .56f + shift), androidx.compose.ui.geometry.Size(w * .056f, h * .17f), androidx.compose.ui.geometry.CornerRadius(3f))
            }
            drawCircle(Color(0xFFE8B891), w * .012f, androidx.compose.ui.geometry.Offset(w * .465f, h * .57f + shift))
            drawCircle(Color(0xFFE8B891), w * .012f, androidx.compose.ui.geometry.Offset(w * .535f, h * .57f + shift))
            drawCircle(Color(0xFFE84A3C), w * .012f, androidx.compose.ui.geometry.Offset(w * (.5f + animatedPull * .04f), h * (.39f + animatedPull * .02f)))
        }
        Column(Modifier.align(Alignment.TopStart).padding(9.dp)) {
            Text("COVERED NET ARENA", color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp)
            Text("ROOF + SIDE NETS", color = Color(0xFFB8D5C5), fontSize = 8.sp)
        }
        Column(Modifier.align(Alignment.TopEnd).padding(9.dp), horizontalAlignment = Alignment.End) {
            Text("BOT BOWLER", color = netLime, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            Text("6 FIELDERS", color = Color.White, fontSize = 8.sp)
        }
        Text(playerName.uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 13.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xCC123D59)).padding(horizontal = 8.dp, vertical = 3.dp))
        Text("हल्का नीचे खींचें = गत्ता पीछे", color = Color.White, fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomStart).padding(7.dp).background(Color(0x99000000), RoundedCornerShape(5.dp)).padding(5.dp))
    }
}
