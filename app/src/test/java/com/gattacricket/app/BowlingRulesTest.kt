package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Test

class BowlingRulesTest {
    @Test fun yorkerHasStrongestWicketChance() {
        assertEquals(-1, resolveBowlingDelivery("YORKER", 0))
        assertEquals(0, resolveBowlingDelivery("YORKER", 30))
    }

    @Test fun swingUsesItsOwnOutcomeBands() {
        assertEquals(-1, resolveBowlingDelivery("SWING", 24))
        assertEquals(1, resolveBowlingDelivery("SWING", 44))
        assertEquals(6, resolveBowlingDelivery("SWING", 99))
    }

    @Test fun bouncerAndPaceResolveBoundaries() {
        assertEquals(-1, resolveBowlingDelivery("BOUNCER", 19))
        assertEquals(4, resolveBowlingDelivery("BOUNCER", 74))
        assertEquals(-1, resolveBowlingDelivery("PACE", 17))
        assertEquals(2, resolveBowlingDelivery("PACE", 77))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRollBelowRange() {
        resolveBowlingDelivery("PACE", -1)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsRollAboveRange() {
        resolveBowlingDelivery("PACE", 100)
    }
}
