package com.gattacricket.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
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
import kotlinx.coroutines.delay
import kotlin.random.Random

private val netBg = Color(0xFF08171C)
private val netPanel = Color(0xFF173039)
private val netLime = Color(0xFFC7F36B)
private val netMuted = Color(0xFFA8BEC0)
private val roster = listOf("Kanvraj", "Hitesh", "Ramesh", "Junja", "Jeetu", "Manish")

@Composable
fun PlayingRoomScreen(playerName: String, format: String, mode: String = "batting", target: Int = 0, innings: Int = 1, isMatch: Boolean = false, onBack: () -> Unit, onMatchFinished: (Int, Int, Int) -> Unit = { _, _, _ -> }) {
    var shot by remember(mode) { mutableStateOf(if (mode == "bowling") "PACE" else "DRIVE") }
    var pull by remember { mutableFloatStateOf(0f) }
    var swing by remember { mutableFloatStateOf(0f) }
    var score by remember { mutableIntStateOf(0) }
    var wickets by remember { mutableIntStateOf(0) }
    var balls by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("गत्ते को हल्का पीछे खींचें, फिर शॉट लगाएँ") }
    var celebration by remember { mutableStateOf("") }
    var ballProgress by remember { mutableFloatStateOf(0f) }
    var deliveryProgress by remember { mutableFloatStateOf(0f) }
    var fieldMove by remember { mutableFloatStateOf(0f) }
    var deliveryOutcome by remember { mutableIntStateOf(0) }
    var botDeliveryStyle by remember { mutableStateOf("PACE") }
    var botIntent by remember { mutableStateOf("BALANCED") }
    var busy by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var inningsSaved by remember(mode, format) { mutableStateOf(false) }
    val animatedBall by animateFloatAsState(ballProgress, animationSpec = tween(durationMillis = 900, easing = LinearEasing), label = "ballFlight")
    val animatedDelivery by animateFloatAsState(deliveryProgress, animationSpec = tween(durationMillis = 650, easing = LinearEasing), label = "incomingDelivery")
    val animatedField by animateFloatAsState(fieldMove, animationSpec = tween(durationMillis = 900, easing = LinearEasing), label = "fielderMove")
    val animatedSwing by animateFloatAsState(swing, animationSpec = tween(durationMillis = 180), label = "gattaSwing")

    BackHandler(enabled = isMatch) {
        if (showExitDialog) showExitDialog = false else showExitDialog = true
    }
    val lineup = selectFieldingLineup(roster, playerName, balls)
    val bowler = lineup.bowler
    val fielders = lineup.fielders
    val maxWickets = if (format.contains("TEST", true)) 1 else 4
    val maxBalls = when {
        format.contains("1 OVER", true) -> 6
        format.contains("5 OVER", true) -> 30
        format.contains("2 OVER", true) -> 12
        format.contains("3 OVER", true) -> 18
        else -> Int.MAX_VALUE
    }
    val overText = cricketOvers(balls)

    fun playShot() {
        if (busy || inningsSaved || wickets >= maxWickets || balls >= maxBalls || (target > 0 && score >= target)) return
        if (mode == "bowling") {
            botIntent = chooseBotBattingIntent(score, balls, target, maxBalls, Random.nextInt(100))
            deliveryOutcome = resolveBotBattingOutcome(shot, botIntent, Random.nextInt(100))
            message = when (botIntent) {
                "AGGRESSIVE" -> "BOT आक्रामक शॉट खेलने की कोशिश करेगा..."
                "DEFENSIVE" -> "BOT संभलकर खेल रहा है..."
                else -> "BOT संतुलित शॉट खेलेगा..."
            }
        } else {
            botDeliveryStyle = chooseBotDeliveryStyle(shot, score, balls, wickets, Random.nextInt(100))
            deliveryOutcome = resolveBotBowlingOutcome(shot, pull, botDeliveryStyle, Random.nextInt(100))
            message = "बॉलर की $botDeliveryStyle गेंद आ रही है..."
        }
        swing = 0f
        ballProgress = 0f
        deliveryProgress = 1f
        fieldMove = 0f
        busy = true
        celebration = ""
    }

    LaunchedEffect(busy) {
        if (busy) {
            delay(650)
            deliveryProgress = 0f
            swing = 1f
            ballProgress = 1f
            fieldMove = 1f
            delay(180)
            swing = 0f
            delay(720)
            val outcome = deliveryOutcome
            balls += 1
            if (outcome < 0) {
                wickets += 1
                celebration = "OUT!"
                message = "फील्डर ने कैच पकड़ लिया!"
            } else {
                score += outcome
                celebration = when (outcome) { 4 -> "FOUR!"; 6 -> "SIX!"; else -> if (outcome > 0) "$outcome RUN" else "DOT BALL" }
                message = when (outcome) {
                    4 -> "चौका! गेंद सामने वाली नेट-बाउंड्री तक पहुँची।"
                    6 -> "छक्का! गेंद छत/ऊपरी बाउंड्री तक गई।"
                    0 -> "फील्डर ने गेंद रोक दी।"
                    else -> "दूरी के हिसाब से ऑटो रन मिले।"
                }
            }
            delay(900)
            celebration = ""
            ballProgress = 0f
            deliveryProgress = 0f
            fieldMove = 0f
            pull = 0f
            busy = false
            if (wickets >= maxWickets || balls >= maxBalls || (target > 0 && score >= target)) {
                message = "पारी समाप्त — कुल $score रन, $wickets विकेट"
                if (!inningsSaved) {
                    inningsSaved = true
                    onMatchFinished(score, wickets, balls)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(netBg).padding(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { if (isMatch) showExitDialog = true else onBack() }) { Text("‹ BACK", color = netLime) }
            Spacer(Modifier.weight(1f))
            Text("GATTA CRICKET", color = Color.White, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text("PLAYING ROOM", color = netLime, fontSize = 9.sp)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(netPanel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (innings > 1) "2ND INNINGS · $format".uppercase() else if (mode == "match") "1ST INNINGS · $format".uppercase() else format.uppercase(), color = netLime, fontWeight = FontWeight.Black)
                Text(if (target > 0) "TARGET: $target · SMALL COVERED NET" else "SMALL COVERED NET · 1 VS 1", color = netMuted, fontSize = 9.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("$score/$wickets", color = Color.White, fontWeight = FontWeight.Black, fontSize = 21.sp)
                Text(if (mode == "bowling") "BOT SCORE" else "YOUR SCORE", color = netMuted, fontSize = 8.sp)
                Text("$overText OVERS · $balls BALLS · RR ${cricketRunRate(score, balls)}", color = netMuted, fontSize = 9.sp)
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (mode == "bowling") "BOWLER: ${playerName.uppercase()}" else "BATTER: ${playerName.uppercase()}", color = netLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(if (mode == "bowling") "BOT BATTER: ${bowler.uppercase()}" else "BOWLER: ${bowler.uppercase()}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(5.dp))
        NetGroundScene(playerName, bowler, fielders, pull, animatedBall, animatedField, deliveryOutcome, if (mode == "bowling") "DRIVE" else shot, animatedSwing, animatedDelivery,
            onPull = { pull = it }, celebration = celebration,
            modifier = Modifier.weight(1f).fillMaxWidth())
        Spacer(Modifier.height(7.dp))
        Text(if (mode == "bowling") "BOWLING CONTROLS · BOT BATTING" else "SHOT CONTROL", color = netLime, fontSize = 11.sp, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            (if (mode == "bowling") listOf("PACE", "SWING", "YORKER", "BOUNCER") else listOf("DEFEND", "DRIVE", "PULL", "CUT")).forEach { item ->
                val active = shot == item
                Surface(onClick = { shot = item; message = "$item चुना गया" }, enabled = !busy && !inningsSaved && wickets < maxWickets && balls < maxBalls && (target == 0 || score < target), modifier = Modifier.weight(1f), color = if (active) netLime else netPanel, shape = RoundedCornerShape(9.dp)) {
                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                        Text(item, color = if (active) netBg else Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(message, color = netMuted, fontSize = 9.sp, modifier = Modifier.weight(1f))
            Button(onClick = { playShot() }, enabled = !busy && !inningsSaved && wickets < maxWickets && balls < maxBalls && (target == 0 || score < target),
                colors = ButtonDefaults.buttonColors(containerColor = netLime),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 7.dp)) {
                Text(if (busy) "..." else "SHOT", color = netBg, fontWeight = FontWeight.Black)
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("मैच छोड़ना चाहते हैं?") },
            text = { Text("मैच बीच में छोड़ने पर यह मैच अधूरा रहेगा। क्या आप सच में बाहर जाना चाहते हैं?") },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; onBack() }) {
                    Text("हाँ, मैच छोड़ें")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("नहीं, खेल जारी रखें")
                }
            },
            containerColor = netPanel,
            titleContentColor = Color.White,
            textContentColor = netMuted
        )
    }
}

@Composable
private fun NetGroundScene(
    playerName: String, bowler: String, fielders: List<String>, pull: Float,
    ballProgress: Float, fieldMove: Float, ballOutcome: Int, shotType: String, swingProgress: Float, deliveryProgress: Float, onPull: (Float) -> Unit,
    celebration: String, modifier: Modifier
) {
    val animatedPull by animateFloatAsState(pull, label = "gattaPull")
    val primaryFielder = primaryFielderIndex(ballOutcome, shotType)
    val batterPalette = characterPalette(characterIndex(playerName))
    val bowlerPalette = characterPalette(characterIndex(bowler))
    Box(modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Color(0xFF45636A), RoundedCornerShape(18.dp))) {
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            var dragDistance = 0f
            detectDragGestures(
                onDragStart = { dragDistance = 0f },
                onDragEnd = { dragDistance = 0f },
                onDragCancel = { dragDistance = 0f; onPull(0f) },
                onDrag = { change, amount ->
                    change.consume()
                    dragDistance = (dragDistance + amount.y).coerceIn(0f, 220f)
                    onPull(dragDistance / 220f)
                }
            )
        }) {
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF172F32))
            drawRect(Color(0xFF344448), size = androidx.compose.ui.geometry.Size(w, h * .10f))
            for (i in 0..6) {
                val x = w * i / 6f
                drawLine(Color(0xFF82938D), androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Offset(x - w * .035f, h * .15f), 4f)
            }
            for (i in 0..18) {
                val x = w * i / 18f
                drawLine(Color(0xFFB3C9B7).copy(alpha = .30f), androidx.compose.ui.geometry.Offset(x, h * .12f), androidx.compose.ui.geometry.Offset(x, h * .91f), 1f)
            }
            for (i in 0..12) {
                val y = h * (.15f + i * .058f)
                drawLine(Color(0xFFB3C9B7).copy(alpha = .22f), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), 1f)
            }
            drawRect(Color(0xFF286344), topLeft = androidx.compose.ui.geometry.Offset(0f, h * .45f), size = androidx.compose.ui.geometry.Size(w, h * .55f))
            val pitch = Path().apply {
                moveTo(w * .40f, h * .23f); lineTo(w * .60f, h * .23f)
                lineTo(w * .78f, h * .96f); lineTo(w * .22f, h * .96f); close()
            }
            drawPath(pitch, Color(0xFFB9A77F))
            // Far wicket and one bot bowler
            for (i in -1..1) drawLine(Color(0xFFFFE8B7), androidx.compose.ui.geometry.Offset(w * .5f + i * w * .018f, h * .30f), androidx.compose.ui.geometry.Offset(w * .5f + i * w * .018f, h * .235f), 3f)
            drawCircle(Color(0xFFE8B891), w * .022f, androidx.compose.ui.geometry.Offset(w * .5f, h * .16f))
            drawRoundRect(bowlerPalette.jersey, androidx.compose.ui.geometry.Offset(w * .46f, h * .185f), androidx.compose.ui.geometry.Size(w * .08f, h * .105f), androidx.compose.ui.geometry.CornerRadius(9f))
            // Three fielders with distinct chase, stop, dive and catch animation.
            val spots = listOf(.22f to .43f, .78f to .43f, .50f to .53f)
            spots.forEachIndexed { i, home ->
                val action = fieldingAction(ballOutcome, i, primaryFielder)
                val motion = fielderMotion(i, ballOutcome, shotType, fieldMove, primaryFielder)
                val x = w * motion.x
                val y = h * motion.y
                val bodyWidth = w * .024f
                val bodyHeight = h * .058f
                val bodyCenter = androidx.compose.ui.geometry.Offset(x, y + h * .035f)
                val leanAngle = motion.lean * 24f + motion.dive * motion.lean * 52f
                rotate(leanAngle, pivot = bodyCenter) {
                    // Head and jersey torso
                    drawCircle(Color(0xFFE7B68D), w * .014f,
                        androidx.compose.ui.geometry.Offset(x, y))
                    drawRoundRect(
                        characterPalette(characterIndex(fielders.getOrNull(i).orEmpty())).jersey,
                        androidx.compose.ui.geometry.Offset(x - bodyWidth / 2f, y + h * .018f),
                        androidx.compose.ui.geometry.Size(bodyWidth, bodyHeight),
                        androidx.compose.ui.geometry.CornerRadius(7f)
                    )
                    val shoulderY = y + h * .030f
                    val armSpan = w * (.018f + motion.catchReach * .018f + motion.dive * .012f)
                    val armLift = h * (.022f + motion.catchReach * .045f)
                    val reachSide = if (motion.lean < 0f) -1f else 1f
                    // Arms rise together for a catch, or stretch toward the ball on a dive.
                    drawLine(Color(0xFFE7B68D),
                        androidx.compose.ui.geometry.Offset(x - bodyWidth * .42f, shoulderY),
                        androidx.compose.ui.geometry.Offset(x - armSpan, shoulderY - armLift * (if (action == FieldingAction.CATCH) 1f else .25f)), w * .006f)
                    drawLine(Color(0xFFE7B68D),
                        androidx.compose.ui.geometry.Offset(x + bodyWidth * .42f, shoulderY),
                        androidx.compose.ui.geometry.Offset(x + armSpan * (if (action == FieldingAction.DIVE) reachSide else 1f), shoulderY - armLift * (if (action == FieldingAction.CATCH) 1f else .25f)), w * .006f)
                    val legSpread = w * (.010f + motion.dive * .012f)
                    drawLine(Color(0xFF202C38),
                        androidx.compose.ui.geometry.Offset(x - bodyWidth * .20f, y + h * .070f),
                        androidx.compose.ui.geometry.Offset(x - legSpread, y + h * (.092f + motion.dive * .012f)), w * .007f)
                    drawLine(Color(0xFF202C38),
                        androidx.compose.ui.geometry.Offset(x + bodyWidth * .20f, y + h * .070f),
                        androidx.compose.ui.geometry.Offset(x + legSpread, y + h * (.092f + motion.dive * .012f)), w * .007f)
                }
                if (action == FieldingAction.STOP && fieldMove > .7f) {
                    drawCircle(Color(0xFFFFD66B), w * .020f,
                        androidx.compose.ui.geometry.Offset(x, y + h * .082f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f))
                }
            }
            // Batter and jersey
            drawCircle(Color(0xFFE8B891), w * .030f, androidx.compose.ui.geometry.Offset(w * .5f, h * .72f))
            drawRoundRect(batterPalette.jersey, androidx.compose.ui.geometry.Offset(w * .455f, h * .75f), androidx.compose.ui.geometry.Size(w * .09f, h * .13f), androidx.compose.ui.geometry.CornerRadius(10f))
            drawLine(Color(0xFFE8B891), androidx.compose.ui.geometry.Offset(w * .46f, h * .77f), androidx.compose.ui.geometry.Offset(w * .40f, h * .69f), 7f)
            drawLine(Color(0xFFE8B891), androidx.compose.ui.geometry.Offset(w * .54f, h * .77f), androidx.compose.ui.geometry.Offset(w * .60f, h * .69f), 7f)
            drawLine(Color(0xFF202C38), androidx.compose.ui.geometry.Offset(w * .475f, h * .87f), androidx.compose.ui.geometry.Offset(w * .45f, h * .98f), 9f)
            drawLine(Color(0xFF202C38), androidx.compose.ui.geometry.Offset(w * .525f, h * .87f), androidx.compose.ui.geometry.Offset(w * .55f, h * .98f), 9f)
            val shift = animatedPull * h * .035f
            rotate(-12f - animatedPull * 16f + swingProgress * 62f, pivot = androidx.compose.ui.geometry.Offset(w * .5f, h * .72f)) {
                drawRoundRect(Color(0xFF9D642F), androidx.compose.ui.geometry.Offset(w * .465f, h * .55f + shift), androidx.compose.ui.geometry.Size(w * .07f, h * .19f), androidx.compose.ui.geometry.CornerRadius(4f))
                drawRoundRect(Color(0xFFD5A16A), androidx.compose.ui.geometry.Offset(w * .472f, h * .56f + shift), androidx.compose.ui.geometry.Size(w * .056f, h * .17f), androidx.compose.ui.geometry.CornerRadius(3f))
            }
            drawCircle(Color(0xFFE8B891), w * .012f, androidx.compose.ui.geometry.Offset(w * .465f, h * .57f + shift))
            drawCircle(Color(0xFFE8B891), w * .012f, androidx.compose.ui.geometry.Offset(w * .535f, h * .57f + shift))
            if (deliveryProgress > 0f && ballProgress <= 0f) {
                val incoming = incomingBallPoint(deliveryProgress)
                val radius = w * (.010f + deliveryProgress * .008f)
                drawCircle(Color(0xFFFF4D3D), radius,
                    androidx.compose.ui.geometry.Offset(w * incoming.x, h * incoming.y))
                drawCircle(Color.White.copy(alpha = .65f), radius * .25f,
                    androidx.compose.ui.geometry.Offset(w * incoming.x - radius * .2f, h * incoming.y - radius * .2f))
            } else if (ballProgress > 0f) {
                val flight = ballFlightPoint(ballProgress, ballOutcome, shotType, pull)
                val bx = w * flight.x
                val by = h * flight.y
                val ballRadius = w * .018f * flight.scale
                // Short fading trail gives the ball visible speed and direction.
                val trailStart = ballFlightPoint((ballProgress - .055f).coerceAtLeast(0f), ballOutcome, shotType, pull)
                val trailMid = ballFlightPoint((ballProgress - .025f).coerceAtLeast(0f), ballOutcome, shotType, pull)
                drawLine(Color(0xFFFF8B65).copy(alpha = .22f),
                    androidx.compose.ui.geometry.Offset(w * trailStart.x, h * trailStart.y),
                    androidx.compose.ui.geometry.Offset(w * trailMid.x, h * trailMid.y), ballRadius * 1.5f)
                drawLine(Color(0xFFFFB09A).copy(alpha = .48f),
                    androidx.compose.ui.geometry.Offset(w * trailMid.x, h * trailMid.y),
                    androidx.compose.ui.geometry.Offset(bx, by), ballRadius)
                drawCircle(Color(0xFFFF4D3D), ballRadius, androidx.compose.ui.geometry.Offset(bx, by))
                drawCircle(Color.White.copy(alpha = .65f), ballRadius * .28f,
                    androidx.compose.ui.geometry.Offset(bx - ballRadius * .25f, by - ballRadius * .25f))
            } else {
                drawCircle(Color(0xFFE84A3C), w * .012f, androidx.compose.ui.geometry.Offset(w * .5f, h * .39f))
            }
        }
        Column(Modifier.align(Alignment.TopStart).padding(9.dp)) {
            Text("ROOF + SIDE NETS", color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp)
            Text("NO WICKETKEEPER", color = Color(0xFFB8D5C5), fontSize = 8.sp)
        }
        Column(Modifier.align(Alignment.TopEnd).padding(9.dp), horizontalAlignment = Alignment.End) {
            Text("BOWLER: ${bowler.uppercase()}", color = netLime, fontWeight = FontWeight.Bold, fontSize = 8.sp)
            fielders.forEach { Text(it.uppercase(), color = Color.White, fontSize = 7.sp) }
        }
        Text(playerName.uppercase(), color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 13.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xCC123D59)).padding(horizontal = 8.dp, vertical = 3.dp))
        if (celebration.isNotBlank()) {
            Text(celebration, color = Color(0xFFFFE36D), fontWeight = FontWeight.Black, fontSize = 29.sp,
                modifier = Modifier.align(Alignment.Center).size(116.dp).clip(CircleShape).background(Color(0xCC102B39)).padding(12.dp))
        }
        Text("हल्का नीचे खींचें = गत्ता पीछे", color = Color.White, fontSize = 8.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(7.dp).background(Color(0x99000000), RoundedCornerShape(5.dp)).padding(5.dp))
    }
}
