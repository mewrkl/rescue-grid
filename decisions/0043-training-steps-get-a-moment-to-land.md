# 0043: Training steps get a moment to land, and nothing in training makes you wait

- Status: Accepted
- Date: 2026-12-09
- Source: the user's playtest of 0042 ("I can barely move my character before it stops me … when we try to [lift the debris] it's in cooldown … why do we have to walk through the door before we see the green survivor … 'stand here, it's safe' but anywhere outside the orange area is safe … the transition from the aftershock … feels too sudden … 'the clock starts' is really ambiguous … the screen shakes really aggressively until I click enter").
- Amends: 0042 (the green card's timing, the drill's SAFE tile, when the clock starts)

## Context
Training (decision 0042) is 14 single-action steps. A step finished the instant its action was done, and the next step's card (a stop-and-read Lesson that freezes the game) came up in the same frame. So:
- two key presses ended "walk around", and the roles card froze the player at once;
- the aftershock drill's rock landed, the timed part began, and its card came up with the camera gliding away while the screen still shook. The shake only counts down while playing, so it shook until the card was closed.

Special abilities keep their normal cooldown. That made the Engineer wait between clearing rubble and lifting the debris off the trapped survivor. The green survivor's card waited until you walked through their door, though the dog had already found them. The drill marked one tile SAFE when every non-orange tile was safe. The timed card's title, "THE CLOCK STARTS", did not say what was timed or what to do.

## Options considered
- **A settle beat between steps (chosen):** after each step, "DONE!" and what was just learned (e.g. "DONE! The rock missed you.") shows for 2.2 s, and stays up until the card it leads to appears, so the next step's line never flashes in between. If the drill's rock hit you, it says "DONE! Next time, step off sooner." instead. No card, door pan or chapter change starts until that beat, the chapter title and any aftershock shake are over. The player can keep moving meanwhile. Its strength is that every step gets a clear ending, and it is one rule for all of them.
- **Hand-tuned delays per step:** only the drill and walking get pauses. Less waiting overall, but it is several special cases, and the next confusing transition needs another one.
- **Freeze during the beat:** guarantees nothing happens behind the "DONE!". But it brings back the "it stops me" feeling the user complained about.
- **Cooldowns:** keep them and explain them with a card, or turn them off in training. Explaining teaches a real rule, but it adds a card and a wait to a part meant to be calm. The user called it pointless there.

## Decision
- **The settle beat for every forward step.** The game waits for:
  - "DONE!" to finish;
  - the chapter title to fade;
  - the big aftershock shake to end (not the gentle warning rumble, so the drill's 5 s countdown isn't eaten).
- **No shake while a card or pan is up.**
- **Walking needs 8 tiles,** with a counter in the text.
- **In training, every special is ready again at once** (`Rescuer.clearCooldown` each frame).
- **Smaller fixes:**
  - The green card shows as soon as the dog finds them, with no door pan and no door line ("Go through the door to them" showed for one step only). The text goes straight to "Walk into them: they'll follow you."
  - Carrying a yellow survivor says "Carry them out: you walk slower now."
  - The drill marks no SAFE tile, and says any tile that isn't orange is safe.
  - The timed card is "TIMED RESCUE: SOMEONE IS BURIED", and says what to do.
  - Survivors only start weakening once that card has been read.

## Consequences
Each step now ends visibly, and the drill-to-timed-part change is calm: the hit, then "DONE! The rock missed you.", then the chapter title, then the card. A step change takes about 2.2 s more, so training is a little longer. Cards take two or three lines, not the one line of 0038.

Given up:
- training no longer shows that abilities recharge, so players meet cooldowns for the first time in Level 1;
- the drill no longer points at one place to go, so a player who doesn't notice the orange gets only the text;
- during the beat the game keeps running. In the timed part that is harmless only because the clock now waits for its card.

## Generalizes to
**Step completion in a guided sequence: acknowledge it before the next instruction.** When each step's end triggers the next step's explanation, put a short, uniform "done" beat between them and hold any camera move or modal until earlier effects (shakes, titles) have finished. Two things should not compete for attention in the same frame. This does not hold for speed-trained or repeated flows (a speedrun, a returning player's skip) where the beat is friction; give those a skip, or no beat at all.
