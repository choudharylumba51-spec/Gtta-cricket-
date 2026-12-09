package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BotAITest {
    @Test fun botTargetsShotsWithDifferentDeliveryPlans() {
        assertEquals("BOUNCER", chooseBotDeliveryStyle("PULL", 0, 0, 0, 54))
        assertEquals("YORKER", chooseBotDeliveryStyle("DRIVE", 0, 0, 0, 47))
        assertEquals("YORKER", chooseBotDeliveryStyle("DEFEND", 18, 12, 0, 50))
    }

    @Test fun yorkerCanPunishDriveAndReduceBigHit() {
        assertEquals(-1, resolveBotBowlingOutcome("DRIVE", 0f, "YORKER", 0))
        assertEquals(4, resolveBotBowlingOutcome("DRIVE", 0f, "YORKER", 99))
    }

    @Test fun bouncerReducesPullSixToFour() {
        assertEquals(4, resolveBotBowlingOutcome("PULL", 0f, "BOUNCER", 99))
    }

    @Test fun swingCanBeatAnAttackingShot() {
        assertEquals(-1, resolveBotBowlingOutcome("DRIVE", 0f, "SWING", 11))
    }

    @Test fun botGetsAggressiveWhenRequiredRateIsHigh() {
        assertEquals("AGGRESSIVE", chooseBotBattingIntent(2, 4, 15, 6, 50))
    }

    @Test fun botProtectsLeadWhenTargetIsAlreadyReached() {
        assertEquals("DEFENSIVE", chooseBotBattingIntent(15, 4, 15, 12, 50))
    }

    @Test fun botGetsAggressiveInLastTwoBalls() {
        assertEquals("AGGRESSIVE", chooseBotBattingIntent(3, 4, 0, 6, 50))
    }

    @Test fun aggressiveIntentRaisesScoringIntent() {
        assertEquals(1, resolveBotBattingOutcome("PACE", "BALANCED", 40))
        assertEquals(2, resolveBotBattingOutcome("PACE", "AGGRESSIVE", 40))
    }

    @Test fun defensiveIntentReducesBoundaryRisk() {
        assertEquals(6, resolveBotBattingOutcome("PACE", "BALANCED", 99))
        assertEquals(4, resolveBotBattingOutcome("PACE", "DEFENSIVE", 99))
    }

    @Test(expected = IllegalArgumentException::class)
    fun botDeliveryRejectsInvalidRoll() {
        chooseBotDeliveryStyle("DRIVE", 0, 0, 0, 100)
    }
}
