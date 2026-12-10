package com.gattacricket.app

import androidx.compose.animation.core.animateFloat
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
import com.google.android.filament.MaterialInstance
import io.github.sceneview.Scene
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.node.CubeNode
import io.github.sceneview.node.SphereNode
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Size
import kotlin.math.cos
import kotlin.math.sin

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
    val maxWickets = MAX_WICKETS_PER_INNINGS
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
                celebration = when (outcome) {
                    4 -> "FOUR!"; 6 -> "SIX!"
                    1 -> "1 RUN"; 2 -> "2 RUNS"; 3 -> "3 RUNS"
                    else -> if (outcome > 0) "$outcome RUNS" else "DOT BALL"
                }
                message = when (outcome) {
                    4 -> "चौका! शानदार शॉट — गेंद बाउंड्री पार!"
                    6 -> "छक्का! गेंद सीधे स्टैंड्स में — कमाल का शॉट!"
                    3 -> "तीन रन पूरे — तेज़ दौड़ और बेहतरीन तालमेल!"
                    2 -> "दो रन पूरे — बल्लेबाज़ों ने अच्छी दौड़ लगाई!"
                    1 -> "एक रन लिया — स्ट्राइक बदल गई।"
                    0 -> "डॉट बॉल — फील्डर ने रन रोक दिया।"
                    else -> "$outcome रन मिले।"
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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            BroadcastPlayerPoster(
                title = if (mode == "bowling") "BOWLER" else "BATTER",
                name = playerName,
                accent = netLime,
                modifier = Modifier.weight(1f)
            )
            BroadcastPlayerPoster(
                title = if (mode == "bowling") "BOT BATTER" else "BOWLER",
                name = bowler,
                accent = Color(0xFF69D7E8),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(5.dp))
        Cricket3DGroundScene(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            ballProgress = animatedBall,
            deliveryProgress = animatedDelivery,
            swingProgress = animatedSwing
        )
        Spacer(Modifier.height(4.dp))
        LiveBroadcastTicker(
            text = message,
            score = "$score/$wickets",
            over = "$overText OV",
            accent = if (celebration == "FOUR!" || celebration == "SIX!") Color(0xFFFFD166) else netLime
        )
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


/**
 * Stadium-only environment: a near-half cricket ground viewed from a low,
 * broadcast-style angle. Player placement and gameplay are intentionally
 * kept separate for the next development stage.
 */
@Composable
private fun Cricket3DGroundScene(modifier: Modifier = Modifier, ballProgress: Float, deliveryProgress: Float, swingProgress: Float) {
    val engine = rememberEngine()
    val materialLoader = rememberMaterialLoader(engine)
    val grass = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFF238448)) }
    val stripe = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFF399B58)) }
    val pitch = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFFC9B58D)) }
    val white = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFFF5EBD3)) }
    val dark = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFF26343A)) }
    val skin = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFFB87951)) }
    val blue = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFF28A8D1)) }
    val red = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFFE65B4F)) }
    val gold = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFFE6B93D)) }
    val crowd = remember(materialLoader) {
        listOf(Color(0xFFFFD166), Color(0xFFE7EEF0), Color(0xFF8BD3DD), Color(0xFFE58C8C), Color(0xFFB8E986), Color(0xFFD4B5F5))
            .map { materialLoader.createColorInstance(it) }
    }
    val ballMat = remember(materialLoader) { materialLoader.createColorInstance(Color(0xFFE84A42)) }
    val ball = remember(engine, ballMat) { SphereNode(engine, radius = 0.14f, materialInstance = ballMat) }
    val fielderSpots = listOf(-7.2f to -3f, 7.2f to -3f, -8f to 2f, 8f to 2f, -4.5f to -6f, 4.5f to -6f)
    val fielderParts = remember { mutableListOf<List<CubeNode>>() }
    val batterParts = remember { mutableListOf<CubeNode>() }
    val bowlerParts = remember { mutableListOf<CubeNode>() }
    val bat = remember(engine, gold) { CubeNode(engine, size = Size(.16f, 1.35f, .18f), materialInstance = gold) }
    val camera = rememberCameraNode(engine) {
        position = Position(0f, 18f, 25f)
        lookAt(Position(0f, 0f, 0f))
        focalLength = 14.0
    }
    val nodes = rememberNodes {
        fun cube(x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, mat: MaterialInstance): CubeNode {
            val node = CubeNode(engine, size = Size(sx, sy, sz), materialInstance = mat).apply { position = Position(x, y, z) }
            add(node)
            return node
        }
        fun sphere(x: Float, y: Float, z: Float, r: Float, mat: MaterialInstance) {
            add(SphereNode(engine, radius = r, materialInstance = mat).apply { position = Position(x, y, z) })
        }
        fun player(x: Float, z: Float, jersey: MaterialInstance, bat: Boolean = false): List<CubeNode> {
            cube(x, 1.20f, z, .68f, .95f, .40f, jersey)
            sphere(x, 1.92f, z, .24f, skin)
            sphere(x, 2.12f, z, .25f, dark)
            val leftArm = cube(x - .43f, 1.22f, z, .19f, .78f, .20f, jersey)
            val rightArm = cube(x + .43f, 1.22f, z, .19f, .78f, .20f, jersey)
            val leftLeg = cube(x - .19f, .43f, z, .22f, .82f, .24f, dark)
            val rightLeg = cube(x + .19f, .43f, z, .22f, .82f, .24f, dark)
            cube(x - .19f, .08f, z + .06f, .30f, .16f, .42f, white)
            cube(x + .19f, .08f, z + .06f, .30f, .16f, .42f, white)
            return listOf(leftArm, rightArm, leftLeg, rightLeg)
        }
        cube(0f, -.20f, 0f, 23f, .35f, 18f, grass)
        for (row in 0..7) cube(0f, -.015f, -7.2f + row * 2f, 22.2f, .025f, .72f, stripe)
        for (i in 0 until 40) {
            val a = i * 2.0 * Math.PI / 40.0
            sphere((10.2 * cos(a)).toFloat(), .02f, (7.7 * sin(a)).toFloat(), .075f, white)
        }
        cube(0f, .015f, 0f, 3f, .08f, 10f, pitch)
        for (z in listOf(-3.8f, 3.8f)) {
            cube(0f, .08f, z, 2.4f, .035f, .10f, white)
            for (x in listOf(-.16f, 0f, .16f)) cube(x, .48f, z, .075f, .88f, .075f, white)
            cube(0f, .94f, z, .48f, .06f, .09f, gold)
        }
        for (tier in 0..3) cube(0f, .55f + tier * .72f, -9f, 22f, .62f, 1.15f, if (tier % 2 == 0) dark else blue)
        for (row in 0..3) for (col in 0 until 25) {
            val x = -10.2f + col * .85f
            val z = -8.25f + row * .50f
            sphere(x, 1.20f + row * .72f, z, .13f, crowd[(row * 25 + col) % crowd.size])
        }
        cube(-11.2f, 1.35f, 0f, 1.1f, 2.5f, 14f, dark)
        cube(11.2f, 1.35f, 0f, 1.1f, 2.5f, 14f, dark)
        for (x in listOf(-11f, 11f)) for (z in listOf(-7.2f, 7.2f)) {
            cube(x, 4.2f, z, .18f, 8f, .18f, white)
            cube(x, 8.25f, z, 1.2f, .22f, .48f, gold)
        }
        batterParts.clear(); batterParts.addAll(player(-.65f, 3f, blue, true))
        bat.position = Position(-.08f, 1.03f, 3.15f)
        add(bat)
        bowlerParts.clear(); bowlerParts.addAll(player(.55f, -3.2f, red))
        fielderParts.clear()
        fielderSpots.forEachIndexed { i, p -> fielderParts.add(player(p.first, p.second, if (i % 2 == 0) gold else blue)) }
        add(ball)
    }
    LaunchedEffect(ballProgress, deliveryProgress, swingProgress) {
        val swing = swingProgress.coerceIn(0f, 1f)
        val delivery = deliveryProgress.coerceIn(0f, 1f)
        val batAngle = if (swing < 0.35f) 55f * (swing / 0.35f) else 55f - 130f * ((swing - 0.35f) / 0.65f)
        bat.rotation = Rotation(z = batAngle)
        // Batter braces, lifts the bat, then rotates both arms and steps through the shot.
        batterParts[0].rotation = Rotation(x = -24f * swing, z = 18f * swing)
        batterParts[1].rotation = Rotation(x = -32f * swing, z = -22f * swing)
        batterParts[2].rotation = Rotation(x = 16f * swing)
        batterParts[3].rotation = Rotation(x = -28f * swing)
        // Bowler's front arm rises during the approach and releases as the delivery reaches the crease.
        bowlerParts[0].rotation = Rotation(x = -78f * delivery, z = 12f * delivery)
        bowlerParts[1].rotation = Rotation(x = 42f * delivery, z = -10f * delivery)
        bowlerParts[2].rotation = Rotation(x = -24f * delivery)
        bowlerParts[3].rotation = Rotation(x = 30f * delivery)
        // Fielders take short steps and raise both arms into a catching pose as the ball travels.
        val runCycle = sin((ballProgress * 6.0 + 0.4)).toFloat()
        fielderParts.forEachIndexed { index, parts ->
            val reach = (ballProgress * (1.15f + (index % 3) * 0.08f)).coerceIn(0f, 1f)
            parts[0].rotation = Rotation(x = -52f * reach, z = 14f * reach)
            parts[1].rotation = Rotation(x = -52f * reach, z = -14f * reach)
            parts[2].rotation = Rotation(x = 18f * runCycle)
            parts[3].rotation = Rotation(x = -18f * runCycle)
        }
        ball.position = when {
            deliveryProgress > 0f -> Position(0f, .32f, -5.2f + deliveryProgress * 7f)
            ballProgress > 0f -> Position(.25f + ballProgress * 1.4f, .32f + ballProgress * 1.8f, 1.8f - ballProgress * 9f)
            else -> Position(0f, .32f, -5.2f)
        }
    }
    Box(modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Color(0xFF78918B), RoundedCornerShape(18.dp))) {
        Scene(modifier = Modifier.fillMaxSize(), engine = engine, materialLoader = materialLoader, cameraNode = camera, childNodes = nodes)
        Text("LIVE 3D CRICKET STADIUM", color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp).clip(RoundedCornerShape(5.dp))
                .background(Color(0xAA0B241C)).padding(horizontal = 8.dp, vertical = 4.dp))
        Text("3D OUTFIELD  •  PITCH  •  PLAYERS  •  CROWD", color = Color.White, fontSize = 7.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp).clip(RoundedCornerShape(5.dp))
                .background(Color(0xAA0B241C)).padding(horizontal = 7.dp, vertical = 4.dp))
    }
}

@Composable
private fun StadiumGroundScene(modifier: Modifier = Modifier) {
    val crowdMotion = androidx.compose.animation.core.rememberInfiniteTransition(label = "crowdMotion")
    val crowdWave by crowdMotion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 2600,
                easing = androidx.compose.animation.core.LinearEasing
            )
        ),
        label = "spectatorWave"
    )
    val crowd = remember {
        List(520) { i ->
            val row = i / 65
            val col = i % 65
            Triple(col / 64f, row / 7f, ((i * 37) % 11) / 10f)
        }
    }
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Color(0xFF78918B), RoundedCornerShape(18.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Night-sky and floodlit stadium backdrop.
            drawRect(Color(0xFF142A32))
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF253E48), Color(0xFF101E27))
                ),
                topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(w, h * .43f)
            )
            // Curved grandstand tiers, wrapping around the visible far side.
            val stand = Path().apply {
                moveTo(-w * .08f, h * .04f)
                cubicTo(w * .16f, -h * .06f, w * .84f, -h * .06f, w * 1.08f, h * .04f)
                lineTo(w * 1.02f, h * .43f)
                cubicTo(w * .78f, h * .30f, w * .22f, h * .30f, -w * .02f, h * .43f)
                close()
            }
            drawPath(stand, Color(0xFF53616A))
            for (tier in 0..4) {
                val y = h * (.10f + tier * .065f)
                drawArc(
                    color = if (tier % 2 == 0) Color(0xFF7A8588) else Color(0xFF35474F),
                    startAngle = 8f,
                    sweepAngle = 164f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(-w * .10f, y - h * .13f),
                    size = androidx.compose.ui.geometry.Size(w * 1.20f, h * .58f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = h * .018f)
                )
            }
            // Hundreds of small spectators; subtle alternating brightness creates
            // a gentle, non-distracting crowd shimmer.
            crowd.forEachIndexed { i, dot ->
                val x = w * (.035f + dot.first * .93f)
                val y = h * (.055f + dot.second * .275f)
                val pulse = ((crowdWave * 2.0f + dot.third + (i % 5) * .13f) % 1f)
                val alpha = .48f + pulse * .42f
                val color = when (i % 6) {
                    0 -> Color(0xFFFFD166)
                    1 -> Color(0xFFE7EEF0)
                    2 -> Color(0xFF8BD3DD)
                    3 -> Color(0xFFE58C8C)
                    4 -> Color(0xFFB8E986)
                    else -> Color(0xFFD4B5F5)
                }
                drawCircle(color.copy(alpha = alpha), radius = w * .0028f, center = androidx.compose.ui.geometry.Offset(x, y))
                if (pulse > .78f) {
                    drawLine(
                        color.copy(alpha = .35f),
                        androidx.compose.ui.geometry.Offset(x, y + h * .004f),
                        androidx.compose.ui.geometry.Offset(x + (if (i % 2 == 0) 1 else -1) * w * .003f, y - h * .003f),
                        strokeWidth = w * .0015f
                    )
                }
            }
            // Stadium roof rim and lighting towers.
            drawArc(
                Color(0xFFB7C4C1),
                8f, 164f, false,
                androidx.compose.ui.geometry.Offset(-w * .08f, -h * .16f),
                androidx.compose.ui.geometry.Size(w * 1.16f, h * .62f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = h * .018f)
            )
            for (x in listOf(.08f, .92f)) {
                drawLine(Color(0xFF9BAEAE), androidx.compose.ui.geometry.Offset(w * x, h * .08f), androidx.compose.ui.geometry.Offset(w * x, h * .34f), w * .008f)
                drawRoundRect(Color(0xFFEAF5E4), androidx.compose.ui.geometry.Offset(w * (x - .035f), h * .065f), androidx.compose.ui.geometry.Size(w * .07f, h * .018f), androidx.compose.ui.geometry.CornerRadius(5f))
                for (lamp in 0..4) {
                    drawCircle(Color(0xFFFFF4C7).copy(alpha = .8f), w * .004f, androidx.compose.ui.geometry.Offset(w * (x - .026f + lamp * .013f), h * .074f))
                }
            }
            // Far boundary wall and advertising boards.
            drawRect(Color(0xFF263E36), androidx.compose.ui.geometry.Offset(0f, h * .34f), androidx.compose.ui.geometry.Size(w, h * .065f))
            for (i in 0..9) {
                val x = w * (i / 10f)
                drawRoundRect(
                    if (i % 2 == 0) Color(0xFFDAE5D8) else Color(0xFFB9D77A),
                    androidx.compose.ui.geometry.Offset(x + w * .008f, h * .355f),
                    androidx.compose.ui.geometry.Size(w * .085f, h * .027f),
                    androidx.compose.ui.geometry.CornerRadius(3f)
                )
            }
            // The playable portion: intentionally a little less than half of a
            // full oval, with a clear curved boundary and broad green outfield.
            val field = Path().apply {
                moveTo(0f, h * .39f)
                cubicTo(w * .20f, h * .34f, w * .80f, h * .34f, w, h * .39f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                field,
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF3D9852), Color(0xFF17663C), Color(0xFF104B32))
                )
            )
            // Mowing stripes for a realistic maintained outfield.
            for (i in 0..8) {
                val y = h * (.43f + i * .07f)
                drawLine(
                    Color(0xFFB3E18A).copy(alpha = if (i % 2 == 0) .12f else .055f),
                    androidx.compose.ui.geometry.Offset(0f, y),
                    androidx.compose.ui.geometry.Offset(w, y + h * .018f),
                    strokeWidth = h * .045f
                )
            }
            // Boundary rope / painted arc.
            drawArc(
                Color(0xFFE8E9D2),
                0f, 180f, false,
                androidx.compose.ui.geometry.Offset(-w * .08f, h * .29f),
                androidx.compose.ui.geometry.Size(w * 1.16f, h * 1.10f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = h * .009f)
            )
            drawArc(
                Color(0xFFB8D99A).copy(alpha = .65f),
                0f, 180f, false,
                androidx.compose.ui.geometry.Offset(-w * .075f, h * .30f),
                androidx.compose.ui.geometry.Size(w * 1.15f, h * 1.08f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = h * .003f)
            )
            // Central rectangular cricket strip, with crease markings and stumps.
            val pitch = Path().apply {
                moveTo(w * .455f, h * .48f)
                lineTo(w * .545f, h * .48f)
                lineTo(w * .625f, h * .94f)
                lineTo(w * .375f, h * .94f)
                close()
            }
            drawPath(pitch, Color(0xFFC8B58A))
            drawLine(Color(0xFFE9D8B6), androidx.compose.ui.geometry.Offset(w * .455f, h * .49f), androidx.compose.ui.geometry.Offset(w * .375f, h * .93f), w * .003f)
            drawLine(Color(0xFFE9D8B6), androidx.compose.ui.geometry.Offset(w * .545f, h * .49f), androidx.compose.ui.geometry.Offset(w * .625f, h * .93f), w * .003f)
            for (lineY in listOf(.55f, .88f)) {
                val half = if (lineY < .6f) .045f else .115f
                drawLine(Color.White, androidx.compose.ui.geometry.Offset(w * (.5f - half), h * lineY), androidx.compose.ui.geometry.Offset(w * (.5f + half), h * lineY), w * .004f)
            }
            // Stumps at both ends of the strip.
            for (y in listOf(.535f, .865f)) {
                for (i in -1..1) {
                    drawLine(Color(0xFFFFF0D1), androidx.compose.ui.geometry.Offset(w * (.5f + i * .009f), h * y), androidx.compose.ui.geometry.Offset(w * (.5f + i * .009f), h * (y - .035f)), w * .003f)
                }
            }
            // Soft center circle and subtle field markings.
            drawCircle(Color.White.copy(alpha = .12f), radius = w * .105f, center = androidx.compose.ui.geometry.Offset(w * .5f, h * .66f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = h * .003f))
        }
        Text(
            "CRICKET STADIUM",
            color = Color.White.copy(alpha = .85f),
            fontWeight = FontWeight.Black,
            fontSize = 9.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
        )
        Text(
            "GREEN OUTFIELD  •  BOUNDARY  •  CENTRAL PITCH",
            color = Color.White,
            fontSize = 7.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0x990B241C))
                .padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}


@Composable
private fun BroadcastPlayerPoster(title: String, name: String, accent: Color, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1B3540))
            .border(1.dp, accent.copy(alpha = .55f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(30.dp).clip(CircleShape).background(accent.copy(alpha = .18f))
                .border(1.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(name.trim().take(1).uppercase(), color = accent, fontWeight = FontWeight.Black, fontSize = 15.sp)
        }
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = accent, fontSize = 7.sp, fontWeight = FontWeight.Black)
            Text(name.uppercase(), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun LiveBroadcastTicker(text: String, score: String, over: String, accent: Color) {
    Row(
        Modifier.fillMaxWidth().height(29.dp).clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF102832))
            .border(1.dp, Color(0xFF35545D), RoundedCornerShape(6.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.fillMaxHeight().background(accent).padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("LIVE", color = Color(0xFF0B1B20), fontWeight = FontWeight.Black, fontSize = 8.sp)
        }
        Text("$score  ·  $over", color = Color.White, fontWeight = FontWeight.Black, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 7.dp))
        Box(Modifier.width(1.dp).height(15.dp).background(Color(0xFF45636A)))
        Text(text, color = Color(0xFFE4EFF0), fontSize = 8.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(horizontal = 7.dp))
    }
}
