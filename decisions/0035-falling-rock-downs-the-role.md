# 0035: Falling rock downs the role at once

- Status: Accepted
- Date: 2026-12-09
- Source: a friend's playtest note ("Player character gets one shot if a rock drops on them"); the user read it as a request and chose this in chat. Amends the damage amount in 0027; 0027's rule (only falling tiles hurt) stands.

## Context
In an aftershock, the floor tiles marked orange (flashing for 5 s beforehand) turn into rubble. Under decision 0027, a rescuer still standing on one was pushed off and lost 1 of 5 health. The game has one rescuer who switches between three roles (Medic, Engineer, Dog Handler), and each role has its own health. When one role is "downed" (0 health), the next takes over; all three downed ends the level. The friend's note was ambiguous: a complaint ("it one-shots you") or a request ("it should"). The code showed it was not a one-shot, so the user decided it was a request: being under a falling rock should be deadly.

## Options considered
- **Deadly (chosen):** the role goes down at once. The orange warning becomes something you must respect, and the rule is easy to say.
- **Harder but not deadly (3 of 5):** a big hit that still forgives one mistake per role.
- **Keep 1 damage:** small, forgiving, and already balanced and tested.

## Decision
A rescuer on a tile that collapses is pushed off and their role is downed at once ("Falling rock! The Medic is down"). Anywhere else is still safe. The training's aftershock card, the How to Play entry and the failure tip now say so.

## Consequences
Dodging the orange floor matters much more, and the warning (5 s, flashing tiles, an edge glow) carries the weight. **Given up:** forgiveness. One late step now costs a whole role and what that role was carrying out, which can feel harsh for new players. The gentle 1-damage version's slow wear, which nudged players to switch roles, is gone. In training, a slow player can lose a role at the last step. That's accepted, because it's the lesson.

## Generalizes to
**Telegraphed hazards: lethal once warned.** If a danger is clearly signalled and avoidable, making it lethal keeps the rule simple and the warning meaningful. This does not hold when the warning can be missed (off-screen, colour-only, too short), or when the player can't move in time (blocked in, mid-animation). There, lethal feels unfair, and a partial hit is better.
