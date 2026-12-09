package com.gattacricket.app

/**
 * Resolves one bot-batting delivery for the user's selected bowling style.
 * roll must be in 0..99 so the rules stay deterministic and unit-testable.
 * A return value of -1 means wicket; other values are runs.
 */
fun resolveBowlingDelivery(style: String, roll: Int): Int {
    require(roll in 0..99) { "roll must be between 0 and 99" }

    val normalized = style.uppercase()
    return when (normalized) {
        "YORKER" -> when (roll) {
            in 0..29 -> -1
            in 30..51 -> 0
            in 52..77 -> 1
            in 78..89 -> 2
            in 90..96 -> 4
            else -> 6
        }
        "SWING" -> when (roll) {
            in 0..24 -> -1
            in 25..43 -> 0
            in 44..70 -> 1
            in 71..83 -> 2
            in 84..95 -> 4
            else -> 6
        }
        "BOUNCER" -> when (roll) {
            in 0..19 -> -1
            in 20..36 -> 0
            in 37..58 -> 1
            in 59..73 -> 2
            in 74..91 -> 4
            else -> 6
        }
        else -> when (roll) { // PACE and unknown styles use the balanced pace profile.
            in 0..17 -> -1
            in 18..34 -> 0
            in 35..62 -> 1
            in 63..77 -> 2
            in 78..94 -> 4
            else -> 6
        }
    }
}
