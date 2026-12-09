package com.gattacricket.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldingRulesTest {
    @Test fun oneOfThreeFieldersIsSelectedForTheShotPath() {
        val index = primaryFielderIndex(4, "CUT")
        assertTrue(index in 0..2)
    }

    @Test fun wicketSelectsCatchAndPrimaryFielderCommits() {
        val primary = primaryFielderIndex(-1, "DRIVE")
        assertEquals(FieldingAction.CATCH, fieldingAction(-1, primary, primary))
        assertEquals(FieldingAction.CHASE, fieldingAction(-1, (primary + 1) % 3, primary))
    }

    @Test fun groundedRunsTriggerDiveAndDotTriggersStop() {
        val primary = primaryFielderIndex(2, "PULL")
        assertEquals(FieldingAction.DIVE, fieldingAction(2, primary, primary))
        assertEquals(FieldingAction.STOP, fieldingAction(0, primary, primary))
    }

    @Test fun boundaryMakesFieldersChaseButCannotStopIt() {
        val primary = primaryFielderIndex(4, "DRIVE")
        assertEquals(FieldingAction.BOUNDARY_CHASE, fieldingAction(4, primary, (primary + 1) % 3))
        assertEquals(FieldingAction.BOUNDARY_CHASE, fieldingAction(6, primary, primary))
    }

    @Test fun fielderMovesFromHomePositionTowardInterceptionPoint() {
        val primary = primaryFielderIndex(2, "CUT")
        val home = fielderMotion(primary, 2, "CUT", 0f, primary)
        val moving = fielderMotion(primary, 2, "CUT", .65f, primary)
        val arrived = fielderMotion(primary, 2, "CUT", 1f, primary)
        assertEquals(home.x, fielderMotion(primary, 2, "CUT", -1f, primary).x, .0001f)
        assertTrue(kotlin.math.abs(arrived.x - home.x) >= kotlin.math.abs(moving.x - home.x))
    }

    @Test fun catchAndDiveHaveDifferentAnimationChannels() {
        val catchIndex = primaryFielderIndex(-1, "DRIVE")
        val catchMotion = fielderMotion(catchIndex, -1, "DRIVE", 1f, catchIndex)
        val diveIndex = primaryFielderIndex(1, "PULL")
        val diveMotion = fielderMotion(diveIndex, 1, "PULL", 1f, diveIndex)
        assertTrue(catchMotion.catchReach > 0f)
        assertEquals(0f, catchMotion.dive, .0001f)
        assertTrue(diveMotion.dive > 0f)
        assertEquals(0f, diveMotion.catchReach, .0001f)
    }

    @Test fun progressIsClampedAndCoordinatesStayOnScene() {
        val primary = primaryFielderIndex(6, "PULL")
        val before = fielderMotion(primary, 6, "PULL", -2f, primary)
        val after = fielderMotion(primary, 6, "PULL", 3f, primary)
        assertEquals(fielderMotion(primary, 6, "PULL", 0f, primary), before)
        assertEquals(fielderMotion(primary, 6, "PULL", 1f, primary), after)
        assertTrue(after.x in 0f..1f)
        assertTrue(after.y in 0f..1f)
    }
}
