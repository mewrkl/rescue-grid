# 0044: A finished training step freezes for a moment, then shows the next thing at once

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest of 0043 ("I pick up the last guy … I can walk around a bit and then … the camera moves to the newly opened room … why not just make that what it is immediately … with the medic I heal and then I should be prompted to switch to the engineer"). Asked whether to follow how popular games do it, the user said "yes build it".
- Amends: 0043 (its settle beat, during which you could keep moving)

## Context
Decision 0043 put a 2.2 s "DONE!" beat after every training step so steps would not run into each other. The player could still move during the beat, but the next instruction, door pan or card was held back until it ended. So after finishing a step the player wandered with nothing to do, and only then did the camera show the door that had opened. In the timed part, digging out the survivor started the beat. Picking them up a moment later opened the way out, but the pan to it waited for the beat.

## Options considered
- **Keep 0043's beat but shorter:** you keep control at every moment. But it still shows nothing to act on while you can act, which is the actual complaint.
- **No beat at all (show the next step in the same frame):** the fastest option, with no waiting. But it brings back 0043's problem that steps run together and "you did it" is never clearly said.
- **A short freeze, then the next thing at once (chosen):** you cannot move for 0.8 s while "DONE!" shows, or 1.6 s when a chapter starts, its title showing during the freeze. Then, in the same frame, the camera goes to the door that opened, or the card comes up, or the next line and key appear. This is the usual pattern in action games: a "solved" sound and a short stop, then the camera cuts to what changed.

## Decision
A finished step freezes the game (no input, no clock, no hazards) for DONE_SECONDS, or CHAPTER_DONE_SECONDS for a new chapter. When a card comes straight after it, the freeze is 1.4 s (DONE_BEFORE_CARD_SECONDS). At 0.8 s the card covered "DONE!" before it could be read; the user found the walk-to-roles change too quick to see. The chapter title is shortened to fit inside that freeze. During it, "DONE!" and what was just learned show and the aftershock shake plays out. When it ends, any door pan or card waiting from that step starts at once; otherwise the next step's line shows. The rescuer finishes their step so they don't freeze between tiles. A door that opens partway through a step (gate 4 when you pick up the last survivor) is never held back, because no freeze is running then. The freeze is explained in the middle of the screen: the chapter title, or "DONE!" and what was just learned, on screen exactly as long as the freeze. A silent freeze read as lag in playtesting. If no door or card shows the way and the next target is off screen, the camera glides there after the freeze. After the green survivor, the rubble to clear is 14 tiles from the EXIT.

## Consequences
After every step you're shown the next thing straight away, with no "nothing to do" gap, and each step change is about 1.4 s shorter than in 0043 (0.6 s shorter when a chapter starts).

Given up:
- full control at all times: input is ignored for 0.8 to 1.6 s after each step, so a player already walking stops for a moment;
- the chapter title is on screen for 1.0 s instead of 1.5 s.

## Generalizes to
**Acknowledging progress in a guided sequence: a short freeze, then show what changed.** When finishing a step changes the world (a door opens) or brings a new instruction, stop the player for under a second to say "done", then show the change at once. Never give back control while the next instruction is still hidden. A beat where you can move but nothing is asked of you reads as dead time.

This does not hold for steps the player chains quickly and already understands, such as repeated actions or a returning player. There a freeze is friction, so make it skippable or drop it.
