package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BallFlightTest {
    @Test fun flightStartsAtBatterAndEndsWithinScene() {
        val start = ballFlightPoint(0f, 6)
        val end = ballFlightPoint(1f, 6)
        assertEquals(.50f, start.x, .0001f)
        assertEquals(.70f, start.y, .0001f)
        assertTrue(end.x in .08f.. .92f)
        assertTrue(end.y in .04f.. .82f)
    }

    @Test fun sixHasHigherArcThanFour() {
        val six = ballFlightPoint(.5f, 6)
        val four = ballFlightPoint(.5f, 4)
        assertTrue("Six should travel higher on screen", six.y < four.y)
    }

    @Test fun fourHasFlightThenRollPhases() {
        val early = ballFlightPoint(.20f, 4)
        val late = ballFlightPoint(.80f, 4)
        assertTrue(early.y < .70f)
        assertTrue(late.y < early.y)
    }

    @Test fun groundShotRollsAfterSmallHop() {
        val hop = ballFlightPoint(.12f, 2)
        val roll = ballFlightPoint(.80f, 2)
        assertTrue(hop.y < .70f)
        assertTrue(roll.y < hop.y)
    }

    @Test fun shotTypesChangeLateralDirection() {
        val cut = ballFlightPoint(1f, 4, "CUT")
        val pull = ballFlightPoint(1f, 4, "PULL")
        assertTrue(cut.x < pull.x)
    }

    @Test fun pullAddsLoftToSix() {
        val normal = ballFlightPoint(.5f, 6, "DRIVE", 0f)
        val pulled = ballFlightPoint(.5f, 6, "DRIVE", 1f)
        assertTrue(pulled.y < normal.y)
    }

    @Test fun perspectiveMakesNearBallAppearLarger() {
        val start = ballFlightPoint(0f, 4)
        val end = ballFlightPoint(1f, 4)
        assertTrue(start.scale > end.scale)
    }

    @Test fun progressIsClamped() {
        assertEquals(ballFlightPoint(1f, 6), ballFlightPoint(2f, 6))
        assertEquals(ballFlightPoint(0f, 4), ballFlightPoint(-1f, 4))
    }
    @Test fun incomingDeliveryMovesFromBowlerTowardBatterAndGrows() {
        val start = incomingBallPoint(0f)
        val end = incomingBallPoint(1f)
        assertTrue(start.y < end.y)
        assertTrue(start.scale < end.scale)
        assertEquals(.50f, start.x, .0001f)
        assertEquals(.70f, end.y, .0001f)
    }

    @Test fun incomingDeliveryProgressIsClamped() {
        assertEquals(incomingBallPoint(1f), incomingBallPoint(3f))
        assertEquals(incomingBallPoint(0f), incomingBallPoint(-1f))
    }

}
