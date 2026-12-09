# 0041: Training shows the key where you look, and a step list

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest ("the tutorial feels flat, it's hard to follow ... idk how to go through it"); the user chose all three guidance changes and kept untaught keys locked.

## Context
Training teaches the game in 11 steps grouped into 4 chapters. Before this, it guided with a yellow arrow over the target (decision 0038) and a small grey card at the bottom: chapter, step number, a row of progress dots, and one line of text. The key to press was only in that text, far from where the player was looking. Nothing showed where they were in the training as a whole. The side panel's bottom was empty.

## Options considered
- **Keycaps at the target and over your head:** the key to press appears where you're looking, e.g. `[E] DUMMY` above the arrow, and `[2] ENGINEER` over the rescuer when a role change comes first. Players act without reading.
- **A step checklist in the side panel:** finished steps ticked, the current one highlighted, later chapters listed. It shows progress and what's left, and fills the empty panel.
- **A bolder bottom card:** a big keycap, large pixel text, and a fill bar instead of dots.
- **Unlock all keys:** fewer "Not yet" refusals. The user chose to keep keys locked, so players can't skip ahead.

## Decision
All three guidance changes. `Tutorial.getKeyHint()` names the key needed now ("WASD", "1"–"3", "E", "Q", or none). Role keys and WASD float over the rescuer's head; E and Q sit next to the word above the yellow arrow. The side panel hides the aftershock timer and objectives in training and lists the steps at the bottom; in levels, its bottom shows the keys not shown elsewhere (WASD, Tab, ESC, F11). The bottom card leads with a large keycap and a progress bar. Training keeps its 11 steps; shortening waits for a playtest of this version.

## Consequences
Every step now says what to press in three places: at the target, in the card and in the panel. **Given up:**
- **Screen space and calm:** in-world keycaps cover a little of the map above targets and the rescuer.
- **A consistent panel:** the panel changes shape between training and levels, so players meet the aftershock timer for the first time in Level 1.
- **Not leaning on the arrow:** the prompts repeat each other, which may make Level 1 (no prompts) feel abrupt.

## Generalizes to
**Tutorials: put the input where the eye already is.** Show the exact key next to the thing it acts on, and show overall progress somewhere calm. This does not hold for games that teach by discovery (exploration games, puzzle games), where showing the key removes the point. There, hint only after the player is stuck.
