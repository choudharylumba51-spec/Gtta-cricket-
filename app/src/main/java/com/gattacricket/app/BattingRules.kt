package com.gattacricket.app

/**
 * Pure batting-shot resolver used by the game and unit tests.
 * pull is the player's backward pull gesture in the range 0f..1f.
 * roll is a deterministic 0..99 random sample supplied by the caller.
 */
fun resolveBattingShot(shot: String, pull: Float, roll: Int): Int {
    require(roll in 0..99) { "roll must be between 0 and 99" }
    val strength = pull.coerceIn(0f, 1f)
    return when {
        shot.uppercase() == "DEFEND" -> if (roll < 78) 0 else 1
        strength > .68f && roll < 18 -> -1
        shot.uppercase() == "CUT" && strength > .25f -> if (roll < 55) 4 else 2
        shot.uppercase() == "PULL" && strength > .35f -> if (roll < 38) 6 else 3
        shot.uppercase() == "DRIVE" && strength > .45f -> if (roll < 45) 4 else 2
        else -> when (roll) {
            in 0..15 -> 0
            in 16..48 -> 1
            in 49..65 -> 2
            in 66..77 -> 3
            in 78..91 -> 4
            else -> 6
        }
    }
}
