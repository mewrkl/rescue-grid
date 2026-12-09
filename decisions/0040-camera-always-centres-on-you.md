# 0040: The camera always keeps you in the middle

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest ("the design of the game feels awkward like there's too much empty space"); the cause was found by looking at screenshots, and the user chose this fix.

## Context
The game view shows 15 × 11 tiles of a larger map and follows the rescuer. The camera stopped at the map's edges, so it never showed past them. But every level starts beside the EXIT, and the EXIT is on the map's edge (decision 0010). So every level and the training began with the rescuer squeezed into a corner of the view, the room crammed against one side, and the rest of the screen black.

## Options considered
- **Always centre the rescuer (chosen):** the room you're in is always in the middle, and you see equally far in every direction. This is the norm in top-down games.
- **Keep the edge stop, zoom in:** less black space, but you see less of the building, and the start is still off-centre.
- **Move exits inward in every map:** fixes the corner start without changing the camera, but every map and the balance tests would need reworking, and edges would still look odd elsewhere.

## Decision
`Camera.follow` centres the rescuer (in the part of the view above the training card) with no clamping. Past the map's edge the view shows the same dark space as unexplored areas. The old "3 rows above the top" margin, which existed for the objective card, is gone.

## Consequences
Every start, and the action in general, sits in the middle of the screen. **Given up:** a fully used screen near edges. Up to half the view can now be empty dark space past the edge, where before it showed more of the building. The view also never "settles" against a wall.

## Generalizes to
**Follow cameras: centre on the player vs clamp to the world.** Centre when where the player stands matters more than how much world is shown, and when starts or key spots sit at edges. Clamp when the world is small, or when edges are meaningful and the void would look broken (e.g. bright outdoor maps, with no fog to blend into).
