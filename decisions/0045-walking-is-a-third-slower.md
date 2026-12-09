# 0045: Walking is a third slower: 0.15 s a tile

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest ("make movement in general a little slower … it's way too fast and people can accidentally overshoot").
- Amends: 0034 (steps took 0.10 s, 0.20 s while carrying)

## Context
Movement is tile by tile: holding a key steps one tile every STEP_DELAY seconds, and the picture slides between tiles. At 0.10 s a tile, holding a key covers 10 tiles a second. Rooms are 5 to 9 tiles wide and most actions need you to stand on or face one exact tile (a sniff spot, the tile beside rubble). So a key held a moment too long walked past the target. Survivors' time limits were set against this speed, and a test (LevelBalanceTest) checks every level's planned route fits in 80% of the time.

## Options considered
- **Keep 0.10 s and help stopping** (for example, stop for a moment on marked tiles): the levels stay quick. But it only fixes training's marked tiles; overshooting elsewhere stays.
- **0.15 s a tile, carrying 0.30 s (chosen):** about 6.7 tiles a second, close to what grid games use for a brisk walk. Carrying stays twice as slow, so that lesson ("you walk slower now") still holds.
- **0.20 s a tile:** very precise, but crossing a level would feel sluggish and the time limits would need raising.

## Decision
STEP_DELAY is 0.15 s and CARRY_STEP_DELAY is 0.30 s. The slide picture follows the step time, so it slows the same way. A movement test that assumed a 6-frame step now works out half a step from STEP_DELAY.

## Consequences
Every level still fits its time limits at this speed (LevelBalanceTest passes; training's timed part needs 32 s of 75 s). **Given up:** a third of the walking speed. Every level takes longer to cross, so the time limits are tighter in practice than before. Players who liked the fast pace lose it; there is no run key.

## Generalizes to
**Grid movement speed: precision against pace.** When most actions need one exact tile, set the walking speed so a normal key hold stops where the player means to, then check the time limits still fit, not the other way round. This does not hold for games where position is forgiving (free movement, big targets), or where speed is the challenge. There a run key or acceleration is the better tool.
