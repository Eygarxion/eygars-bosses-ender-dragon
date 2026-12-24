# Changelog

## 1.1.0

### The fight grows with the players

- Every player on the main End island makes the dragon stronger, depending on the armour they wear: 25 more max health without armour, 200 in full netherite, up to twice that for better modded armour. Each of them also takes up to 8% off the damage it receives, 60% at most.
- Somebody who joins late counts too. The dragon keeps its share of health, so the fight gets longer but nothing is healed.
- Dying, leaving or taking armour off does not weaken it again. The count starts over when the dragon goes back to sleep.
- End crystals give back 4 health a second for every player on the island. It was 2 a second, no matter how many played. The ultimate's extra healing now needs crystals that are still standing.
- All of it can be changed or turned off in the new `party` section of the config.

### Crystal guardians

- Destroying an end crystal during the fight frees a crystal guardian, a wyvern a quarter the size of the dragon that goes for the player who did it. Up to four can be alive at once.
- It dives with its talons, bites from the front, and sometimes picks its target up and carries it towards the edge of the island. Tapping sneak six times or hurting it enough breaks the grip, and the player can hit it while hanging there.
- The guardians fall apart when the dragon dies. Their health, damage, number and the grab are in the new `guardian` section.

### Dragon

- The bite goes at the target. The head came down on a fixed spot before, often behind a player who stood close. The aim is fixed shortly before the jaws close, so it can still be dodged.
- Every movement is new: walking, claws, stomp, tail, roar, take-off, flight, landing, waking up. A blow starts in the shoulders and the hips and the paw follows, and the head stays on the target. It used to swing off to the other side.
- The tail strikes come out of the hips and roll through to the tip.
- The neck bends in one even curve when it bites, instead of folding.
- The skin of a wing is one sheet that stretches between the back, the elbow and the fingers. It was five flat pieces, and they came apart whenever the wing bent.
- The tail lies on the ground and follows it. Over uneven ground it used to jump from side to side.
- Movements run into each other. The head jerked when the breath started or an attack was broken off.
- The fog of the fight ends beyond the main island. It hid the dragon after a few dozen blocks. `fogDistance` in the client config changes it.
- The small spikes on the inside of the forelegs sit on the legs now, they hung in the air next to them.
- In the air the dragon speeds up, turns and brakes with some weight and comes down in one sweep. It used to stop above the landing spot and drop.
- The feet no longer run into each other while it walks and turns.
- Whoever is pinned down lies under the paw. They used to stand in the middle of it.
- The legs hang loose while the dragon hovers and breathes, they stood on thin air before.
- New death: the dragon crashes, its head hits the ground and bounces once, the eyes close slowly, and the body starts to burn three seconds later. A dragon killed on the ground has its own version.
- Works with *PlayerRevive*: a downed player is no longer hunted, bitten, grabbed or pinned, the dragon turns to somebody else. Fire and shock waves still reach them, as far as PlayerRevive's own settings allow it.

### Purple fire

- Burns 15 to 20 seconds instead of 5 to 8 and no longer goes out early. Configs with the old default values are moved to the new ones, changed values stay.
- An empty bottle used on it becomes dragon's breath. The flame goes out.

### End island (new Ends only)

- The claw spires are thicker, with roots at the foot and claws around the crystal. They are also built this way when the dragon is summoned again on an island from an earlier version of this mod.
- New: a ruined gate and an avenue of columns at the arrival point, the skeleton of an older dragon, remains of the arena wall, tusks around the nest, crags and terraces on the outer ring, more floating islets, layered cliffs.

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
