package com.gattacricket.app

/**
 * Small deterministic AI layer. The random roll is injected so decisions can
 * be unit-tested; the game supplies a fresh roll for each decision.
 */
fun chooseBotDeliveryStyle(
    batterShot: String,
    batterRuns: Int,
    ballsFaced: Int,
    batterWickets: Int,
    roll: Int
): String {
    require(roll in 0..99)
    require(batterRuns >= 0 && ballsFaced >= 0 && batterWickets >= 0)
    val runRate = if (ballsFaced == 0) 0.0 else batterRuns * 6.0 / ballsFaced
    return when {
        batterShot.uppercase() == "PULL" && roll < 55 -> "BOUNCER"
        batterShot.uppercase() == "DRIVE" && roll < 48 -> "YORKER"
        runRate >= 9.0 && roll < 60 -> "YORKER"
        roll < 35 -> "SWING"
        roll < 68 -> "PACE"
        roll < 86 -> "SWING"
        else -> "BOUNCER"
    }
}

/** Applies the bot's chosen delivery to the player's selected batting shot. */
fun resolveBotBowlingOutcome(shot: String, pull: Float, delivery: String, roll: Int): Int {
    require(roll in 0..99)
    val base = resolveBattingShot(shot, pull, roll)
    return when (delivery.uppercase()) {
        "YORKER" -> when {
            shot.uppercase() == "DRIVE" && roll < 25 -> -1
            base == 6 -> 4
            else -> base
        }
        "BOUNCER" -> when {
            shot.uppercase() != "PULL" && roll < 18 -> -1
            shot.uppercase() == "PULL" && base == 6 -> 4
            else -> base
        }
        "SWING" -> if (shot.uppercase() != "DEFEND" && roll < 12) -1 else base
        else -> base
    }
}

/**
 * Bot chooses an intent based on chase pressure and balls remaining.
 * maxBalls may be Int.MAX_VALUE for a Test innings.
 */
fun chooseBotBattingIntent(
    botRuns: Int,
    ballsFaced: Int,
    target: Int,
    maxBalls: Int,
    roll: Int
): String {
    require(botRuns >= 0 && ballsFaced >= 0 && target >= 0 && maxBalls >= 0)
    require(roll in 0..99)
    val ballsLeft = if (maxBalls == Int.MAX_VALUE) Int.MAX_VALUE else (maxBalls - ballsFaced).coerceAtLeast(0)
    if (target > 0) {
        val runsNeeded = (target - botRuns).coerceAtLeast(0)
        val requiredRate = if (ballsLeft == 0 || ballsLeft == Int.MAX_VALUE) 0.0 else runsNeeded * 6.0 / ballsLeft
        if (runsNeeded > 0 && (requiredRate >= 9.0 || ballsLeft <= 2)) return "AGGRESSIVE"
        if (runsNeeded == 0 || (requiredRate < 4.0 && ballsLeft > 3)) return "DEFENSIVE"
    }
    if (ballsLeft <= 2) return "AGGRESSIVE"
    return when {
        roll < 18 -> "AGGRESSIVE"
        roll < 78 -> "BALANCED"
        else -> "DEFENSIVE"
    }
}

/** Changes the bot's risk appetite without making a delivery outcome certain. */
fun resolveBotBattingOutcome(style: String, intent: String, roll: Int): Int {
    require(roll in 0..99)
    val base = resolveBowlingDelivery(style, roll)
    return when (intent.uppercase()) {
        "AGGRESSIVE" -> when (base) {
            -1 -> -1
            0 -> if (roll >= 88) 4 else 1
            1 -> if (roll >= 72) 4 else 2
            2 -> if (roll >= 70) 6 else 2
            4 -> if (roll >= 82) 6 else 4
            else -> base
        }
        "DEFENSIVE" -> when (base) {
            6 -> 4
            4 -> if (roll < 50) 2 else 4
            2 -> 1
            else -> base
        }
        else -> base
    }
}
