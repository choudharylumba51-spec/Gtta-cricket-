package com.gattacricket.app

const val MAX_WICKETS_PER_INNINGS = 10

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

data class FieldingLineup(val bowler: String, val fielders: List<String>)

fun selectFieldingLineup(roster: List<String>, playerName: String, balls: Int): FieldingLineup {
    require(balls >= 0) { "balls cannot be negative" }
    val available = roster.filter { it != playerName }.distinct()
    require(available.size >= 4) { "at least four other players are required" }
    val bowler = available[(balls / 2) % available.size]
    return FieldingLineup(bowler, available.filter { it != bowler }.take(3))
}

fun cricketRunRate(runs: Int, balls: Int): String {
    require(runs >= 0) { "runs cannot be negative" }
    require(balls >= 0) { "balls cannot be negative" }
    if (balls == 0) return "0.0"
    return String.format(java.util.Locale.US, "%.1f", runs * 6.0 / balls)
}
