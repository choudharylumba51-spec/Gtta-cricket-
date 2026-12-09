package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BallFlightTest {
    @Test fun flightStartsAtTheBowlerEndOfThePitch() {
        val point = ballFlightPoint(0f, 4)
        assertEquals(.50f, point.x, .0001f)
        assertEquals(.39f, point.y, .0001f)
    }

    @Test fun sixTravelsHigherThanFourAtMidFlight() {
        val six = ballFlightPoint(.5f, 6)
        val four = ballFlightPoint(.5f, 4)
        assertEquals(true, six.y < four.y)
    }

    @Test fun endpointsAreStableAndProgressIsClamped() {
        assertEquals(ballFlightPoint(1f, 6), ballFlightPoint(2f, 6))
        assertEquals(ballFlightPoint(0f, 4), ballFlightPoint(-1f, 4))
    }

    @Test fun wicketAndDotHaveDifferentFlightPaths() {
        assertEquals(false, ballFlightPoint(1f, -1) == ballFlightPoint(1f, 0))
    }
}
