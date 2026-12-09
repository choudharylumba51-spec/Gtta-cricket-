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
        shot.uppercase() == "PULL" -> when (roll) {
            in 0..9 -> -1
            in 10..29 -> 1
            in 30..54 -> 2
            in 55..77 -> 3
            in 78..93 -> 4
            else -> 6
        }
        shot.uppercase() == "CUT" -> when (roll) {
            in 0..11 -> -1
            in 12..34 -> 0
            in 35..62 -> 1
            in 63..81 -> 2
            in 82..95 -> 4
            else -> 6
        }
        shot.uppercase() == "DRIVE" -> when (roll) {
            in 0..9 -> -1
            in 10..27 -> 0
            in 28..54 -> 1
            in 55..71 -> 2
            in 72..89 -> 4
            else -> 6
        }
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
