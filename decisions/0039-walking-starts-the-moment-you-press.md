# 0039: Walking starts the moment you press, and the newest key wins

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest ("my character has to turn ... before it can actually move ... please fix"), confirmed by a frame-by-frame probe in the real game. Reverses one part of 0034 (the turn-only tap); 0034's pace and no-glide rules stand.

## Context
Movement is tile by tile: holding a direction key steps one tile every 0.10 s. Decision 0034 added a rule borrowed from grid RPGs: from standing, a new direction held under 0.1 s only turns the rescuer, so a tap can face something without stepping. The game also read the keys in a fixed order (up, down, left, right), so the first held key in that order won. The probe showed two delays:
1. **The turn-only rule:** pressing a new direction from standing waited 8 frames (about 0.13 s) before the first step. Every direction change paid it, because players let go of one key before pressing the next.
2. **The fixed order:** holding LEFT and pressing RIGHT kept walking left for 20 frames (3 tiles), until LEFT was let go.

## Options considered
- **Step at once, newest key wins (chosen):** the game reacts on the first frame, like action games; the key you just pressed is the one you meant.
- **Keep turn-only taps but shorten them (e.g. 0.05 s):** keeps facing without stepping, with half the delay. Still a delay, and still felt.
- **Step at once, keep the fixed order:** a smaller change, but rolling between keys stays sticky.

## Decision
Pressing a direction turns the rescuer and steps in the same frame. With several direction keys down, the most recently pressed one wins (`KeyboardInput.newestDown`); letting it go falls back to the next newest still held. A tap between two frames still counts.

## Consequences
Movement feels immediate, and changing direction mid-walk responds at once (the current step finishes first, about 0.1 s). **Given up:** turning on the spot without stepping. To face a survivor, rubble or a dummy next to you, you walk into it, which already only turns you because it blocks the step. Fire, walls and furniture block too, so pressing toward them still only turns you (aiming the extinguisher is unchanged). What's lost is facing open floor without stepping onto it.

## Generalizes to
**Grid movement: responsiveness beats turn-in-place.** In real-time games where speed matters, input should act on the first frame, and the newest held direction should win ("last input priority"). Turn-in-place taps suit turn-based or exploration RPGs, where facing is an action in itself. This does not hold where facing without moving is a core verb (aiming, stealth sight cones). There, give facing its own key instead of a timing rule.
