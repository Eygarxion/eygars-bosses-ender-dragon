# Changelog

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
