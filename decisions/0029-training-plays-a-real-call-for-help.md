# 0029: The training plays a real call for help

- Status: Accepted
- Date: 2026-11-16
- Source: a review of what is still unclear in the training, then the user's choice in chat

## Context
Since decision 0025 the dog test finds the green survivor, so the training's "follow the call for HELP" part could never happen. Calls were only turned on if nobody had been found yet, and the dog test can't finish until someone is found. The first call a player ever heard was in Level 1, and Level 1's briefing relies on it ("listen for calls for HELP").

## Options considered
- **The yellow survivor calls:** the trapped survivor behind the rubble is out of sight, so they call as the player comes back. A card explains it when the first call is heard. It uses the real mechanic, at the moment the player needs to find someone.
- **A card only:** cheaper, but the player never hears or sees a call before Level 1.

## Decision
At the yellow step the trapped survivor calls for HELP, and only they do (`TurnManager.setOnlyCaller`). The others in the building are close enough to call too, but would be confusing. When the first call is heard, the game stops for the card "A CALL FOR HELP" and the camera goes to the call. Calls are switched off again when the red step begins. The step's prompt says "Listen: someone behind the marked RUBBLE calls for HELP as you get close."

## Consequences
Every mechanic Level 1 relies on has now been met in training. **Given up:**
- **One more stop:** another Enter press in the training.
- **The surprise:** the rubble's marker already points where the call comes from, so finding the caller isn't really a search.

## Generalizes to
**Teach a mechanic by triggering the real thing, not by describing it.** When a tutorial change makes a lesson unreachable, move the lesson to a moment where the real mechanic happens naturally, rather than replacing it with text. This does not hold when the real thing is too random or too slow to stage reliably. Then a scripted demonstration is better than a missing one.
