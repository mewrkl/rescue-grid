# Handoff: 2026-11-16

## DONE THIS SESSION
Acted on the teacher's feedback from the first showing. Everything is committed on the `libgdx` branch, and 68 tests pass (`gradlew test`).
1. **One rescuer who changes role** (`model/RescueTeam.java`, decision 0007, which supersedes 0002).
   - 1/2/3/Tab changes role after a 1 s gear change.
   - Each role keeps its own health; a downed role is replaced at once.
   - Level files use one `P` start instead of `M/E/D`.
2. **Triage survivor types** (decisions 0008, 0009).
   - `Survivor` is now abstract, with `MinorSurvivor` (follows you), `SeriousSurvivor` (carried) and `CriticalSurvivor` in `model/survivors/`.
   - A critical survivor can't be moved: Medic E stabilises them, then Q calls backup, and they're rescued after 10 s.
   - Any survivor can be trapped (`T` in maps): Engineer E frees them.
   - New sounds `radio` and `help_call` (`tools/SoundMaker.java`). The existing WAVs came out byte-identical.
3. **Level flow** (decision 0010).
   - Every level starts beside the exit, with survivors grouped in clusters.
   - Survivors nobody has found call for help: a ring on the map, or an arrow at the screen edge.
   - Objective checklist card top-left (`logic/ObjectiveTracker`, `ui/ObjectivePanel`); minimap moved to the bottom-right.
   - Fire spread chance is per level (8 / 15 / 20 / 25 %).
4. **Training level** (`assets/levels/tutorial.txt`, `logic/Tutorial.java`): first version, later 15 strict steps in 4 chapters (decisions 0011, 0013): untaught keys are locked, taped-off doors (`1`-`3` in the map, `Barrier` tile) open at their step, calm until step 11 and timed after, retry the timed part if the survivor runs out of time. The menu has START GAME (training first) and SKIP TRAINING.
5. **Wrap-up:**
   - Time bonus removed from scoring.
   - How to Play has 4 columns: controls, roles, survivors, building.
   - Plan updated to v4; README updated.

6. **After the first hand playtest of training** (not committed yet):
   - The exit is pointed out: a pulsing green outline, and a green edge arrow when it's off-screen. The objective card goes see-through over the exit, and the camera can scroll 3 rows above the map.
   - The HUD always shows "Carrying 0/1" and "Following you 0/1".
   - Training is now gated step by step (decision 0011).
   - Fixed: role keys, Q and E did nothing at all. Each key press was read twice and `KeyboardInput.wasPressed` uses it up. Each key is now read once per frame; `KeyboardInputTest` documents the trap.

7. **After the second hand playtest** (not committed yet, 77 tests pass):
   - **Survivors block the way** (decision 0012, all levels): you walk into them instead of over them. Next to one, a box under them says what they need. `survivorsNeverBlockTheWay` checks no survivor spot cuts a level off.
   - **Training guidance** (decision 0013):
     - one white marker at a time with an edge arrow;
     - the camera glides to a door that opens;
     - "DONE!" after each step;
     - 4 chapters with title cards;
     - 15 progress dots.
   - **Dog Handler step:** the hidden survivor is now behind rubble in one of three rooms under the hall. The dog finds which room, then a new step has the Engineer dig them out. The map changed at the bottom.
   - **Training card no longer hides the map:** the camera knows how much of the bottom the card covers (`Camera.setBottomCover`). It keeps the rescuer centred above the card and may scroll past the map's bottom edge. Edge arrows stay above the card too. The Dog Handler's rooms (the map's bottom rows) were hidden before.
   - **Music mute:** MUSIC: ON/OFF in the main menu, N on the pause card. Saved in libGDX Preferences (`rescuegrid`), so it's remembered. Sound effects stay on.
   - **Not seen in the real game yet:** posting keys to the window didn't get past the main menu, so only the How to Play screen was checked by screenshot.
     - Check by hand: the camera glide, the chapter card, the dots and the need box.
     - Check the pause card's size: it now sits in a `Stack` and is wrapped in a `Table` so it isn't stretched.

8. **Ability practice, stars, level select and guidance** (2026-11-16, not committed yet, 82 tests pass):
   - **Training tests each ability in the first room** (decision 0015): the roles step became three steps (17 in all). Press 2, clear the marked practice rubble; press 3, sniff; press 1, treat the marked dummy (`TrainingDummy`, symbol `d`, new `Tile.isTreatable()` hook used by `Medic`). Each E is unlocked only on its own test step, then again where it is used for real.
   - **Stars** (decision 0014): `MissionReport` gives one star each for the target, everyone, and no role down; a failure gets none, training has none. It also gives the failure reason and a tip.
   - **Result screen** rebuilt: stars fill one by one with a ding, goals with ticks next to the score, reason and tip, "NEW BEST", and Next Level / Play Again / Level Select / Main Menu. Before it, "MISSION COMPLETE/FAILED" shows over the map for 1.6 s (`GameState.ENDING`).
   - **Level Select** (`LevelSelectPanel`) with best stars; `Progress` + `SaveFile` (libGDX Preferences, file `rescuegrid`) remember open levels and stars. Training and Level 1 are always open.
   - **Briefing card** before Levels 1–3 (`GameState.BRIEFING`): target, aftershock timing, `LevelData.getWhatsNew()`, the three goals; Enter starts the clock.
   - **Warnings:** a found survivor at 30 s and 10 s left beeps (`time_warning`, new in `SoundMaker`) with a message, and pulses red on the map with the seconds. **Radio hint** after 20 s with no progress (not in training).
   - **Sprite plan** written in plan section 10: 17 sprites, one pose each, fire 2 frames, made by a planned `tools/SpriteMaker.java`. Not started: waiting for the team's go-ahead.
   - **Checked in the real game by screenshot:** main menu with LEVEL SELECT, the level select screen, the training's first room (17 steps, practice rubble), and the Level 1 briefing (the first version pushed the HUD off screen; it now floats on its own layer, with the map dimmed and the objective card hidden behind it). Enter starts the level and the clock.
   - **Not seen yet:** the result screen with stars, the end banner, the practice steps past step 1, the fading pulse and the radio hint (the game itself was not driven with keys).

9. **Our own sprites** (2026-11-16, decision 0016, not committed yet, 86 tests pass):
   - **The tool:** `tools/SpriteMaker.java` draws 19 sprite sheets into `assets/images/`, plus `tools/sprite_preview.png`.
   - **The look:** the angled RPG view, 16 × 16 tiles and 16 × 24 people, a dusty disaster palette. Rescuers face 4 ways and walk; the dog walks beside the Dog Handler.
   - **Code:**
     - `AssetManager.getFrame` cuts the sheets into frames.
     - `Tile.drawOnBoard` draws shadows under walls, and `Wall.getPieces` picks a wall's look from its neighbours.
     - `Rescuer` and `Survivor` have `drawOnMap`, and `GamePanel.drawPeople` draws people top row first.
     - Furniture is `Prop` (13 letters, blocks walking but not sight or scent) and floor decorations are `DecoratedFloor` (4 symbols). Sight and scent now use `Tile.isSeeThrough`.
   - **Maps:** furniture in all four maps. Level 1's sofa was moved after the fire test failed. `LevelBalanceTest` now counts furniture letters as blocked. `FurnitureAndWallsTest` is new.
   - **Seen in the real game:** the menu, training steps 1–5 (all three ability tests passed by hand-posted keys), Level 1 with furniture, fire and survivors, and How to Play.
   - **Screenshots:** Windows window capture returned white this time, so screenshots were taken with a temporary framebuffer dump in `GameFrame`. It has been removed.
   - **Not seen:** Levels 2 and 3 with furniture, a survivor following you, carrying, and the result screen.

10. **Survivors that look like they need help** (decision 0017, not committed yet, 86 tests pass):
    - Researched Stardew, Pokémon, RimWorld, Into the Breach and pixel art guides; the user chose every option.
    - **Survivors:**
      - green: sling, bloodied head bandage, waving and shouting;
      - yellow: slumped, holding a bleeding leg, rocking;
      - red: pale, lying, arm up, blood beside them;
      - all: dusty torn clothes, and a bouncing "!" bubble (`emote.png`, `Survivor.drawHelpBubble`) while found and waiting.
    - **Everyone:** hue-shifted shading and tinted outlines (`SpriteMaker.shade` / `light` / `outlineTinted`).
    - **Props:** redrawn, with a damaged version of each (26 frames); `Prop` shows about a third damaged. Marker labels moved up above the bubble.
    - **Seen in the real game** (with the framebuffer dump again, now removed): Level 1's critical survivor with bubble and countdown, damaged furniture.
    - **Not seen in the game:** the yellow and green survivors; only checked in zoomed sheet previews.

11. **Audit against game-design standards** (2026-11-16, decisions 0018–0021, not committed yet, 89 tests pass). The user chose the fixes in a question form, then went to sleep and said to approve the details myself:
    - **Stars only** (0018): a failed Level 2 with 0 rescued scored "TOTAL 300" from health alone. The points total and `ScoreKeeper` are gone; the result screen grades with the three stars.
    - **Scent** (0021): faint paw prints show the 8-step range on explored tiles. A miss recharges in 2 s instead of 8. The start hint explains the range instead of saying "press E" where nothing can be found.
    - **Dimmed keys** (0021): the E row is half-dimmed while recharging or with nothing to act on (`Rescuer.hasSpecialTarget`), and the Q row unless a stabilised red survivor is right there (`Rescuer.canCallBackup`, `Survivor.canCallBackup`).
    - **HUD:**
      - The objective checklist and the minimap moved into the side panel; only a one-line "next step" stays on the map.
      - Labels: "Time", "NEXT AFTERSHOCK … 6 s", "dashed = extra", "TEAM HEALTH", "(you)", "recharging", "MAP".
    - **Role gear** (0019): the Medic has a red backpack and a stethoscope, the Engineer a crowbar, tool belt and headlamp, and the Dog Handler a charcoal K9 vest with a red leash to the dog (drawn by `DogHandler.drawLeash`).
    - **Backup** (0020), new `ui/BackupTeam`:
      1. The rescuer raises a radio (bubble), and a red flare with the seconds left appears by the survivor.
      2. A green paramedic stretcher team walks in from the EXIT (breadth-first search) to arrive at 10 s.
      3. They lift the survivor and carry them out, and "Saved!" rises from the EXIT.
      - The team is only a picture; the countdown still decides the rescue.
      - The "!" bubble hides once backup is called.
    - **Art:**
      - Wall tops are now a lighter cap of stone slabs; they used to look like holes.
      - The title screen has a dark band behind the menu and the team at 4x taking turns to step forward (`ui/TeamLineup`).
      - A puff of dust covers the 1 s role change.
    - **Calls I made without asking** (the user was asleep):
      - The backup team is paramedic green, not the orange I first offered, so it can't be mistaken for the Engineer.
      - The Dog Handler's vest is charcoal, so it stands out from the blue shirt.
    - **Seen in the real game:**
      - the menu;
      - Level 1's new HUD (it fits after two layout fixes);
      - the paw prints, the puff, the leash, the Engineer's gear;
      - the whole backup sequence, set up with a temporary debug key (now removed);
      - the stars-only result screen.
    - **Not seen:**
      - the backup sequence played normally, without the debug setup;
      - training's backup step with the new visuals;
      - Level 3's smaller minimap.

12. **Menus and small things, like real games** (2026-11-16, decisions 0022–0024, not committed yet, 92 tests pass). The user asked for a critique of the small things too, then chose these fixes:
    - **Main menu:** CONTINUE - LEVEL n (only with progress), PLAY, LEVEL SELECT, OPTIONS, HOW TO PLAY, QUIT.
      - The first PLAY asks "Play the training first?" (`ui/TrainingPromptPanel`).
      - Finishing or skipping the training is saved (`Progress.trainingDecided`, `SaveFile`), and PLAY then goes straight to Level 1.
      - SKIP TRAINING and MUSIC: ON/OFF are gone from the menu.
    - **Options** (`ui/OptionsPanel`), from the menu or the pause menu:
      - Music and sound volume (Left/Right, 10 % steps, saved). An old "music off" save becomes music 0 %.
      - Fullscreen (also F11 anywhere, saved). Every stage uses a `FitViewport` at 1216 × 704, and the map's GL viewport follows it.
      - RESET PROGRESS behind an "Are you sure?".
    - **Pause menu:** a real `MenuList` (RESUME, RESTART LEVEL, HOW TO PLAY, OPTIONS, MAIN MENU).
      - Restart and Main Menu ask first ("NO, GO BACK" is the default).
      - How to Play and Options return to the paused level (`GameFrame.resumeGame`).
    - **Calmer map** (0022):
      - One marker per survivor: the red countdown or the flare replaces the "!" bubble.
      - Paw prints only while Scent is ready.
      - No message for a role change, for backup arriving, or for a low-time warning about someone on screen.
      - Training's HUD says aftershocks are "off" instead of a frozen 60 s.
    - **Training** (0023): 17 steps merged into 11 by idea, with the card changing per part (`Tutorial.part`). The three ability tests are unchanged.
    - **Seen in the real game:**
      - the new main menu and the training question;
      - Options (volumes, fullscreen);
      - the pause menu, its "Are you sure?", and Options from pause returning to the same moment;
      - fullscreen on a 2560 × 1600 screen and back;
      - the training's "STEP 1 / 11".
    - **Watch out:** running the game uses your real save file (`~/.prefs/rescuegrid`). I backed it up first and restored it after my test run.
    - **Not seen:**
      - CONTINUE with real progress;
      - RESET PROGRESS in the game;
      - the merged training steps played through by hand (the training test plays all 11).

13. **Training that explains, readable furniture, timers** (2026-11-16, decisions 0025–0026, not committed yet, 95 tests pass):
    - **Training stops to explain** (`logic/Lesson`, `GameState.LESSON`):
      - It freezes, the camera glides to the thing, and a card with a picture waits for Enter. That happens for each role, each survivor type as they come into sight, fire (which visibly spreads), the timers, the dog's find, and the aftershock.
      - The tests now go Medic, Engineer, Dog. The dog smells the green survivor through the taped door (`Tile.letsScentThrough`).
    - **Timers:** every found survivor shows "45 s" under them (orange at 30, red at 10), replacing the bar; the briefing explains it. Level 1 gives survivors twice the time (40 ticks).
    - **Start hint:** "Find the survivors: explore, or press 3 then E so the dog sniffs for them".
    - **Bugs fixed** (found with bug-hunter):
      - The Medic treated their follower instead of the red survivor in front (`Medic.specialAction` now prefers the faced survivor; regression test in `RescuerTest`).
      - Furniture drew on black squares (`Prop` now paints its floor first).
      - The taped door's shadows replaced floor pixels instead of shading them (`SpriteSheetTest` now guards all stand-alone tiles).
    - **Furniture:**
      - Lockers, bookshelves, filing and medicine cabinets now stand 1.5 tiles tall (`props_tall.png`).
      - The first bump into each kind says "Locker: furniture blocks the way".
      - Levels 1-3 have about half the pieces (26/51/54 to 12/28/25).
    - **`RESCUEGRID_SAVE_DIR`:** a new launcher option that keeps settings in another folder. My test runs used it, because the player's real save now has fullscreen on and progress.
    - **Seen in the real game:**
      - the Medic, Engineer, Dog Handler and green survivor cards;
      - the dog finding the green survivor;
      - timers on Level 1 survivors (30 s orange, 108 s white);
      - furniture on floor, the standing bookshelf, and the bump message.
    - **Then played the whole training in the game** (separate save, with temporary jump keys for walking between rooms, since removed). All cards appeared with the camera on their subject:
      - Medic, Engineer and Dog Handler;
      - green, yellow and trapped, red;
      - the timer card, with the backup radio and flare behind it;
      - fire (the camera glides to it and it spreads a tile);
      - found by scent (with the "63 s" timer);
      - the aftershock (with orange tiles flashing).
    - **Fixed during that run:**
      - The fire card only triggered once the fire was in sight, which could be never, since it sits at the far end of the hall. It now shows when the hall opens, with the fire lit up.
      - The yellow card kept saying "walk into them" while carrying; it now says "Carry them to the EXIT".
    - **Automation note:** a card ignores Enter for its first 0.6 s, so scripted runs must wait before pressing it.

14. **What was still unclear, plus a bug hunt** (2026-11-16, decisions 0027–0029, 102 tests pass):
    - **Aftershocks** only hurt whoever stands on a falling tile (`HazardManager.pushPeopleOffRubble`). Before, every aftershock hurt the role on the map, while every message said "step off the orange tiles" (0027).
    - **A lost level ends:** `TurnManager.isTargetOutOfReach` (not in training) (0028).
    - **The training's call for HELP:** the trapped survivor calls at the yellow step, and only them (`TurnManager.setOnlyCaller`), with the card "A CALL FOR HELP" (0029).
    - **Text:**
      - The role cards give the recharge times (4 / 3 / 8 s, a miss 2 s).
      - The red card says they lose time 3x as fast until stabilised.
      - The fire card explains health and that a downed role is out for the level.
      - Level 1's briefing mentions cracked floor.
      - The tip "bar runs low" became "seconds run low".
    - **Bugs** (the bug-hunter skill, each reproduced by a probe first; tests in `HazardRulesTest`):
      - A red survivor called with less than 10 s left was lost while backup was coming (`CriticalSurvivor.tickCondition`).
      - Fire spread onto the follower's tile, which the plan says can't happen.
      - Collapses left the follower on rubble, and could push one survivor onto another (`HazardManager.isWithRescuer`, `findFreeNeighbour`).
    - **Not seen in the real game yet:** the HELP card and the new aftershock rule.
15. **Shorter training text** (2026-11-16, a friend's playtest: "less words, the long paragraphs could be summarized"):
    - Every card is now one or two short lines saying what the thing is, then one line saying what to do. Every prompt is one line.
    - The training's text is about half as long as before (about 900 words to about 460).
    - The recharge times came off the role cards again; the HUD shows "recharging".
16. **Treat is seen working, and the training stops less** (2026-11-16, decisions 0030–0031, 103 tests pass):
    - **The dummy:** it has a practice timer (`TrainingDummy`: 20 s, counting from its test, never below 5 s). Treat adds 24 s and a bandage.
    - **Every Treat:** green crosses and "+N s" rise (`GamePanel.showHealing` and `drawHeals`), the timer flashes green, and the Medic kneels (`Rescuer.startKneel`).
    - **New hooks:**
      - `Tile.update`, `getPracticeSeconds` and `treat`;
      - `GameBoard.updateTiles`;
      - `Rescuer.getLastHelped`.
    - **Bug found while checking it in the game** (bug-hunter): the kneel cropped the wrong rows, and the Medic vanished. Sprite frames are stored flipped (y-down), so a frame's region starts at its bottom edge. Cropping now flips a copy back first. No other code crops frames.
    - **Six stops instead of about 11:**
      - one card for the three roles;
      - one card for timers and fire;
      - no "found by scent" or HELP card;
      - the hidden survivor moved to (11, 28), so the first sniff from the hall door finds them.
    - **Seen in the real game** (my own window, test save): the roles card, the dummy's timer (orange 20 s), "+24 s" with crosses and the bandage, and the kneel.
    - **Not seen in the game yet:** the merged timers and fire card, and the new hidden survivor spot.
17. **Who is alive, saved and lost, in words** (2026-11-16, decision 0032, 104 tests pass):
    - **Side panel:** "4 inside · 0 saved · 0 lost" (lost in red). A lost box is red with a cross and pulses for 2 s (`HudPanel.flashLost`).
    - **A death:** a red message for 5 s with the count ("…: 3 still alive inside", `Toast.alert`).
    - **End card and result screen:** they say why the level ended (`MissionReport.describeEnd`).
    - **Seen in the real game** (Level 1, standing still): the count line, the red box, the death message, and the result line "Too many were lost to save 3: 0 saved, 2 lost, 2 still inside". The end card flashed past between snapshots.
    - **Screenshots:** window capture (PrintWindow) came back all white this time, so I used a temporary in-game framebuffer dump. It has been removed (grep DIAG = 0).
    - **Noticed, not changed:** in Level 1 the fire reached a survivor nobody had found yet at 0:54. Worth a look in the balance test, which only checks until the first aftershock.
18. **Timers count by the second; fire extinguishers** (2026-11-16, decision 0033, 114 tests pass):
    - **Timers:** `TurnManager.getSecondsLeft` now takes off the time already gone in the current world tick. The seconds under a survivor count 114, 113, … instead of jumping 3 at a time, and still reach 0 exactly when they are lost. Seen in the game.
    - **Extinguishers:**
      - `ExtinguisherWall` (map `Z`, allowed on the border); walking into it gives the team an `Extinguisher`.
      - F sprays up to 3 fires in a line, stopping at walls and furniture, with a 4 s recharge. Q and F share a side-panel row.
      - There's a new `spray.wav`; every other sound came out byte-identical.
      - Placed at L1 (0,25), L2 (9,30), L3 (0,21) and (7,10), and the training (6,24). F works in training from the hall on.
      - Tests: `ExtinguisherTest`. `LevelBalanceTest` and `FurnitureAndWallsTest` now know `Z`.
    - **Seen in the game** (Level 1): the extinguisher on the wall, picking it up (empty bracket and message), a spray putting out 2 fires with puffs, "No fire in front of you", and the Q/F row.
    - **Not seen:** the training's line about the extinguisher, and How to Play's new rows.
19. **Walking stops when you let go** (2026-11-16, decision 0034, 118 tests pass):
    - **Cause:** a step commits to the next tile, and its slide (0.15 s, 0.30 s carrying) played out after the key came up. A probe measured up to 0.8 tile and 133 ms of glide. Each step also took 10 frames instead of 9 because of rounding.
    - **Fix:**
      - Steps take 0.10 s (0.20 s carrying).
      - The slide is eased out.
      - `Rescuer.finishSlide()` ends the slide within 0.04 s when the key comes up; only the picture hurries.
      - Leftover frame time carries into the next step.
      - From standing, a new direction held under 0.1 s only turns (`GamePanel.handleMovement`).
    - **Tests:** `MovementFeelTest` (pace, no glide, tapping no faster than holding, eased start).
    - **Seen in the game:** a 40 ms tap turned the Medic without stepping, and a 400 ms hold walked 4 tiles. The feel of the eased slide still needs a hand playtest.

20. **Friends' playtest notes** (2026-12-09, decisions 0035–0038, 120 tests pass). The user answered what each ambiguous note meant:
    - **Minimap top left** (0037): `MinimapCard` floats over the map view; the next-step card moved bottom right, above the message line. Both fade while you, the exit or the training marker is under them. The side panel keeps "ESC Pause".
    - **Falling rock downs the role** (0035): standing on a tile that falls is no longer 1 damage. Tip, How to Play and the training card say so.
    - **Backup walks real paths** (0036, supersedes 0020):
      - `logic.StretcherTeam` replaces the countdown: the team walks from the EXIT over floor only, still arriving in 10 s when the way is clear.
      - Rubble or fire stops them: they wait at it, you get one warning, and the tile pulses "BACKUP BLOCKED" (with an edge arrow off screen). The red survivor's badge reads "BLOCKED".
      - `ui.BackupTeam` only draws a team now. Tests: `StretcherTeamTest` (replaces `ui/BackupTeamTest`).
    - **Training** (0038): a bobbing yellow arrow over the current target (and over the EXIT when that's the goal), yellow edge arrows, one-line stop cards, and step lines of about 5 words.
    - **Seen in the game** (temporary screenshot hook, removed): the minimap top left in training and Level 1, fading over the exit; the next step bottom right; the one-line roles card; the yellow arrow over the dummy.
    - **Not seen in the game:** a blocked stretcher team, the "BLOCKED" badge and its orange marker, and a role downed by falling rock.

21. **Walking starts the moment you press** (2026-12-09, decision 0039, 122 tests pass). The user found movement delayed. A frame-by-frame probe in the real game found two causes:
    - **0034's turn-only tap** made every new direction wait 8 frames before stepping. It's removed: turn and step happen in the same frame.
    - **A fixed key order** (up > down > left > right): holding LEFT and pressing RIGHT kept walking left for 3 tiles. Now the key pressed last wins (`KeyboardInput.newestDown`).
    - **Probe after the fix:** each step starts on the first frame, and rolling from LEFT to RIGHT turns at once. New tests in `KeyboardInputTest`.

22. **Camera centred, training that shows keys** (2026-12-09, decisions 0040–0041, 122 tests pass). The user found training flat and confusing, and the screen awkward, with too much empty space:
    - **Camera** (0040): always centred on you, no edge stop, because starts are on the map edge. `Camera.follow(row, col)` lost its map-size parameters.
    - **Keycap prompts** (0041): `Tutorial.getKeyHint()`.
      - `[WASD] WALK` and `[2] ENGINEER` float over your head.
      - `[E] DUMMY` / `[Q] BACKUP` sit above the yellow arrow.
      - The bottom card has a big keycap, 16 px pixel text and a progress bar (the dots are gone).
    - **Side panel** (0041): training hides the aftershock and objectives and shows a step checklist at the bottom (`HudPanel.setTraining` / `refreshTraining`); levels show a KEYS strip there. `UiStyle.SUCCESS` is new.
    - **Locked keys stay locked** (the user's choice). (Training later became 14 steps: entry 23, decision 0042.)
    - **Seen in the game:** training steps 1–2 (checklist, both keycap prompts, the new card) and Level 1 (centred, KEYS strip).
    - **Not seen:** later training steps' prompts, and the chapter card over the head prompt at the first second (it fades).

23. **Training replanned as a guided path** (2026-12-09, decision 0042, 123 tests pass). The user found everything after the third survivor confusing, and the survivor cards came after "Walk into them":
    - **Card first:** a survivor's tag card shows as the step turns to them (through their door; for yellow, once the rubble is cleared), and the step's text waits for it. `Tutorial.update` works out the part after queueing cards.
    - **New chapter 4, Fire and aftershocks** (steps 8–10): walk into the extinguisher (fire card first), spray the corridor fire with F, then the drill. Standing on `DRILL_SPOT` (8,12) turns your tile and both sides orange (`TurnManager.startAftershockOn`, `HazardManager.planCollapsesAt`); step to SAFE. A role the rock downs is patched up (`Rescuer.recover`) with a "HIT BY FALLING ROCK" card.
    - **Chapter 5, the clock:** a "THE CLOCK STARTS" card points at the one sniff spot (9,8). Dig the rubble (10,8), and picking the survivor up opens gate 4 (6,10), the short way back to the EXIT. The aftershock while carrying is gone.
    - **Map:** tutorial.txt rows 6–12 are new (landing, corridor with fire, wide west end, one hidden room). Gate '4' is a new level letter.
    - **Nudge:** in training, standing still for 10 s on the same text glides the camera to the marker (if it's 4+ tiles away) and flashes the text yellow (`GamePanel.updateTrainingNudge`).
    - **Removed:** `startAftershockNear` / `planCollapsesNear` (unused).
    - **Seen in the game** (a temporary hook, now removed): green card then "Walk into them", fire card with the spread, extinguisher marker, [F] FIRE, STAND HERE, orange floor + SAFE, the clock card + SNIFF HERE.
    - **Not seen:** a by-hand play of all 14 steps, the 10 s nudge, being hit in the drill.

24. **Training steps get a moment to land** (2026-12-09, decision 0043, 123 tests pass). From the user's playtest of 23:
    - **Settle beat:** after each forward step, "DONE! plus what you learned" (`Tutorial.getDoneText`) shows for 2.2 s and stays up (`doneHeld`) until its card appears. A drill hit says "step off sooner". `GamePanel.refreshTraining` holds the next card and door pan until that beat, the chapter title and the big aftershock shake have finished. The warning rumble doesn't hold anything.
    - **No shake while a card or pan is up** (it used to stay frozen on until Enter).
    - **Walking:** 8 tiles walked, with "(3/8)" in the text; `onDirection` is gone.
    - **No cooldowns in training:** `Rescuer.clearCooldown()` every update.
    - **Green card at once:** it shows when the dog finds them, with no door pan or door line; then "Walk into them: they'll follow you."
    - **Carrying:** "Carry them out: you walk slower now."
    - **Drill:** no SAFE tile; the card and text say any tile that isn't orange is safe.
    - **Timed part:** the card is now "TIMED RESCUE: SOMEONE IS BURIED" and says what to do. Survivors only weaken once it has been read (`clockCardTaken`).
    - The camera glide is 0.8 s (was 0.6) and the chapter title shows for 1.5 s.
    - **Not seen in the game yet:** all of this was checked by tests only.

25. **A finished step freezes, then shows the next thing** (2026-12-09, decision 0044, 123 tests pass). This replaces 24's beat during which you could keep moving. The user wandered with nothing to do before the door pan came.
    - **The freeze:** a forward step freezes the game for 0.8 s, or 1.6 s when a chapter starts (the chapter title now shows for 1.0 s and fits inside). "DONE! …" shows and the aftershock shake plays out. This is a new branch in `GamePanel.update`, like the pan.
    - **After the freeze:** the door pan or card starts at once, otherwise the next line shows. `doneHeld` is gone.
    - **Doors that open partway through a step** (gate 4 on pick-up) pan at once.
    - **Not seen in the game yet:** checked by tests and a compile only.

26. **Slower walking, and a longer "DONE!" before a card** (2026-12-09, decision 0045, 123 tests pass).
    - **Walking:** 0.15 s a tile, 0.30 s carrying (was 0.10 and 0.20), because players overshot. LevelBalanceTest still passes; training's timed part needs 32 s of 75 s. `MovementFeelTest.theSlideStartsQuickly` now works out half a step from `STEP_DELAY`.
    - **"DONE!" before a card:** the freeze is 1.4 s when a card comes next (`DONE_BEFORE_CARD_SECONDS`, noted in 0044). "DONE! You can walk." was covered by the roles card before it could be read.

27. **Two movement bugs fixed** (2026-12-09, decision 0046, 126 tests pass; found with bug-hunter probes).
    - **Quick presses were lost:** a direction pressed during a 0.15 s step was only used if still held when the step ended, so W pressed while walking with A only turned you. The new `WalkKeys` (ui) keeps the newest press for the next step. `KeyboardInput.newestPressed` reads new presses without using them up.
    - **An extra step after a card:** freezes (the done freeze, cards, door pans, the end banner) skipped the slide tick, so the picture finished the step after Enter. `GamePanel.stopWalking()` and `Rescuer.settleSlide()` fix it.
    - **Tests:** `WalkKeysTest` (3).
    - **Not seen in the game yet.**

28. **Freezes explained, next target shown, comments trimmed** (2026-12-09, 126 tests pass).
    - **The freeze reads as lag:** the user called it a glitch. `GamePanel.showCentreCard` now shows "DONE!" and what was learned in the middle card (the chapter card) for exactly as long as the freeze.
    - **Unclear what to do after the green survivor:** the rubble is 14 tiles from the EXIT and no door opens. `lookAtNext`: after a forward step's freeze, if no door pan or focused card showed the way and the marker isn't well in view, the camera glides to it.
    - **Comments trimmed across all Java files:** comments now only explain why, with no history and no decision numbers inline. A checker proved only comments changed (code compared with comments stripped, against a snapshot).

## IN PROGRESS
Nothing half-done.

## DECISIONS MADE
- 0007: one rescuer on the map, switching role.
- 0008: triage types as subclasses, with trapped as a flag.
- 0009: backup arrives after a fixed countdown.
- 0010: start at the exit, survivors grouped in rooms.
- 0011: training gated step by step, calm until a timed final part.
- 0012: survivors block the way; walk into them to help.
- 0013: training points at one thing at a time and marks progress.
- 0014: stars for three separate goals.
- 0015: test each role's ability in the first room.
- 0016: our own pixel art in the angled view, with animation and furniture.
- 0017: survivors look like they need help (hurt poses, "!" bubble, damaged props).
- 0018: stars are the only grade (the points total is gone).
- 0019: one face, different gear for each role.
- 0020: the backup team is seen walking in, as a picture only.
- 0021: abilities show when and how far they work (scent range, cheap misses, dimmed keys).
- 0022: one marker per survivor, and fewer repeated messages.
- 0023: training merges related steps (17 to 11).
- 0024: Continue, and ask about training once (plus Options and a real pause menu).
- 0025: the training stops to explain each new thing; the dog test really finds someone.
- 0026: furniture reads as furniture (on the floor, tall pieces standing, bump names, fewer pieces).
- 0027: aftershocks only hurt whoever stands on a tile that falls.
- 0028: a level that can no longer be won ends at once.
- 0029: the training plays a real call for help (from the trapped survivor).
- 0030: Treat is seen working (dummy timer, "+N s", crosses, kneel).
- 0031: the training has fewer stops (6 cards).
- 0032: who is alive, saved and lost is said in words (side panel, death message, end reason).
- 0033: fire extinguishers hang on walls; F sprays a line of 3 (recharge only).
- 0034: walking stops when you let go (faster steps, quick finish, ease-out, tap to turn).
- 0035: a falling rock downs the role at once.
- 0036: the stretcher team walks real paths and waits at rubble or fire.
- 0037: minimap top left, next step bottom right.
- 0038: training: a yellow bobbing arrow and one-line cards.
- 0039: walking starts the moment you press (the newest key wins, no turn delay).
- 0040: the camera always keeps you in the middle.
- 0041: training shows the key where you look, and a step list in the side panel.
- 0042: training is a guided path: card first, one action per step, fire/extinguisher/aftershock practised (14 steps).
- 0043: training steps get a "DONE!" moment before the next card; no cooldowns in training; the clock waits for its card.
- 0044: a finished training step freezes for 0.8 s (1.6 s for a new chapter), then the door, card or next line shows at once.
- 0045: walking is a third slower: 0.15 s a tile (0.30 s carrying).
- 0046: a direction pressed during a step is kept for the next step; freezes leave the rescuer on their tile.
- Untested numbers (need a playtest, all marked *(tune)* in the plan):
  - targets 3 / 4 / 4 out of 4 / 5 / 6 survivors;
  - drain 1 / 2 / 3 points per tick (1 once stabilised);
  - help range 12 tiles, a call every 6 s.

## NEXT
1. **Playtest by hand:** the training's three practice steps, a full level to the result screen (stars filling in, NEW BEST, the tip), Level Select after finishing a level, the 30 s / 10 s warnings and the radio hint.
2. Tune the *(tune)* numbers from that playtest. Run `gradlew test` after any map edit, because `LevelBalanceTest` checks every level.
3. Sprites: playtest Levels 2 and 3 for readability (cracked floor, faced-tile outline, people covering the tile above). A carrying pose is the main missing piece. Watch whether the backup team walking through fire bothers anyone (decision 0020).
4. Merge `libgdx` into `main` when happy.

## READ FIRST
- `RESCUE_GRID_PLAN.md`: the "What changed in v4" box at the top, then sections 4.3, 4.4 and 5.
- `decisions/0007`–`0034`.

## GOTCHAS
- **Test runs and the real save:** the game reads `~/.prefs/rescuegrid`. Run with `RESCUEGRID_SAVE_DIR=<some folder>` so a test never changes the player's progress or opens in their fullscreen.
- **Building on this PC:** the `java` on PATH is a JRE 8, which can't compile. Use the Corretto JDK:
  `JAVA_HOME=/c/Users/PC/.jdks/corretto-22.0.2 ./gradlew test -Porg.gradle.java.installations.paths=C:/Users/PC/.jdks/corretto-22.0.2`
  (IntelliJ's Gradle JVM setting avoids this.)
- **Fire follows the level's seed only until the first aftershock warning.** Planning collapses uses the same `Random`, which makes the fire after that point vary. The 40-second fire test relies on this.
- **Level symbols:** `S` (serious), `m` (minor), `!` (critical) and `T` (trapped) are fixed survivors. The types of the `?` survivors come from `LevelData`'s `randomSurvivorTypes` string. `C` is cracked floor, not critical. `1` `2` `3` are training doors.
