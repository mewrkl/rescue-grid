# 0028: A level that can no longer be won ends at once

- Status: Accepted
- Date: 2026-11-16
- Source: a review of what is still unclear in the levels, then the user's choice in chat

## Context
A mission ended when the team left (only allowed once the target was reached), when nobody was left inside, or when all three roles were down. When enough survivors were lost that the target could no longer be reached (Level 2: 5 survivors and a target of 4, so 2 lost), the level kept running. The EXIT still said "Save 2 more before you leave", even with one survivor left. The player played on without knowing they had already failed.

## Options considered
- **End it with the fail screen:** the result screen already says why ("Too many survivors were lost") and gives a tip. No time is wasted.
- **Say so, and let them carry on:** a message, then the player may save the rest or leave. It lets them practise, but a failed mission earns no stars anyway.

## Decision
Outside training, the mission ends as soon as the survivors rescued plus those still inside can't reach the target (`TurnManager.isTargetOutOfReach`). Training is excluded: there, losing someone restarts the timed part.

## Consequences
No one plays on in a level that is already lost, and the EXIT never asks for more people than are left. **Given up:**
- **Practice:** the player can't keep practising in the rest of that run.
- **The last-moment feel:** the level stops the instant the last needed survivor is lost, even mid-carry. That can feel sudden, though the result screen explains it.

## Generalizes to
**End a failed run when failure is certain, not when time runs out.** Once no sequence of actions can still meet the goal, stop and explain why, so the player doesn't keep investing in a lost cause. This does not hold when what's left of the run is still worth playing for, such as partial credit, a score to beat or exploring. Then say "you can't win this one now" and let them choose.
