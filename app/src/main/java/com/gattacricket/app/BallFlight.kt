package com.gattacricket.app

import kotlin.math.sin

data class BallFlightPoint(val x: Float, val y: Float)

/**
 * Normalized ball position for the room animation.
 * Coordinates are fractions of the playing-area width and height.
 */
fun ballFlightPoint(progress: Float, outcome: Int): BallFlightPoint {
    val p = progress.coerceIn(0f, 1f)
    val endX = when (outcome) {
        1 -> .42f
        2 -> .62f
        3 -> .28f
        4 -> .18f
        6 -> .72f
        -1 -> .50f
        else -> .50f
    }
    val endY = when (outcome) {
        6 -> .09f
        4 -> .18f
        3 -> .29f
        2 -> .34f
        1 -> .39f
        -1 -> .27f
        else -> .43f
    }
    val arc = when (outcome) {
        6 -> .25f
        4 -> .13f
        3 -> .09f
        2 -> .06f
        -1 -> .04f
        else -> .025f
    }
    val x = .50f + (endX - .50f) * p
    val y = .70f + (endY - .70f) * p - arc * sin(Math.PI.toFloat() * p)
    return BallFlightPoint(x, y)
}
