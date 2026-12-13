# Spectra 1.2 stability changes — development candidate
## Fixed in source
- Flight yields to actual NoClip ownership, including deferred exit from solid geometry; it no longer relies on the config toggle.
- Water Walker yields to active Flight/NoClip instead of overwriting their vertical velocity.
- Flight and Water Walker do not drive the player's body while mounted; Flight also yields during elytra gliding.
- NoClip's scheduled integrated-server callback captures its server instance instead of looking it up after a possible disconnect.

## Deliberate non-changes
Freecam + Tunnel are intentionally coordinated by the existing code. The previous audit's possible conflict was not established, so that behavior is unchanged.
Combat targeting, Teleporter, Boat Fly and the video decoder are unchanged. They are not certified as working by this patch.

## Validation
Local standalone execution was unavailable: this environment has a Java runtime but no javac compiler.
JUnit regression tests cover the same policy; the workflow runs the complete existing suite and build.
Local full Gradle execution was blocked by network access to services.gradle.org.
No live Minecraft test has been performed.
The public repository excludes the private menu video; CI artifacts are development builds, not release replacements.

## Required in-game checks before release
1. Enable Flight + Water Walker above water; check ascent, descent and hover.
2. Enable Flight + NoClip, disable NoClip while inside a block, leave geometry; Flight must wait for release.
3. Toggle modules off/on, mount/dismount, start/stop elytra flight.
4. Disconnect/reconnect and change worlds with NoClip active.
5. Check Freecam + Tunnel and combat targeting separately without assuming this patch fixes them.

No 1.2 release is published until full build and runtime checks are completed.
