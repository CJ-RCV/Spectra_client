package com.profps.client.classics;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MovementPriorityPolicyTest {
    @Test void activeNoClipBlocksFlightIncludingDeferredRelease() {
        assertFalse(MovementPriorityPolicy.allowFlight(true));
    }
    @Test void inactiveNoClipDoesNotBlockFlight() {
        assertTrue(MovementPriorityPolicy.allowFlight(false));
    }
    @Test void waterWalkRunsOnlyWithoutAnotherVelocityOwner() {
        assertTrue(MovementPriorityPolicy.allowWaterWalk(false, false));
        assertFalse(MovementPriorityPolicy.allowWaterWalk(true, false));
        assertFalse(MovementPriorityPolicy.allowWaterWalk(false, true));
        assertFalse(MovementPriorityPolicy.allowWaterWalk(true, true));
    }
}
