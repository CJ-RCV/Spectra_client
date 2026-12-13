package com.profps.client.classics;

/** Runtime ownership, not configured toggles: NoClip may still be exiting geometry. */
public final class MovementPriorityPolicy {
    private MovementPriorityPolicy() {}
    public static boolean allowFlight(boolean noClipActive) {
        return !noClipActive;
    }
    public static boolean allowWaterWalk(boolean noClipActive, boolean flightActive) {
        return !noClipActive && !flightActive;
    }
}
