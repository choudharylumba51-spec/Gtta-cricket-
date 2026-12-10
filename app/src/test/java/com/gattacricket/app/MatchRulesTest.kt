package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchRulesTest {
    @Test fun everyInningsUsesTenWickets() {
        assertEquals(10, MAX_WICKETS_PER_INNINGS)
    }

    @Test fun targetIsOneMoreThanFirstInnings() {
        assertEquals(101, matchTarget(100))
    }

    @Test fun battingFirstWinsWhenChaserFallsShort() {
        assertEquals("won", matchResult(true, 100, 99))
    }

    @Test fun equalScoresAreAProperTieWhenBattingFirst() {
        assertEquals("tied", matchResult(true, 100, 100))
    }

    @Test fun battingFirstLosesWhenChaserReachesTarget() {
        assertEquals("lost", matchResult(true, 100, 101))
    }

    @Test fun chasingWinsAtTarget() {
        assertEquals("won", matchResult(false, 100, 101))
    }

    @Test fun equalScoresAreAProperTieWhenChasing() {
        assertEquals("tied", matchResult(false, 100, 100))
    }

    @Test fun chasingLosesWhenBelowFirstInningsScore() {
        assertEquals("lost", matchResult(false, 100, 99))
    }

    @Test fun userBattingInningsFollowsTossChoice() {
        val first = InningsScore(45, 1, 6)
        val second = InningsScore(46, 0, 5)
        assertEquals(first, userBattingInnings(true, first, second))
        assertEquals(second, userBattingInnings(false, first, second))
    }

    @Test fun matchFormatsMapToWorkerIds() {
        assertEquals("match-1-over", matchFormatId("1 OVER"))
        assertEquals("match-5-over", matchFormatId("5 OVERS"))
        assertEquals("match-test", matchFormatId("TEST"))
    }

    @Test fun overNotationUsesSixBallOvers() {
        assertEquals("0.0", cricketOvers(0))
        assertEquals("0.5", cricketOvers(5))
        assertEquals("1.0", cricketOvers(6))
        assertEquals("2.3", cricketOvers(15))
    }

    @Test(expected = IllegalArgumentException::class)
    fun overNotationRejectsNegativeBalls() {
        cricketOvers(-1)
    }

    @Test fun fieldingLineupHasOneRotatingBowlerAndThreeDistinctFielders() {
        val roster = listOf("Kanvraj", "Hitesh", "Ramesh", "Junja", "Jeetu", "Manish")
        val first = selectFieldingLineup(roster, "Kanvraj", 0)
        val nextBall = selectFieldingLineup(roster, "Kanvraj", 1)
        val nextOverPair = selectFieldingLineup(roster, "Kanvraj", 2)
        assertEquals(first.bowler, nextBall.bowler)
        assertEquals(3, first.fielders.size)
        assertEquals(3, first.fielders.distinct().size)
        assertEquals(false, first.fielders.contains("Kanvraj"))
        assertEquals(false, first.fielders.contains(first.bowler))
        assertEquals(false, first.bowler == nextOverPair.bowler)
    }

    @Test(expected = IllegalArgumentException::class)
    fun fieldingLineupRejectsNegativeBallCount() {
        selectFieldingLineup(listOf("A", "B", "C", "D", "E"), "A", -1)
    }

    @Test fun runRateUsesSixBallOverBasis() {
        assertEquals("0.0", cricketRunRate(0, 0))
        assertEquals("6.0", cricketRunRate(6, 6))
        assertEquals("9.0", cricketRunRate(9, 6))
        assertEquals("7.5", cricketRunRate(15, 12))
    }

    @Test(expected = IllegalArgumentException::class)
    fun runRateRejectsNegativeRuns() {
        cricketRunRate(-1, 6)
    }
}
