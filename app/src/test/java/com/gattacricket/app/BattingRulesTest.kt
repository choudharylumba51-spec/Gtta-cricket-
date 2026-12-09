package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BattingRulesTest {
    @Test fun defendMostlyBlocksAndCanNudgeOne() {
        assertEquals(0, resolveBattingShot("DEFEND", 0f, 77))
        assertEquals(1, resolveBattingShot("DEFEND", 0f, 78))
    }

    @Test fun pulledCutAndDriveUseTheirOwnOutcomeBands() {
        assertEquals(4, resolveBattingShot("CUT", .5f, 54))
        assertEquals(2, resolveBattingShot("CUT", .5f, 55))
        assertEquals(6, resolveBattingShot("PULL", .5f, 37))
        assertEquals(3, resolveBattingShot("PULL", .5f, 38))
        assertEquals(4, resolveBattingShot("DRIVE", .6f, 44))
        assertEquals(2, resolveBattingShot("DRIVE", .6f, 45))
    }

    @Test fun excessivePullCanRiskWicket() {
        assertEquals(-1, resolveBattingShot("DRIVE", .8f, 17))
        assertEquals(4, resolveBattingShot("DRIVE", .8f, 18))
    }

    @Test fun fallbackOutcomesCoverCricketScoring() {
        assertEquals(0, resolveBattingShot("UNKNOWN", 0f, 15))
        assertEquals(1, resolveBattingShot("UNKNOWN", 0f, 16))
        assertEquals(2, resolveBattingShot("UNKNOWN", 0f, 49))
        assertEquals(3, resolveBattingShot("UNKNOWN", 0f, 66))
        assertEquals(4, resolveBattingShot("UNKNOWN", 0f, 78))
        assertEquals(6, resolveBattingShot("UNKNOWN", 0f, 92))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidRoll() {
        resolveBattingShot("DRIVE", .5f, 100)
    }
    @Test fun eachShotHasDistinctLowPowerProfile() {
        assertEquals(1, resolveBattingShot("DRIVE", 0f, 40))
        assertEquals(2, resolveBattingShot("CUT", 0f, 70))
        assertEquals(3, resolveBattingShot("PULL", 0f, 70))
    }

    @Test fun lowPowerPullCanStillBeCaught() {
        assertEquals(-1, resolveBattingShot("PULL", 0f, 5))
    }

}
