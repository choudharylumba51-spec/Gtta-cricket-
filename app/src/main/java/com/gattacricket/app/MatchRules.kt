package com.gattacricket.app

data class InningsScore(val runs: Int, val wickets: Int, val balls: Int)

fun matchTarget(firstInningsRuns: Int): Int = firstInningsRuns + 1

fun matchResult(userBatsFirst: Boolean, firstInningsRuns: Int, secondInningsRuns: Int): String {
    val target = matchTarget(firstInningsRuns)
    val tied = secondInningsRuns == firstInningsRuns
    if (tied) return "tied"
    val userWon = if (userBatsFirst) secondInningsRuns < firstInningsRuns else secondInningsRuns > firstInningsRuns
    return if (userWon) "won" else "lost"
}

fun userBattingInnings(userBatsFirst: Boolean, first: InningsScore, second: InningsScore): InningsScore =
    if (userBatsFirst) first else second

fun matchFormatId(format: String): String = when (format) {
    "5 OVERS" -> "match-5-over"
    "TEST" -> "match-test"
    else -> "match-1-over"
}

fun cricketOvers(balls: Int): String {
    require(balls >= 0) { "balls cannot be negative" }
    return "${balls / 6}.${balls % 6}"
}
