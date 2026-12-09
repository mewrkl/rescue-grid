# 0046: A direction pressed during a step is kept for the next step

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest ("if I press W while holding A I won't move up, I'll just look up … after I click enter and continue I'll move up one tile because it paused mid movement"). Found with the bug-hunter probes recorded in HANDOFF entry 27.
- Amends: 0039 (the newest key held decides the way; now a press is also remembered)

## Context
Movement is tile by tile. A step takes 0.15 s (decision 0045, slowed from 0.10 s), and a new step can only start once the last one is done. The game chose each step's direction from the keys held at the moment the step could start. A probe showed that a W press of 5 frames (83 ms), made while A was held and a step left was sliding, turned the rescuer up for those 5 frames and was then forgotten: walking left carried on. Slowing the walk made the window in which a press could be lost 50% wider. Separately, training's freezes (cards, door pans, the "DONE!" pause) skipped the tick that moves the sliding picture. So the rescuer stayed mid-tile through the card and finished the step after Enter, which looked like an extra step.

## Options considered
- **Act only on keys held when the step can start** (as before): simple, and a key let go is never acted on. But quick presses while walking are lost.
- **Cut the current step short and turn at once:** the most responsive. But the picture would jump mid-tile, and tapping would become faster than holding, which 0034 ruled out.
- **Keep the newest press as the next step (chosen):** the usual input buffering in grid games. Nothing jumps and no press is lost.

## Decision
`WalkKeys` remembers the newest direction key pressed since the last step. When the next step can start, that press decides it (once); after that, the key held decides as before. Anything that freezes the game (a card, a camera pan, a finished training step, the end banner) hurries the slide onto its tile, lets only the picture keep moving (`Rescuer.settleSlide`), and drops any kept press. Pausing, losing focus and starting a level drop it too.

## Consequences
Rolling from one key to another always steps that way, even if the press is short. After a card, nobody moves until a key is pressed again. **Given up:** an accidental brush of a key while walking now costs a step in that direction, where before it was ignored unless it lasted a whole step. A kept press is acted on up to 0.15 s after the key went up.

## Generalizes to
**Grid movement: buffer the newest press, don't sample the held keys at step boundaries.** When actions happen on a fixed beat (tile steps, turns, animation locks), remember the newest input during the beat and act on it at the next one. Clear the buffer whenever control is taken away. This does not hold for free movement, where input is read continuously, or for precision puzzles where an unintended extra step is costly; there, a press shorter than a threshold should only turn.
