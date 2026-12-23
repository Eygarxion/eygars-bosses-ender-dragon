# Changelog

## 1.0.2

- Respawning the dragon in an End from before this mod no longer builds the claw spires over the old island. The vanilla pillars are used there.
- Spectators and creative players are no longer pushed, grabbed or pinned (creative players still are with `targetCreative` on).
- End crystals no longer keep a beam to an empty spot when the world was saved during the ultimate. Worlds that already have such beams are cleaned up.
- Fire of the ultimate keeps its long lifetime where normal purple fire was already burning.
- `maxHealth` above 1024 now works. The game capped it silently before. A boss saved with such a setting comes back with the health it had, not refilled.
- Hitbox state from the previous world is no longer picked up after switching worlds.
- A player who leaves the dimension while pinned is no longer dragged along to the dragon's coordinates.
- Grabbing or pinning a rider takes them off the mount.
- The breath stays visible when the dragon itself is out of view.
- Head, breath, banking and legs move at the same speed at any frame rate. On a slow client the drawn breath fell behind the real one.
- `fireballCount`, `clawReach` and `tailReach` work now. They were in the config file but did nothing. The defaults play exactly like before.
  - `fireballCount` is the number of fireballs per shot. Its default is 1 now; a 2 left in the file by an older version is changed to 1 once, because the dragon always threw one.
  - `clawReach` can be 4 to 18 and `tailReach` 8 to 36. Values outside that move to the nearest limit.
- The eyes and wing veins are a bit brighter and no longer turn dark at a distance, so the dragon is easier to see against the End sky.
- An Ender Dragon renamed with a name tag keeps the custom boss bar and shows its name on it.

## 1.0.1

- Items lying in the dragon's purple fire now burn the same way they do in normal fire. Fire-resistant items still survive, and the fire's damage, look and lifetime are unchanged.
- The game now refuses to start with a clear message when the old combined *Return to New Bosses* mod is installed next to this one, instead of crashing during loading.
- Two config tooltips with a percent sign are escaped properly.
- Client-side per-entity effect state is cleared when leaving a world, so it no longer carries over to entities that reuse the same id in the next world.
- Notes for complex mechanics are back in the code as short comments.
- The synced boss data is now defined from inside the boss class, so NeoForge no longer prints defineId warnings at startup.
- The End island is generated about twice as fast (same blocks), which shortens the freeze on the first trip to the End.
- Java package and author renamed to com.eygarxion / Eygarxion.

## 1.0.0

- First standalone release, split out of *Return to New Bosses*.
