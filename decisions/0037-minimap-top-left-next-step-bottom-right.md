# 0037: Minimap top left, next step bottom right

- Status: Accepted
- Date: 2026-12-09
- Source: a friend's playtest ("Move Map from bottom right to top left"); the user chose to swap it with the next-step card.

## Context
The screen is the map view (960 px) plus a side panel on the right. Decision 0010 put the minimap at the bottom of the side panel, i.e. the bottom-right of the window, and put a one-line "next step" card (e.g. "> Take them to the EXIT") in the top-left of the map view. Playtesters looked for the map in the top-left, where many games keep it, and didn't find it.

## Options considered
- **Swap (chosen):** the minimap goes top-left over the map view, and the next step goes bottom-right. Both stay on screen.
- **Next step top-right:** keeps it near the top, where the eye starts, but it competes with the side panel's level name and timer.
- **Stack both top-left:** one corner holds all the guidance, but it covers more of the map in the corner where the camera often is.

## Decision
`MinimapCard` floats top-left over the map view (up to 192 × 144 px). The next-step card floats bottom-right, 72 px up, so it sits above the line where messages appear. Each is on its own layer, so they never push the rest of the layout. Either card fades to 25 % while the rescuer, the exit or the training marker is behind it. The side panel keeps only "ESC Pause" where the map was.

## Consequences
The map is where players expect it, and it's bigger than it was in the panel. **Given up:** a little of the map view, which is now covered in two corners instead of one. The next step is no longer where the eye starts, so first-time players may notice it later. The side panel's bottom is now mostly empty.

## Generalizes to
**HUD placement follows genre convention over designer logic.** Put the elements players hunt for (map, health) where their genre puts them, and float overlays on their own layer so they can't break the layout. This does not hold when the corner is busy with gameplay (e.g. the camera keeps the action there), or when the game's own tutorial has already taught a different place.
