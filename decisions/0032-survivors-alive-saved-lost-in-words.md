# 0032: Who is alive, saved and lost is said in words

- Status: Accepted
- Date: 2026-11-16
- Source: the user ("it just says level completed if we saved 4 and the other 2 died… unclear why it just ended"), then the user's choices in chat

## Context
The side panel showed one small box per survivor: empty while inside, a picture once saved, a thin red cross once lost. A death gave a 3-second message, "A survivor didn't make it". A level ends by itself when nobody is left inside, but the end card only said "MISSION COMPLETE · Rescued 4 of 6". A player who saved 4 while 2 died saw the level stop with no reason given.

## Options considered
- **A count line over the boxes** ("2 inside · 3 saved · 1 lost", with lost in red): readable at a glance, and the boxes stay as a picture of it.
- **Bigger boxes only:** no extra text, but it still has to be decoded.
- **On a death:** a red message with how many are still alive, plus the box flashing. Or keep the short message.
- **At the end:** say why the level ended plus saved and lost. Or only "Saved 4 · Lost 2".

## Decision
- **The side panel:** a count line under SURVIVORS ("4 inside · 0 saved · 0 lost", lost in red once above 0). A lost box is now a red-filled box with a cross, and it pulses for 2 s when someone is lost.
- **A death:** a red message that stays 5 s, with the count added, e.g. "A survivor was caught by the fire: 3 still alive inside" (`Toast.alert`).
- **The end card and the result screen** both use `MissionReport.describeEnd`:
  - "Nobody is left inside: 4 saved, 2 lost"
  - "You left by the EXIT: …"
  - "Too many were lost to save 3: …"
  - "All three roles went down: …"

## Consequences
A level never stops without saying why, and deaths can't go unnoticed. **Given up:**
- **Space:** the side panel has one more line, so it is closer to its height limit.
- **Calm:** a red message for each death is harsher than the old one, and two deaths close together replace each other's message.
- **A secret:** "still inside" counts people the player hasn't found yet, so it gives away how many are left to find. Nothing new, since the boxes always showed that.

## Generalizes to
**When a game ends a session by itself, say which rule ended it.** Automatic endings feel like bugs unless the end screen names the trigger and the tally that caused it. Show losses where they happen, with the running count. This does not hold for endings the player chose, like a quit or a voluntary exit. There the tally alone is enough, because the player knows why it ended.
