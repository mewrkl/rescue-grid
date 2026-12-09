# 0027: Aftershocks only hurt whoever stands on a tile that falls

- Status: Accepted
- Date: 2026-11-16
- Source: a review of what is still unclear in the training and levels, then the user's choice in chat

## Context
The plan (section 4.5) said every aftershock takes 1 health from the role on the map, wherever they stand. Standing on a tile that falls only got you pushed off. But everything the game tells the player says the opposite:
- the training's aftershock card: "step off it before it falls, or whoever stands there gets hurt";
- the tip after a failed mission: "step off the orange tiles".

Health never comes back (5 per role). In Level 3 (an aftershock every 27 s), a player who dodged every orange tile still lost the role on the map after about 2¼ minutes, and with it the "No role goes down" star. The only way to avoid that was to share hits by switching roles, and nobody was told.

## Options considered
- **Hurt only on falling tiles:** the rule the game already teaches becomes true. Dodging is a skill that pays off, and the star rewards it.
- **Keep the damage everywhere, and explain it:** a constant pressure that pushes role-switching. It needs one more card, and the damage still can't be avoided by playing well.

## Decision
An aftershock hurts the rescuer (1 health) only when they stand on a tile that collapses. They are then pushed to a free tile next to it. Anywhere else is safe. The aftershock card now adds "Anywhere else is safe."

## Consequences
Every message about aftershocks is now true, and a careful player can keep all three roles standing. **Given up:**
- **Pressure over time:** a long level no longer wears the team down by itself. Fire and the survivors' timers are now the only constant pressure.
- **A reason to switch roles:** spreading damage across the team no longer matters for aftershocks.
- **Danger near the exit:** tiles next to the exit are never chosen, so an aftershock is now harmless for anyone waiting there.

## Generalizes to
**Make unavoidable damage visible, or make it avoidable.** If the game marks a danger (orange tiles), the damage should come from that danger only, so the warning means something. This does not hold when attrition is the design: survival games, or a "storm" that wears everyone down. There, say it plainly and show the damage coming, instead of implying it can be dodged.
