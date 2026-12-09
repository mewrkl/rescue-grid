# 0042: Training is a guided path: card first, one action per step, hazards practised

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest ("it'll tell me to walk into them and then cut to 'green tag: minor injury' … after we save all three survivor types it's just really confusing … no explanation of why we need to dodge aftershocks or how fire works or the fire extinguisher"). The user chose the plan below and "pause card first" in chat.
- Amends: 0023 (11 steps, now 14), 0031 (the merged timers and fire card is split; 8 cards, not 6)

## Context
Training had 11 steps in 4 chapters (moving, rescuing, Engineer and Medic, search against the clock). A survivor's tag card was shown when the survivor came into sight. But the step's text had already changed to "Walk into them" when they were found (the dog finds the green survivor in the first room). So the player was told what to do, walked over, then was stopped to be told who this was. The same happened for all three tags.

The last chapter was one open task: a 32-tile hall with three rooms, nothing marked while searching, and a sniff with an 8-step range. The player could walk the hall without finding anyone. Fire and the clock shared one card and fire was never used. The aftershock arrived while carrying someone and asked for nothing.

## Options considered
- **Guided path (chosen):** a card always comes before the text that needs it: a survivor's card shows as the step turns to them (through their door, or once the rubble is cleared). A new chapter, Fire and aftershocks, has three calm steps: walk into the extinguisher, spray the fire blocking a corridor, and an aftershock drill on a marked spot whose floor (yours included) turns orange. The timed part marks the one spot to sniff from. The hall is reshaped into a landing, a corridor and one hidden room, with a way-out door that opens when you pick the survivor up. Standing still for 10 s glides the camera to the target and flashes the step's text.
- **Same steps, better text and arrows:** cheapest, keeps 11 steps. But fire and the aftershock stay told, not done, and the search stays open.
- **Label instead of a pause card:** never freeze; show "GREEN: CAN WALK" over the survivor. Fewer stops (0031's direction), but the tag's meaning gets one floating word.

## Decision
The guided path, with pause cards. 14 steps in 5 chapters; the clock starts at step 11. A role knocked out by the drill's rock is patched up, with a card saying a real level would keep them down.

## Consequences
Every step names one action and marks one place, so there is nothing to search for. The cards are now in order, and the 10 s nudge shows the way to anyone who stalls. **Given up:**
- **Length:** 3 more steps and 2 more cards (8 instead of 6) than decision 0031 cut down to. Training is longer.
- **Searching:** the timed part no longer asks you to search: the spot is marked, so the dog's range and a wasted sniff are first met in Level 1.
- **A harsh aftershock:** a mistake in the drill costs nothing, and the aftershock never comes while carrying someone.
- **Map-tied code:** the drill spot is a fixed tile in tutorial.txt (Tutorial.DRILL_SPOT), so moving the hall means changing it.

## Generalizes to
**Tutorial pacing: name the thing, then ask for the action, one at a time, at the place.** Explaining after asking makes the player feel they acted wrong. A hazard that is only described isn't learned: give it a safe step where it really happens. This doesn't hold for players who already know the genre, or for games about exploring, where marking every spot removes the point. There, keep a skip option or hint only after the player stalls.
