package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchRulesTest {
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
