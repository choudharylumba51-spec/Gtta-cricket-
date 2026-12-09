package com.gattacricket.app

import kotlin.math.abs

data class FielderMotion(
    val x: Float,
    val y: Float,
    val lean: Float,
    val dive: Float,
    val catchReach: Float
)

enum class FieldingAction { IDLE, CHASE, STOP, DIVE, CATCH, BOUNDARY_CHASE }

private val fielderHome = listOf(
    .22f to .43f,
    .78f to .43f,
    .50f to .53f
)

/** Pick the closest of the three fielders to the projected ball path. */
fun primaryFielderIndex(outcome: Int, shot: String): Int {
    val end = ballFlightPoint(.72f, outcome, shot)
    return fielderHome.indices.minBy { index ->
        val home = fielderHome[index]
        abs(home.first - end.x) + abs(home.second - end.y) * .8f
    }
}

/** The primary fielder commits; the other two move a little as backup. */
fun fieldingAction(outcome: Int, index: Int, primaryIndex: Int): FieldingAction {
    require(index in 0..2 && primaryIndex in 0..2)
    if (index != primaryIndex) return if (outcome == 4 || outcome == 6) FieldingAction.BOUNDARY_CHASE else FieldingAction.CHASE
    return when (outcome) {
        -1 -> FieldingAction.CATCH
        0 -> FieldingAction.STOP
        1, 2, 3 -> FieldingAction.DIVE
        4, 6 -> FieldingAction.BOUNDARY_CHASE
        else -> FieldingAction.CHASE
    }
}

/**
 * Smooth normalized movement for a fielder. progress 0 is the home position,
 * progress 1 reaches the interception point or the boundary chase limit.
 */
fun fielderMotion(
    index: Int,
    outcome: Int,
    shot: String,
    progress: Float,
    primaryIndex: Int
): FielderMotion {
    require(index in 0..2 && primaryIndex in 0..2)
    val p = progress.coerceIn(0f, 1f)
    val home = fielderHome[index]
    val ball = ballFlightPoint(if (outcome == -1) .62f else .78f, outcome, shot)
    val action = fieldingAction(outcome, index, primaryIndex)
    val targetX = when (action) {
        FieldingAction.BOUNDARY_CHASE -> (ball.x + if (ball.x < .5f) -.08f else .08f).coerceIn(.06f, .94f)
        FieldingAction.CHASE -> home.first + (ball.x - home.first) * .38f
        else -> ball.x
    }
    val targetY = when (action) {
        FieldingAction.CATCH -> (ball.y - .055f).coerceIn(.18f, .48f)
        FieldingAction.DIVE -> ball.y
        FieldingAction.STOP -> ball.y
        FieldingAction.BOUNDARY_CHASE -> (home.second + (ball.y - home.second) * .72f).coerceIn(.20f, .62f)
        FieldingAction.CHASE -> home.second + (ball.y - home.second) * .38f
        FieldingAction.IDLE -> home.second
    }
    val eased = p * p * (3f - 2f * p)
    val dive = if (action == FieldingAction.DIVE) (p * 1.8f).coerceIn(0f, 1f) else 0f
    val catch = if (action == FieldingAction.CATCH) (p * 1.7f).coerceIn(0f, 1f) else 0f
    val lean = when (action) {
        FieldingAction.DIVE -> if (ball.x < home.first) -1f else 1f
        FieldingAction.BOUNDARY_CHASE, FieldingAction.CHASE -> if (ball.x < home.first) -.45f else .45f
        else -> 0f
    } * eased
    return FielderMotion(
        x = home.first + (targetX - home.first) * eased,
        y = home.second + (targetY - home.second) * eased - dive * .025f,
        lean = lean,
        dive = dive,
        catchReach = catch
    )
}
