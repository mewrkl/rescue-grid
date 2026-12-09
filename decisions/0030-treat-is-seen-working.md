# 0030: Treat is seen working

- Status: Accepted
- Date: 2026-11-16
- Source: the user's playtest ("I just press E on a dummy… then what, I'm not seeing anything being healed"), then the user's choices in chat

## Context
The Engineer's E visibly removes rubble, and the Dog Handler's E reveals people and shows paw prints. The Medic's Treat added time to a survivor's hidden condition, with only a sound and a message. In the training it was practised on a dummy that had no condition at all, so nothing changed on screen. Players couldn't tell what Treat does.

## Options considered
- **Dummy with a timer:** the dummy counts down like a survivor, and Treat makes the number jump. It shows the effect (more time) and previews the timers. It's still one key press.
- **Bandage only:** something visible happens, but it doesn't show that Treat buys time.
- **Effects on every Treat:** a floating "+24 s", green crosses, the Medic kneeling. They make Treat readable in real levels too, not only in practice.

## Decision
- **The dummy** has a practice timer: 20 s, counting from its test on, never below 5 s. Treat adds 24 s (`Medic.HEAL_SECONDS`), the same as for a serious survivor, and puts a bandage on it.
- **Every Treat**, on the dummy or a survivor:
  - green crosses and the seconds gained ("+24 s") rise from whoever was treated;
  - their timer flashes green;
  - the Medic kneels for 0.8 s.
- In the training's calm part, where timers aren't shown yet, the text says "Treated" or "Stabilised".

The tile hooks `update`, `getPracticeSeconds` and `treat` keep the dummy free of `instanceof`, as with the other tiles.

## Consequences
Each role's E now has a result you can see. **Given up:**
- **A calm first room:** the dummy's timer is orange from the start, so the first room has a small sense of urgency.
- **Real kneeling art:** the kneel is drawn by lowering the sprite and hiding its bottom 4 rows, not with new frames. It reads as a crouch, not a proper kneel.
- **A pure dummy:** the dummy's timer stops at 5 s so it never "dies", which a sharp player may notice.

## Generalizes to
**Every verb needs a visible result.** If an action changes only a hidden number, show the change where the player is looking (the number itself, rising text, a pose), and practise it on something that shows that number. This does not hold for actions whose point is to be hidden, such as stealth or bluffing. There, make the player's feedback private rather than absent.
