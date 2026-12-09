# 0033: Fire extinguishers hang on walls, F sprays a line of 3

- Status: Accepted
- Date: 2026-11-16
- Source: the user ("maybe we should add fire extinguishers as well"), then the user's choices in chat

## Context
Fire spreads, blocks the way, hurts anyone next to it, and kills survivors it reaches. Until now the only answer was to walk around it and wait for it to burn out. In Level 1 it reached a survivor nobody had found yet at 0:54.

## Options considered
- **The Engineer's E puts out fire:** no new key or item, and it fits the role-switching puzzle. But it makes one role do two jobs, and there is nothing to find.
- **A pick-up item on F (chosen):** extinguishers hang on some walls, and walking into one takes it. It's a new thing to look for, and any role can use it, so the player doesn't need to switch.
- **Strength:** a line of 3 (opens a burning corridor), front and sides (a doorway), or one tile (weak against spreading fire).
- **Limit:** recharge only, or 3 sprays per level.

## Decision
- **The wall:** `ExtinguisherWall` (map letter `Z`) is a wall with a red extinguisher on its brick front. Walking into it gives the team an `Extinguisher` (`RescueTeam.giveExtinguisher`); the wall keeps an empty bracket. It's allowed on the outer border.
- **Spraying:** F sprays up to 3 tiles in the facing direction. It puts out every fire on the way (leaving burnt floor) and stops at a wall, furniture or rubble.
- **The limit:** none, but it recharges for 4 s after each spray. A spray that hits no fire costs nothing.
- **Where they are:** one near each level's start (two in Level 3) and one beside the training's hall door. The training's timers-and-fire card says how to use it. F works from the hall on.
- **On screen:** Q and F share a row in the side panel ("Backup", "Spray"); F is dimmed until the team has one and fire is in reach. Each tile put out shows a puff, and a new `spray` sound plays (added last in `SoundMaker`, so every other sound file stays the same).

## Consequences
Fire is now something you can act on, not only avoid. **Given up:**
- **Pressure:** once the team has one, a burning corridor is a 4-second wait, not a detour. Fire is a smaller threat in all levels.
- **Simplicity:** one more key (F), and one more thing on the cramped side panel ("Call backup (red)" became "Backup").
- **Rule-free maps:** map files gain a letter that must sit on a wall with floor below. A test checks every level has one there.

## Generalizes to
**A counter to a spreading hazard should cost time or attention, not be free.** A tool found in the world, with a short recharge and a short reach, lets players fight the hazard without removing it. This does not hold when the hazard is the level's main puzzle. Then a counter should be scarce (counted uses), or the puzzle collapses.
