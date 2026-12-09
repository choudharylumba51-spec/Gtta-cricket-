package com.gattacricket.app

import kotlin.math.sin

data class BallFlightPoint(
    val x: Float,
    val y: Float,
    val scale: Float
)

/**
 * Lightweight 2D cricket-ball flight model for the behind-the-batter camera.
 * Coordinates are normalized to the playing-area size (0..1).
 * Boundary shots travel in the air; grounded shots have a short flight followed
 * by a rolling phase. Shot selection changes the launch direction and pull adds
 * a small amount of loft.
 */
fun ballFlightPoint(
    progress: Float,
    outcome: Int,
    shot: String = "DRIVE",
    pull: Float = 0f
): BallFlightPoint {
    val p = progress.coerceIn(0f, 1f)
    val power = pull.coerceIn(0f, 1f)
    val style = shot.uppercase()

    val direction = when (style) {
        "CUT" -> -.20f
        "PULL" -> .22f
        "DEFEND" -> -.035f
        else -> -.08f
    }
    val endX = when (outcome) {
        6 -> (.70f + direction).coerceIn(.18f, .84f)
        4 -> (.28f + direction).coerceIn(.12f, .82f)
        3 -> (.34f + direction).coerceIn(.12f, .82f)
        2 -> (.62f + direction).coerceIn(.12f, .82f)
        1 -> (.43f + direction).coerceIn(.12f, .82f)
        -1 -> .50f
        else -> .50f
    }
    val xCurve = when (style) {
        "CUT" -> -.035f
        "PULL" -> .045f
        else -> .012f
    }
    val x = .50f + (endX - .50f) * p + xCurve * sin(Math.PI.toFloat() * p)

    val startY = .70f
    val y = when (outcome) {
        // A six clears the roof: a high, continuous parabolic flight.
        6 -> {
            val endY = .105f
            val loft = .285f + power * .045f
            startY + (endY - startY) * p - 4f * loft * p * (1f - p)
        }
        // A four lands early and then rolls along the front boundary line.
        4 -> {
            val landing = .36f
            if (p <= .34f) {
                val t = p / .34f
                startY + (landing - startY) * t - .085f * sin(Math.PI.toFloat() * t)
            } else {
                val t = (p - .34f) / .66f
                landing + (.205f - landing) * t + .012f * sin(Math.PI.toFloat() * t)
            }
        }
        // Running shots have a small hop, then roll out across the pitch.
        1, 2, 3, 0 -> {
            val landing = .465f
            val endY = when (outcome) { 3 -> .285f; 2 -> .345f; 1 -> .405f; else -> .475f }
            if (p <= .22f) {
                val t = p / .22f
                startY + (landing - startY) * t - .035f * sin(Math.PI.toFloat() * t)
            } else {
                val t = (p - .22f) / .78f
                landing + (endY - landing) * t + .009f * sin(Math.PI.toFloat() * t)
            }
        }
        // Catches and wickets lift the ball toward a fielder or the stumps.
        else -> {
            val endY = if (outcome < 0) .29f else .40f
            startY + (endY - startY) * p - .105f * sin(Math.PI.toFloat() * p)
        }
    }

    // Perspective: a ball near the batter appears larger than one near the net.
    val scale = (.52f + y * .92f).coerceIn(.55f, 1.25f)
    return BallFlightPoint(x.coerceIn(.08f, .92f), y.coerceIn(.04f, .82f), scale)
}

/**
 * Ball approaching the batter from the bowler's end before contact.
 * Progress is clamped so the animation remains stable at its endpoints.
 */
fun incomingBallPoint(progress: Float): BallFlightPoint {
    val p = progress.coerceIn(0f, 1f)
    val x = .50f + .018f * sin(Math.PI.toFloat() * p)
    val y = .36f + .34f * p
    val scale = .58f + .55f * p
    return BallFlightPoint(x, y, scale)
}
