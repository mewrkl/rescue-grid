# 0036: Backup walks real paths and waits at rubble or fire

- Status: Accepted
- Date: 2026-12-09
- Supersedes: 0020
- Source: a friend's playtest ("Medic Backup waits for the player to clear the debris. Medic Backups do not phase through walls/blocks"); the user chose rubble AND fire as blockers.

## Context
A critical (red) survivor can't be moved. The Medic stabilises them and Q radios for a stretcher team. Under 0020 the team was only a picture: a 10 s countdown decided the rescue, and the drawn team took a path through rubble and fire. If there was no path at all, they appeared on the spot. Players saw paramedics walk through debris, which broke the world's rules.

## Options considered
- **Real team, waits for rubble and fire (chosen):** the rescue happens when the team actually arrives. They walk only where the player could, and stop at anything in the way. Clearing the way becomes part of the job.
- **Real team, rubble only:** fire burns out by itself, so a team that walks round it (or waits) is less frustrating.
- **Keep the countdown, but draw the team going round obstacles:** no gameplay change, though the picture could disagree with the timer.

## Decision
`logic.StretcherTeam` moves tile by tile from the EXIT over walkable, non-burning tiles. It re-plans each step and squeezes past people. With a clear way, it still arrives 10 s after the call, as before. If rubble or fire cuts it off, it walks to the nearest reachable tile and waits there. The player gets one warning ("Backup is blocked by rubble: clear it (Engineer, E)"). The blocking tile pulses orange as "BACKUP BLOCKED", with an edge arrow when it's off screen, and the survivor's badge reads "BLOCKED". The survivor's timer stays frozen while backup is coming. They count as rescued once on the stretcher.

## Consequences
The team obeys the same map as the player, and a blocked call is a task, not a bug. **Given up:**
- **A guaranteed 10 s rescue.** A red survivor can now stay unrescued until the player acts, so a level can't end until they do.
- **Simplicity.** A dozen lines of timer became a 300-line state machine with path-finding every step.
- **A clean walk out.** New rubble can also hold up a team on its way out. That only affects the picture, because the survivor already counts as rescued, but it can look odd.

## Generalizes to
**Simulated agents vs scripted timers.** Once the player can see an agent moving through the world, it must obey the world's rules, or the picture undermines trust in every other rule. A timer is fine while the process is off-screen. This does not hold when the agent's travel isn't shown, or when waiting on the player would deadlock a level the player can't fix (e.g. obstacles only the player's absent role can clear).
