# 0034: Walking stops when you let go (faster steps, quick finish, ease-out, tap to turn)

- Status: Accepted
- Date: 2026-11-16
- Source: the user ("I'll be gliding … even after I already let go of the button"), then the user's choices in chat

## Context
The rescuer moves on a grid. Holding a direction key starts a step that commits the rescuer to the next tile, and the picture then slides there over the step time: 0.15 s walking, 0.30 s carrying. Letting go mid-step could not cancel that slide. A probe measured up to 0.8 of a tile and 133 ms of motion after the key came up while walking, and the gap is twice that while carrying. The same probe found a rounding bug: each 0.15 s step took 10 frames, not 9. Held walking ran about 10% slow, with a hitch between tiles. Players read this as input lag.

## Options considered
Grid games usually take one of these routes:
- **Finish fast on release:** when the key comes up, the rest of the slide plays within 40 ms. Speed and level timing stay the same.
- **Ease-out slide:** most of the tile is covered early in the step, so the rescuer seems to answer the key at once. The total step time stays the same.
- **Faster steps:** with less time per tile, there is less left to glide. But every route gets quicker, so the levels become easier.
- **Tap turns, hold walks:** from standing, a short tap of a new direction only turns the rescuer. This gives exact facing for E and F without stepping into the tile, though it does not shorten the glide itself.
- **Free (non-grid) movement:** removes the glide entirely, but it means rewriting the movement, collisions and every tile rule.

## Decision
- **All four grid fixes**, on the user's choice:
  - Steps take 0.10 s (0.20 s while carrying).
  - The slide is eased out: a 50% blend of linear and quadratic ease-out.
  - Letting go finishes the slide within `Rescuer.FINISH_SECONDS` (0.04 s).
  - From standing, a new direction held for under 0.1 s only turns the rescuer.
- **Only the picture hurries.** The next step still waits the full step time, so tapping is no faster than holding.
- **The hitch:** fixed by carrying one frame's leftover time into the next step, plus a tiny tolerance in `canStep`.

## Consequences
Walking answers the keys. Once the key is up, the rescuer is still within 50 ms, compared with up to about 300 ms before. **Given up:**
- **Difficulty:** walking is 1.5 times faster, so every route in every level is shorter. Levels are easier, and the balance test still passes with more slack.
- **Smooth gliding:** a held walk now moves in small surges, fast at the start of each tile and slower at the end. Free movement would have avoided this, at the cost of a rewrite.
- **One-tap steps in a new direction:** a very short tap now only turns. A player who meant to step must hold the key a little longer, as in Pokémon.
- **The committed step remains:** a press always moves at least one whole tile. Only the time it takes on screen got shorter.

## Generalizes to
**Grid movement feel: commit the logical step at once, then decouple the picture from the game clock.** Keep the rules on the game clock (whole tiles, a fixed cadence), and let the visual slide speed up, ease or end early in answer to input. Carry each frame's leftover time forward so the cadence doesn't drift with the frame rate.

This does not hold when the timing itself is the game, as in rhythm games or puzzles where you must watch a full step play out. Then the slide must stay honest. It also doesn't hold when continuous positions matter, such as aiming or physics, where a non-grid controller is the real fix.
