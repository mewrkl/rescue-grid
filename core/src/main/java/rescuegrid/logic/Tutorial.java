package rescuegrid.logic;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.RescueTeam;
import rescuegrid.model.Survivor;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.ExtinguisherWall;
import rescuegrid.model.tiles.Fire;
import rescuegrid.model.tiles.Tile;

/**
 * The training level, one step at a time in five chapters. Each step asks for
 * one action and waits until the player has done it; keys not taught yet do
 * nothing, and taped-off doors (Barrier tiles) only open when their step comes.
 *
 * Steps before SEARCH are calm. From SEARCH the clock runs, once its card has
 * been read, and a survivor running out of time restarts the timed part.
 */
public class Tutorial {

    private static final int WALK = 0;
    private static final int TRY_MEDIC = 1;
    private static final int TRY_ENGINEER = 2;
    private static final int TRY_DOG = 3;
    private static final int GREEN = 4;       // walk into them, then lead them out
    private static final int YELLOW = 5;      // clear the rubble, lift the debris, carry them out
    private static final int RED = 6;         // the Medic stabilises them, Q calls backup
    private static final int GRAB = 7;        // take the extinguisher off the wall
    private static final int PUT_OUT = 8;
    private static final int DRILL = 9;       // the aftershock drill: stand on the spot, then step off
    private static final int SEARCH = 10;     // the clock starts here
    private static final int DIG = 11;
    private static final int BRING_OUT = 12;
    private static final int FINISH = 13;
    private static final int STEP_COUNT = 14;

    private static final int WALK_TILES = 8;    // walked before the roles card

    // RescueTeam's order, as LevelLoader adds the roles.
    private static final int MEDIC = 0;
    private static final int ENGINEER = 1;
    private static final int DOG_HANDLER = 2;
    private static final int CHANGING = -1; // putting on the next role's gear

    private static final int[] CHAPTER_STARTS = {WALK, GREEN, YELLOW, GRAB, SEARCH};
    private static final String[] CHAPTER_NAMES = {"MOVING AND ROLES", "RESCUING", "ENGINEER AND MEDIC",
        "FIRE AND AFTERSHOCKS", "SEARCH AGAINST THE CLOCK"};
    /** For the checklist in the side panel. */
    private static final String[] STEP_NAMES = {"Walk around", "Medic: treat", "Engineer: clear",
        "Dog Handler: sniff", "Lead a green survivor out", "Free and carry a yellow one", "Red: stabilise, call backup",
        "Grab the extinguisher", "Put out the fire", "Dodge an aftershock",
        "Sniff out who's hidden", "Dig them out", "Carry them out", "Leave by the EXIT"};
    private static final String[] DONE_TEXTS = {"DONE! You can walk.", "DONE! The Medic treats people.",
        "DONE! The Engineer clears rubble.", "DONE! The dog found someone.", "DONE! They walked out with you.",
        "DONE! Carried out safe.", "DONE! A stretcher team is coming.", "DONE! You have an extinguisher.",
        "DONE! The fire is out.", "DONE! The rock missed you.", "DONE! The dog smelled them.",
        "DONE! They're free.", "DONE! Rescued in time.", "DONE!"};

    private static final int ROOM_2_GATE = 1;
    private static final int CRITICAL_ROOM_GATE = 2;
    private static final int HALL_GATE = 3;
    private static final int WAY_OUT_GATE = 4;  // from the hall back up to the exit, opened while carrying
    private static final int DIG_REACH = 3;     // the rubble to clear is this close to the hidden survivor
    /** {row, col} in tutorial.txt: the middle of the hall's wide west end. */
    private static final int[] DRILL_SPOT = {8, 12};

    private int step;
    private int part;                    // where the player is inside a step that has several parts
    private int tilesWalked;
    private int lastRow;                 // the rescuer's tile at the last update, to count tiles walked
    private int lastCol;
    private int activeRole;              // MEDIC, ENGINEER, DOG_HANDLER or CHANGING, seen at the last update
    private boolean practisedClear;      // the first room's E tests
    private boolean practisedScent;
    private boolean practisedTreat;
    private boolean clearedRubble;
    private boolean treated;
    private boolean calledBackup;
    private boolean usedScent;
    private boolean drillPlanned;        // the drill's floor is orange: the aftershock is coming
    private boolean drillHit;            // the drill's rock caught a role (they were patched up)
    private boolean clockCardTaken;      // the timed part's card has been shown: the clock may start
    private boolean clockStarted;
    private boolean wayOutOpened;
    private Survivor focus;              // the survivor the current step is about
    private List<int[]> openedDoors;     // the doors of the gate that opened last
    private int[] doorToShow;            // the nearest of them, until the player walks through
    private boolean doorPanPending;      // the game should show the door with the camera
    // Where the timed part starts, for a retry.
    private int checkpointRow;
    private int checkpointCol;
    private int[][] hidingSpots;
    private final ArrayDeque<Lesson> lessons;
    private final EnumSet<Lesson.Picture> told;           // each lesson is shown once
    private int[] sniffSpot;                              // where the dog test reaches the next room

    public Tutorial() {
        this.step = WALK;
        this.part = 0;
        this.lastRow = -1;
        this.activeRole = MEDIC;
        this.openedDoors = new ArrayList<>();
        this.lessons = new ArrayDeque<>();
        this.told = EnumSet.noneOf(Lesson.Picture.class);
    }

    /** Called once when the training level starts: everything is calm. */
    public void begin(TurnManager turns) {
        turns.setSurvivorsWeaken(false);
        turns.setHazardsRunning(false);
        turns.setHelpCallsOn(false);
    }

    // ----- What the player is allowed to do -----

    /** The Medic is tested first, as the role you start as; changing role comes next. */
    public boolean canChangeRole() {
        return step >= TRY_ENGINEER;
    }

    /**
     * Each role's E works on its own test step in the first room, then again from
     * the step that uses it for real. abilityName is getSpecialName(). While
     * searching, the Engineer waits: the dog has to find who is behind the rubble first.
     */
    public boolean canUseAbility(String abilityName) {
        if (abilityName.equals("Clear Rubble")) {
            return step == TRY_ENGINEER || (step >= YELLOW && step != SEARCH);
        }
        if (abilityName.equals("Treat")) {
            return step == TRY_MEDIC || step >= RED;
        }
        if (abilityName.equals("Scent")) {
            return step == TRY_DOG || step >= SEARCH;
        }
        return false;
    }

    public boolean canUseExtinguisher() {
        return step >= PUT_OUT;
    }

    /** Q works once the red survivor has been stabilised. */
    public boolean canCallBackup() {
        return step > RED || (step == RED && treated);
    }

    // ----- What the player did (only counts on the step that asks for it) -----

    /** Called when a special action worked; abilityName is the rescuer's getSpecialName(). */
    public void onAbility(String abilityName) {
        if (step == TRY_ENGINEER && abilityName.equals("Clear Rubble")) {
            practisedClear = true;
        } else if (step == TRY_DOG && abilityName.equals("Scent")) {
            practisedScent = true;
        } else if (step == TRY_MEDIC && abilityName.equals("Treat")) {
            practisedTreat = true;
        } else if (step == YELLOW && abilityName.equals("Clear Rubble")) {
            clearedRubble = true;
        } else if (step == RED && abilityName.equals("Treat")) {
            treated = true;
        } else if (step == SEARCH && abilityName.equals("Scent")) {
            usedScent = true;
        }
    }

    public void onBackupCalled() {
        if (step == RED) {
            calledBackup = true;
        }
    }

    // ----- Moving through the steps -----

    /** Called every frame: moves on once the current step is done, and works out its part. */
    public void update(GameBoard board, TurnManager turns) {
        RescueTeam team = board.getTeam();
        activeRole = team.isChangingGear() ? CHANGING : team.getActiveIndex();
        countTilesWalked(board.getActiveRescuer());
        for (Rescuer member : team.getMembers()) {
            member.clearCooldown(); // E never needs to recharge in training
        }
        if (doorToShow != null && isOnAnOpenedDoor(board.getActiveRescuer())) {
            doorToShow = null; // they've gone through: point at the next thing
        }
        if (step == DRILL) {
            updateDrill(board, turns);
        }
        if (step == BRING_OUT && !wayOutOpened && board.getActiveRescuer().isCarrying()) {
            wayOutOpened = true;
            openGate(board, WAY_OUT_GATE); // the short way back up to the EXIT
        }
        while (step < FINISH && isDone(step, board, turns)) {
            step++;
            enter(step, board, turns);
        }
        follow(board, turns);
        queueLessons(board);
        part = partOf(board, turns); // after the cards: a step's text can wait for its card
        if (clockCardTaken && !clockStarted) {
            clockStarted = true;
            turns.setSurvivorsWeaken(true);
        }
    }

    private void countTilesWalked(Rescuer rescuer) {
        boolean moved = rescuer.getRow() != lastRow || rescuer.getCol() != lastCol;
        if (step == WALK && moved && lastRow >= 0) {
            tilesWalked++;
        }
        lastRow = rescuer.getRow();
        lastCol = rescuer.getCol();
    }

    /**
     * The drill: once the rescuer stands on the spot, the floor under them and on
     * both sides turns orange; any other tile is safe. If the rock still catches a
     * role, they are patched up and a card says what a real level would have cost.
     */
    private void updateDrill(GameBoard board, TurnManager turns) {
        Rescuer rescuer = board.getActiveRescuer();
        if (!drillPlanned && rescuer.getRow() == DRILL_SPOT[0] && rescuer.getCol() == DRILL_SPOT[1]) {
            List<int[]> spots = new ArrayList<>();
            for (int dc = -1; dc <= 1; dc++) {
                spots.add(new int[] {DRILL_SPOT[0], DRILL_SPOT[1] + dc});
            }
            turns.startAftershockOn(spots);
            drillPlanned = true;
            tell(Lesson.Picture.AFTERSHOCK, "AFTERSHOCK!",
                    "In 5 s the orange floor caves in and downs anyone on it. Any tile that isn't orange is safe.",
                    null, null);
        }
        if (drillPlanned && !turns.isAftershockComing()) {
            for (Rescuer member : board.getTeam().getMembers()) {
                if (member.isDowned()) {
                    member.recover();
                    drillHit = true;
                    tell(Lesson.Picture.ROCK, "HIT BY FALLING ROCK",
                            "In a level, that role is out for good. Here they're patched up.", null, null);
                }
            }
        }
    }

    // ----- Stop-and-read cards -----

    /** True if a card is waiting: the game should freeze and show it. */
    public boolean hasLesson() {
        return !lessons.isEmpty();
    }

    /** The next card to show, or null. Taking the timed part's card lets its clock start. */
    public Lesson takeLesson() {
        Lesson next = lessons.poll();
        if (next != null && next.getPicture() == Lesson.Picture.HIDDEN) {
            clockCardTaken = true;
        }
        return next;
    }

    private void tell(Lesson.Picture picture, String title, String body, int[] spot, String label) {
        if (told.add(picture)) {
            lessons.add(new Lesson(title, body, picture, spot, label));
        }
    }

    /**
     * Each card waits until the step turns to its subject: the green survivor's
     * once the dog has found them, the yellow one's once the rubble is cleared,
     * the red one's and the fire's once you're through their door.
     */
    private void queueLessons(GameBoard board) {
        if (step == TRY_MEDIC) {
            tell(Lesson.Picture.ROLES, "ONE RESCUER, THREE ROLES",
                    "1 Medic treats. 2 Engineer clears. 3 Dog sniffs.", null, null);
        }
        if (step == GREEN && focus != null) {
            introduce(board, focus, Lesson.Picture.MINOR, "GREEN TAG: CAN WALK",
                    "The dog found them behind the door. Walk into them and they follow you to the EXIT.",
                    "GREEN TAG");
        }
        if (step == YELLOW && clearedRubble && focus != null) {
            introduce(board, focus, Lesson.Picture.TRAPPED, "YELLOW TAG: TRAPPED",
                    "Pinned down. Engineer's E lifts the debris, then carry them.", "TRAPPED");
        }
        if (step == RED && focus != null && doorToShow == null) {
            introduce(board, focus, Lesson.Picture.CRITICAL, "RED TAG: CRITICAL",
                    "Can't be moved. Medic's E stabilises, then Q calls a stretcher.", "RED TAG");
        }
        if (step == GRAB && doorToShow == null) {
            tellAboutFire(board);
        }
    }

    /** A survivor's tag card: the camera goes to them, lit up so they show in the dark. */
    private void introduce(GameBoard board, Survivor survivor, Lesson.Picture picture, String title, String body,
            String label) {
        if (told.contains(picture)) {
            return;
        }
        survivor.reveal();
        lightUp(board, survivor.getRow(), survivor.getCol(), 1);
        tell(picture, title, body, new int[] {survivor.getRow(), survivor.getCol()}, label);
    }

    /** The fire card, with the camera sent to the fire (lit up so it can be seen in the dark). */
    private void tellAboutFire(GameBoard board) {
        if (told.contains(Lesson.Picture.FIRE)) {
            return;
        }
        int[] fire = firstFire(board);
        if (fire == null) {
            return;
        }
        lightUp(board, fire[0], fire[1], 2);
        tell(Lesson.Picture.FIRE, "FIRE BLOCKS THE WAY",
                "It spreads and burns anyone next to it. Grab the extinguisher.", fire, "FIRE");
    }

    private static void lightUp(GameBoard board, int row, int col, int radius) {
        for (int r = row - radius; r <= row + radius; r++) {
            for (int c = col - radius; c <= col + radius; c++) {
                if (board.inBounds(r, c)) {
                    board.getTile(r, c).markExplored();
                }
            }
        }
    }

    /**
     * The fire card's demonstration: fire takes one more floor tile next to it
     * (never one with a survivor or the rescuer on it). Returns where, or null.
     */
    public int[] spreadFireDemo(GameBoard board) {
        Rescuer rescuer = board.getActiveRescuer();
        Direction[] ways = {Direction.DOWN, Direction.UP, Direction.RIGHT, Direction.LEFT};
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                if (!board.getTile(row, col).isBurning()) {
                    continue;
                }
                for (Direction direction : ways) {
                    int r = row + direction.getRowChange();
                    int c = col + direction.getColChange();
                    boolean free = board.inBounds(r, c) && board.getTile(r, c).isFlammable()
                            && board.getSurvivorAt(r, c) == null
                            && !(r == rescuer.getRow() && c == rescuer.getCol());
                    if (free) {
                        board.replaceTile(r, c, new Fire(r, c));
                        return new int[] {r, c};
                    }
                }
            }
        }
        return null;
    }

    /** Inside a step: who it's about, once they can be named. */
    private void follow(GameBoard board, TurnManager turns) {
        if (step == GREEN && focus == null && countRevealed(board) > 0) {
            focus = firstSurvivor(board, true);
            turns.setHelpCallsOn(false);
        }
        if (step == YELLOW && focus == null) {
            focus = firstTrapped(board);
        }
    }

    /** Which part of a several-part step the player is on (0 = the first). */
    private int partOf(GameBoard board, TurnManager turns) {
        Rescuer rescuer = board.getActiveRescuer();
        switch (step) {
            case GREEN:
                if (focus == null || !told.contains(Lesson.Picture.MINOR)) {
                    return 0;                                         // through the door
                }
                return rescuer.isLeading() ? 2 : 1;                   // walk into them, then lead them out
            case YELLOW:
                if (!clearedRubble) {
                    return 0;                                         // clear the rubble
                }
                if (countTrapped(board) > 0) {
                    return 1;                                         // lift the debris
                }
                return rescuer.isCarrying() ? 3 : 2;                  // walk into them, then carry them out
            case RED:
                return treated ? 1 : 0;                               // treat, then Q
            case DRILL:
                return drillPlanned ? 1 : 0;                          // stand on the spot, then step off
            case SEARCH:
                return usedScent ? 1 : 0;                             // a sniff that missed: on the spot
            case BRING_OUT:
                return rescuer.isCarrying() ? 1 : 0;                  // pick them up, then carry them out
            default:
                return 0;
        }
    }

    private boolean isDone(int stepNumber, GameBoard board, TurnManager turns) {
        switch (stepNumber) {
            case WALK:
                return tilesWalked >= WALK_TILES;
            case TRY_ENGINEER:
                return practisedClear;
            case TRY_DOG:
                return practisedScent && countRevealed(board) > 0; // the dog really found someone
            case TRY_MEDIC:
                return practisedTreat;
            case GREEN:
                return board.getRescuedCount() >= 1;
            case YELLOW:
                return board.getRescuedCount() >= 2;
            case RED:
                return calledBackup;
            case GRAB:
                return board.getTeam().getExtinguisher() != null;
            case PUT_OUT:
                return firstFire(board) == null;
            case DRILL:
                return drillPlanned && !turns.isAftershockComing();
            case SEARCH:
                return usedScent && (focus == null || focus.isRevealed() || !focus.isWaiting());
            case DIG:
                return digTarget(board) == null;
            case BRING_OUT:
                return turns.isTargetReached();
            default:
                return false;
        }
    }

    /** What changes in the building when a step begins. */
    private void enter(int stepNumber, GameBoard board, TurnManager turns) {
        switch (stepNumber) {
            case GREEN:
                openGate(board, ROOM_2_GATE);
                // The green card's camera already shows them behind this door, so don't point at it.
                doorToShow = null;
                doorPanPending = false;
                turns.setHelpCallsOn(countRevealed(board) == 0); // the dog usually found them already
                focus = null;
                break;
            case YELLOW:
                focus = null;
                turns.setOnlyCaller(firstTrapped(board));
                turns.setHelpCallsOn(true);
                break;
            case RED:
                turns.setHelpCallsOn(false);
                turns.setOnlyCaller(null);
                openGate(board, CRITICAL_ROOM_GATE);
                focus = firstNeedingBackup(board);
                break;
            case GRAB:
                focus = null;
                openGate(board, HALL_GATE);
                break;
            case SEARCH:
                focus = firstSurvivor(board, false); // the one nobody has seen yet
                rememberCheckpoint(board);
                int[] spot = searchSpot(board);
                if (spot != null) {
                    lightUp(board, spot[0], spot[1], 1);
                }
                tell(Lesson.Picture.HIDDEN, "TIMED RESCUE: SOMEONE IS BURIED",
                        "They lose health every second from now. The dog (3) sniffs from the marked spot,"
                        + " then dig them out and carry them to the EXIT.", spot, "SNIFF HERE");
                break;
            default:
                break;
        }
    }

    /** Opens a gate and remembers its door nearest the player, to show it and point at it. */
    private void openGate(GameBoard board, int gate) {
        openedDoors = board.openGate(gate);
        Rescuer rescuer = board.getActiveRescuer();
        doorToShow = null;
        int best = Integer.MAX_VALUE;
        for (int[] door : openedDoors) {
            int distance = Math.abs(door[0] - rescuer.getRow()) + Math.abs(door[1] - rescuer.getCol());
            if (distance < best) {
                best = distance;
                doorToShow = door;
            }
        }
        if (doorToShow != null) {
            doorPanPending = true;
            // Light up the doorway so the camera has something to show in the dark.
            lightUp(board, doorToShow[0], doorToShow[1], 1);
        }
    }

    private boolean isOnAnOpenedDoor(Rescuer rescuer) {
        for (int[] door : openedDoors) {
            if (door[0] == rescuer.getRow() && door[1] == rescuer.getCol()) {
                return true;
            }
        }
        return false;
    }

    /** Where everyone is when the timed part starts. */
    private void rememberCheckpoint(GameBoard board) {
        Rescuer rescuer = board.getActiveRescuer();
        checkpointRow = rescuer.getRow();
        checkpointCol = rescuer.getCol();
        List<Survivor> survivors = board.getSurvivors();
        hidingSpots = new int[survivors.size()][];
        for (int i = 0; i < survivors.size(); i++) {
            Survivor survivor = survivors.get(i);
            hidingSpots[i] = new int[] {survivor.getRow(), survivor.getCol()};
        }
    }

    /**
     * In the timed part, a survivor who ran out of time sends everything back to
     * the start of the timed part. Returns true if that just happened.
     */
    public boolean retryIfLost(GameBoard board) {
        if (step < SEARCH || board.getLostCount() == 0) {
            return false;
        }
        List<Survivor> survivors = board.getSurvivors();
        for (int i = 0; i < survivors.size(); i++) {
            if (survivors.get(i).isLost()) {
                survivors.get(i).resetForRetry(hidingSpots[i][0], hidingSpots[i][1]);
            }
        }
        board.getActiveRescuer().moveTo(checkpointRow, checkpointCol);
        usedScent = false;
        doorToShow = null;
        step = SEARCH;
        return true;
    }

    // ----- What to point at -----

    /**
     * Training wants the camera to show a door that just opened. Returns it once
     * ({row, col}), then null until the next door opens.
     */
    public int[] takeDoorToShow() {
        if (!doorPanPending) {
            return null;
        }
        doorPanPending = false;
        return doorToShow;
    }

    /**
     * Where the yellow arrow points ({row, col}): a door that just opened, else
     * what this step is about. Null while leading or carrying, when the EXIT is marked.
     */
    public int[] getMarker(GameBoard board) {
        if (doorToShow != null) {
            return doorToShow;
        }
        switch (step) {
            case TRY_ENGINEER: // marked once they are the Engineer: first the key, then the target
                return activeRole == ENGINEER ? nearest(board, true) : null;
            case TRY_MEDIC:
                return activeRole == MEDIC ? nearest(board, false) : null;
            case TRY_DOG:
                return activeRole == DOG_HANDLER ? sniffSpot(board) : null;
            case GREEN:
                return part == 1 ? focusSpot() : null;
            case YELLOW:
                return part == 0 ? firstRubble(board) : part == 3 ? null : focusSpot();
            case RED:
                return focusSpot();
            case GRAB:
                return extinguisherSpot(board);
            case PUT_OUT:
                return firstFire(board);
            case DRILL:
                return drillPlanned ? null : DRILL_SPOT; // then the orange floor shows where not to be
            case SEARCH:
                return searchSpot(board);
            case DIG:
                return digTarget(board);
            case BRING_OUT:
                return part == 0 ? focusSpot() : null;
            default:
                return null;
        }
    }

    private int[] focusSpot() {
        return focus != null && focus.isWaiting() ? new int[] {focus.getRow(), focus.getCol()} : null;
    }

    /** The word shown with the marker; the key to press there is drawn beside it (getKeyHint). */
    public String getMarkerLabel() {
        if (doorToShow != null) {
            return "OPEN DOOR";
        }
        switch (step) {
            case TRY_ENGINEER:
            case DIG:
                return "RUBBLE";
            case TRY_MEDIC:
                return "DUMMY";
            case TRY_DOG:
            case SEARCH:
                return "SNIFF HERE";
            case YELLOW:
                return part == 0 ? "RUBBLE" : part == 1 ? "TRAPPED" : "WALK INTO THEM";
            case RED:
                return part == 0 ? "TREAT" : "BACKUP";
            case GRAB:
                return "EXTINGUISHER";
            case PUT_OUT:
                return "FIRE";
            case DRILL:
                return "STAND HERE";
            default:
                return "WALK INTO THEM";
        }
    }

    /** True while a door is being pointed out (calls for help wait until the player is through). */
    public boolean isShowingDoor() {
        return doorToShow != null;
    }

    // ----- What to show on the training card -----

    /**
     * The key to press next: a role key ("1", "2", "3") when the step needs another
     * role first, "E", "Q" or "F" for the action, "WASD" for walking, or null when
     * walking into something is next.
     */
    public String getKeyHint() {
        if (doorToShow != null) {
            return null;
        }
        switch (step) {
            case WALK:
                return "WASD";
            case TRY_MEDIC:
                return activeRole != MEDIC ? "1" : "E";
            case TRY_ENGINEER:
                return activeRole != ENGINEER ? "2" : "E";
            case TRY_DOG:
                return activeRole != DOG_HANDLER ? "3" : "E";
            case YELLOW:
                if (part == 0) {
                    return activeRole != ENGINEER ? "2" : "E";
                }
                return part == 1 ? "E" : null;
            case RED:
                if (part == 0) {
                    return activeRole != MEDIC ? "1" : "E";
                }
                return "Q";
            case PUT_OUT:
                return "F";
            case SEARCH:
                return activeRole != DOG_HANDLER ? "3" : "E";
            case DIG:
                return activeRole != ENGINEER ? "2" : "E";
            default:
                return null;
        }
    }

    /** True if getKeyHint() is a role key: shown over the rescuer's head, not at the target. */
    public boolean isRoleKeyHint() {
        String key = getKeyHint();
        return "1".equals(key) || "2".equals(key) || "3".equals(key);
    }

    /** The step's name for the checklist, 1-based. */
    public String getStepName(int stepNumber) {
        return STEP_NAMES[stepNumber - 1];
    }

    /** The chapter's name, 1-based. */
    public String getChapterName(int chapter) {
        return CHAPTER_NAMES[chapter - 1];
    }

    public String getPrompt() {
        if (doorToShow != null) {
            return step == BRING_OUT ? "Carry them through the open door." : "A door opened. Walk through it.";
        }
        switch (step) {
            case WALK:
                return "Walk around with W A S D (" + tilesWalked + "/" + WALK_TILES + ")";
            case TRY_MEDIC:
                if (activeRole != MEDIC) {
                    return "Press 1: Medic.";
                }
                return "Medic: face the dummy, press E.";
            case TRY_ENGINEER:
                if (activeRole != ENGINEER) {
                    return "Next, press 2: Engineer.";
                }
                return "Engineer: face the rubble, press E.";
            case TRY_DOG:
                if (activeRole != DOG_HANDLER) {
                    return "Next, press 3: Dog Handler.";
                }
                if (practisedScent) {
                    return "Too far. Stand on the spot.";
                }
                return "Dog Handler: stand on the spot, E.";
            case GREEN:
                if (part == 0) {
                    return "Follow the HELP.";
                }
                if (part == 1) {
                    return "Walk into them: they'll follow you.";
                }
                return "Lead them to the EXIT.";
            case YELLOW:
                if (part == 0) {
                    return "Engineer (2): clear the rubble.";
                }
                if (part == 1) {
                    return "Face them, E lifts the debris.";
                }
                if (part == 3) {
                    return "Carry them out: you walk slower now.";
                }
                return "Walk into them to pick them up.";
            case RED:
                if (part == 0) {
                    return "Medic (1): face them, press E.";
                }
                return "Stabilised! Press Q for backup.";
            case GRAB:
                return "Walk into the extinguisher.";
            case PUT_OUT:
                return "Face the fire, press F to spray it.";
            case DRILL:
                if (part == 0) {
                    return "Stand on the spot: a quake drill.";
                }
                return "Off the orange: anywhere else!";
            case SEARCH:
                if (part == 1) {
                    return "Not here. Stand on the spot, E.";
                }
                return "Dog (3): stand on the spot, press E.";
            case DIG:
                return "The dog found them! Now clear it.";
            case BRING_OUT:
                if (part == 0) {
                    return "Walk into them to pick them up.";
                }
                return "Carry them to the EXIT, fast!";
            default:
                return "All safe! Step onto the EXIT.";
        }
    }

    /** The training dummy's practice timer runs from the Medic's test on, not while learning to walk. */
    public boolean isDummyCounting() {
        return step >= TRY_MEDIC;
    }

    /** True from the moment survivors start to weaken: once the timed part's card has been read. */
    public boolean isClockRunning() {
        return clockStarted;
    }

    /** Shown briefly once a step (1-based) is finished. */
    public String getDoneText(int stepNumber) {
        if (stepNumber - 1 == DRILL && drillHit) {
            return "DONE! Next time, step off sooner.";
        }
        return DONE_TEXTS[stepNumber - 1];
    }

    /** 1-based, for "STEP 3 / 14". */
    public int getStepNumber() {
        return step + 1;
    }

    public int getStepCount() {
        return STEP_COUNT;
    }

    /** 1-based chapter of a 1-based step number. */
    public int getChapterOf(int stepNumber) {
        int chapter = 0;
        for (int i = 0; i < CHAPTER_STARTS.length; i++) {
            if (stepNumber - 1 >= CHAPTER_STARTS[i]) {
                chapter = i;
            }
        }
        return chapter + 1;
    }

    public int getChapterNumber() {
        return getChapterOf(getStepNumber());
    }

    public int getChapterCount() {
        return CHAPTER_STARTS.length;
    }

    public String getChapterName() {
        return CHAPTER_NAMES[getChapterNumber() - 1];
    }

    // ----- Helpers -----

    private int countRevealed(GameBoard board) {
        int count = 0;
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isRevealed()) {
                count++;
            }
        }
        return count;
    }

    private int countTrapped(GameBoard board) {
        int count = 0;
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isTrapped()) {
                count++;
            }
        }
        return count;
    }

    /** The first waiting survivor that has (or hasn't) been seen; null if none. */
    private Survivor firstSurvivor(GameBoard board, boolean revealed) {
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isWaiting() && survivor.isRevealed() == revealed) {
                return survivor;
            }
        }
        return null;
    }

    private Survivor firstTrapped(GameBoard board) {
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isTrapped()) {
                return survivor;
            }
        }
        return null;
    }

    private Survivor firstNeedingBackup(GameBoard board) {
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isWaiting() && survivor.needsBackup()) {
                return survivor;
            }
        }
        return null;
    }

    /** The first burning tile, row by row; null once every fire is out. */
    private static int[] firstFire(GameBoard board) {
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                if (board.getTile(row, col).isBurning()) {
                    return new int[] {row, col};
                }
            }
        }
        return null;
    }

    private static int[] extinguisherSpot(GameBoard board) {
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                if (board.getTile(row, col) instanceof ExtinguisherWall) {
                    return new int[] {row, col};
                }
            }
        }
        return null;
    }

    /**
     * The first room's practice target nearest the rescuer: rubble (clearable)
     * or the dummy (treatable). Null if there is none.
     */
    private int[] nearest(GameBoard board, boolean rubble) {
        Rescuer rescuer = board.getActiveRescuer();
        int[] best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                Tile tile = board.getTile(row, col);
                boolean wanted = rubble ? tile.isClearable() : tile.isTreatable();
                int distance = Math.abs(row - rescuer.getRow()) + Math.abs(col - rescuer.getCol());
                if (wanted && distance < bestDistance) {
                    bestDistance = distance;
                    best = new int[] {row, col};
                }
            }
        }
        return best;
    }

    /**
     * The dog test's spot: the floor beside the first taped door (gate 1), on the
     * player's side, nearest the rescuer. From there the green survivor is
     * within the scent's 8 steps.
     */
    private int[] sniffSpot(GameBoard board) {
        if (sniffSpot != null) {
            return sniffSpot;
        }
        Rescuer rescuer = board.getActiveRescuer();
        int bestDistance = Integer.MAX_VALUE;
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                if (!board.getTile(row, col).opensWithGate(ROOM_2_GATE)) {
                    continue;
                }
                for (Direction direction : Direction.values()) {
                    int r = row + direction.getRowChange();
                    int c = col + direction.getColChange();
                    if (!board.inBounds(r, c) || !board.getTile(r, c).isWalkable()) {
                        continue;
                    }
                    int distance = Math.abs(r - rescuer.getRow()) + Math.abs(c - rescuer.getCol());
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        sniffSpot = new int[] {r, c};
                    }
                }
            }
        }
        return sniffSpot;
    }

    /**
     * The timed part's sniff spot: the floor in front of the rubble that hides the
     * survivor, on the hall's side (the neighbour farthest from them). From there
     * the dog always reaches them.
     */
    private int[] searchSpot(GameBoard board) {
        int[] rubble = digTarget(board);
        if (rubble == null) {
            return null;
        }
        int[] best = null;
        int bestDistance = -1;
        for (Direction direction : Direction.values()) {
            int r = rubble[0] + direction.getRowChange();
            int c = rubble[1] + direction.getColChange();
            if (!board.inBounds(r, c) || !board.getTile(r, c).isWalkable()) {
                continue;
            }
            int distance = Math.abs(r - focus.getRow()) + Math.abs(c - focus.getCol());
            if (distance > bestDistance) {
                bestDistance = distance;
                best = new int[] {r, c};
            }
        }
        return best;
    }

    private int[] firstRubble(GameBoard board) {
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                if (board.getTile(row, col).isClearable()) {
                    return new int[] {row, col};
                }
            }
        }
        return null;
    }

    /** The rubble closest to the hidden survivor (within DIG_REACH), or null once it's cleared. */
    private int[] digTarget(GameBoard board) {
        if (focus == null || !focus.isWaiting()) {
            return null;
        }
        int[] best = null;
        int bestDistance = DIG_REACH + 1;
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                int distance = Math.abs(row - focus.getRow()) + Math.abs(col - focus.getCol());
                if (distance < bestDistance && board.getTile(row, col).isClearable()) {
                    bestDistance = distance;
                    best = new int[] {row, col};
                }
            }
        }
        return best;
    }
}
