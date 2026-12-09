package rescuegrid.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.RescueTeam;
import rescuegrid.model.Survivor;
import rescuegrid.model.rescuers.DogHandler;
import rescuegrid.model.rescuers.Medic;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.TrainingDummy;
import rescuegrid.model.survivors.CriticalSurvivor;

/**
 * Plays the training level the way a new player would, checking that each step
 * waits for its own action, that untaught keys and doors stay locked, that there
 * is always one thing marked to go to, that the clock only runs in the timed
 * part, and that running out of time there restarts the timed part. Walking is
 * done by teleporting (moveTo): the route isn't tested here.
 */
class TutorialTest {

    private static final double FRAME = 1.0 / 60;

    private GameBoard board;
    private TurnManager turns;
    private Tutorial tutorial;

    @BeforeEach
    void startTraining() {
        LevelData level = LevelData.forLevel(LevelData.TUTORIAL);
        board = new LevelLoader().load(level);
        turns = new TurnManager(board, new HazardManager(level), level);
        tutorial = new Tutorial();
        tutorial.begin(turns);
        assertEquals("TRAINING", level.getTitle());
    }

    @Test
    void theTrainingCanBeFinishedStepByStep() throws InvalidMoveException {
        playToTheTimedPart();

        // 11: the timed part: sniff from the marked spot; the clock starts once its card is read
        assertFalse(tutorial.isClockRunning(), "not before its card has been read (0043)");
        assertEquals(5, tutorial.getChapterNumber());
        assertEquals(java.util.List.of("TIMED RESCUE: SOMEONE IS BURIED"), drainLessons());
        tutorial.update(board, turns);
        assertTrue(tutorial.isClockRunning());
        assertArrayEquals(new int[] {9, 8}, tutorial.getMarker(board), "the spot in front of the rubble");
        assertEquals("SNIFF HERE", tutorial.getMarkerLabel());
        assertTrue(tutorial.canUseAbility("Scent"));
        assertFalse(tutorial.canUseAbility("Clear Rubble"), "no digging at random: the dog finds them first");
        switchTo(2);
        Rescuer dogHandler = board.getActiveRescuer();
        dogHandler.tick(dogHandler.getCooldownSeconds()); // the practice sniff (no time passes in this test)
        dogHandler.moveTo(9, 8);
        String found = dogHandler.specialAction(board); // from the marked spot the dog always reaches them
        assertTrue(found.contains("found"), found);
        tutorial.onAbility(dogHandler.getSpecialName());
        expectStep(12);
        assertTrue(tutorial.getPrompt().startsWith("The dog found them"), tutorial.getPrompt());
        assertTrue(drainLessons().isEmpty(), "no card: the bottom line says it");

        // 12: the Engineer clears the rubble in front of their room
        assertArrayEquals(new int[] {10, 8}, tutorial.getMarker(board), "the rubble to clear is marked");
        assertTrue(tutorial.canUseAbility("Clear Rubble"));
        switchTo(1);
        Rescuer engineer = board.getActiveRescuer();
        engineer.tick(engineer.getCooldownSeconds());
        engineer.moveTo(9, 8);
        engineer.setFacing(Direction.DOWN);
        engineer.specialAction(board);
        expectStep(13);

        // 13: pick them up: that opens the short way up to the EXIT; then carry them out
        Survivor hidden = board.getSurvivorAt(11, 10);
        assertArrayEquals(new int[] {11, 10}, tutorial.getMarker(board));
        assertFalse(board.getTile(6, 10).isWalkable(), "the way out waits until you carry them");
        engineer.moveTo(11, 9);
        hidden.reachedBy(engineer);
        tutorial.update(board, turns);
        assertTrue(board.getTile(6, 10).isWalkable());
        assertArrayEquals(new int[] {6, 10}, tutorial.takeDoorToShow(), "the camera shows the way out");
        assertTrue(tutorial.getPrompt().startsWith("Carry them through"), tutorial.getPrompt());
        engineer.moveTo(6, 10);
        tutorial.update(board, turns);
        assertNull(tutorial.getMarker(board), "carrying them: the game points at the EXIT instead");
        engineer.moveTo(1, 1);
        engineer.deliverAll();
        runFor(CriticalSurvivor.BACKUP_SECONDS + 1);
        expectStep(14);
        assertEquals(14, tutorial.getStepCount(), "a calm step each for fire, extinguisher and aftershock (0042)");
        assertTrue(turns.evacuate());
        assertTrue(turns.isSuccess());
    }

    /** Standing still in the drill: the rock downs the role, then training patches them up. */
    @Test
    void aRockInTheDrillIsForgiven() throws InvalidMoveException {
        playToTheDrill();
        Rescuer medic = board.getActiveRescuer();
        medic.moveTo(8, 12);
        tutorial.update(board, turns);
        drainLessons();
        runFor(TurnManager.WARNING_SECONDS + 0.5); // never steps off
        assertEquals(Rescuer.MAX_HEALTH, medic.getHealth(), "patched up");
        assertEquals(java.util.List.of("HIT BY FALLING ROCK", "TIMED RESCUE: SOMEONE IS BURIED"), drainLessons());
        assertEquals("DONE! Next time, step off sooner.", tutorial.getDoneText(10), "not 'the rock missed you'");
        expectStep(11);
    }

    /** The Medic's practice: the dummy counts down like a survivor, but never runs out. */
    @Test
    void theDummysTimerNeverRunsOut() {
        TrainingDummy dummy = new TrainingDummy(0, 0);
        dummy.update(1000);
        assertEquals(TrainingDummy.LOWEST_SECONDS, dummy.getPracticeSeconds(), 1e-9);
        assertFalse(tutorial.isDummyCounting(), "and it waits while you learn to walk");
    }

    @Test
    void theFireCardShowsFireSpreading() {
        int[] spread = tutorial.spreadFireDemo(board);
        assertTrue(spread != null && board.getTile(spread[0], spread[1]).isBurning(), "one more tile burns");
        assertNull(board.getSurvivorAt(spread[0], spread[1]), "never onto a person");
    }

    @Test
    void nothingWeakensOrCollapsesBeforeTheTimedPart() {
        runFor(90);
        for (Survivor survivor : board.getSurvivors()) {
            assertEquals(survivor.getMaxCondition(), survivor.getCondition());
        }
        assertFalse(turns.isAftershockComing());
        assertTrue(board.getTile(8, 17).isBurning(), "fire stays put");
        assertTrue(board.getTile(8, 16).isWalkable(), "and doesn't spread");
    }

    @Test
    void runningOutOfTimeRestartsTheTimedPart() throws InvalidMoveException {
        playToTheTimedPart();
        Survivor hidden = board.getSurvivorAt(11, 10);
        runFor(80);
        assertEquals(hidden.getMaxCondition(), hidden.getCondition(), "the clock waits for its card");
        drainLessons();
        runFor(80); // the serious survivor lasts 25 ticks = 75 s
        assertTrue(hidden.isLost());

        assertTrue(tutorial.retryIfLost(board));
        assertFalse(hidden.isLost());
        assertFalse(hidden.isRevealed());
        assertEquals(hidden.getMaxCondition(), hidden.getCondition());
        assertEquals(11, hidden.getRow());
        assertEquals(10, hidden.getCol());
        assertEquals(7, board.getActiveRescuer().getRow(), "back where the timed part started");
        assertEquals(12, board.getActiveRescuer().getCol());
        assertFalse(turns.isMissionOver(), "training doesn't fail: the timed part starts again");
        expectStep(11);
    }

    /** Steps 1 to 10, the calm part, ending as the Medic just off the drill's rubble. */
    private void playToTheTimedPart() throws InvalidMoveException {
        playToTheDrill();

        // 10: the aftershock drill: stand on the spot, the floor turns orange, step off
        assertArrayEquals(new int[] {8, 12}, tutorial.getMarker(board));
        assertEquals("STAND HERE", tutorial.getMarkerLabel());
        assertFalse(turns.isAftershockComing());
        Rescuer medic = board.getActiveRescuer();
        medic.moveTo(8, 12);
        tutorial.update(board, turns);
        assertTrue(turns.isAftershockComing());
        assertTrue(turns.willCollapse(8, 12), "the floor under you is orange");
        assertEquals(java.util.List.of("AFTERSHOCK!"), drainLessons());
        assertNull(tutorial.getMarker(board), "no one SAFE tile: anywhere off the orange floor is safe (0043)");
        assertTrue(tutorial.getPrompt().contains("anywhere"), tutorial.getPrompt());
        assertNull(tutorial.getKeyHint());
        assertFalse(tutorial.isClockRunning());
        medic.moveTo(7, 12);
        runFor(TurnManager.WARNING_SECONDS + 0.5);
        assertFalse(board.getTile(8, 12).isWalkable(), "the rock fell where you stood");
        assertFalse(medic.isDowned());
        expectStep(11);
        assertEquals("DONE! The rock missed you.", tutorial.getDoneText(10));
    }

    /** Steps 1 to 9: the calm rescues, then the fire is put out. */
    private void playToTheDrill() throws InvalidMoveException {
        playToTheHall();

        // 8: through the hall door to the fire card, then the extinguisher is marked
        assertEquals(4, tutorial.getChapterNumber());
        assertArrayEquals(new int[] {6, 26}, tutorial.takeDoorToShow());
        assertTrue(tutorial.getPrompt().startsWith("A door opened"), tutorial.getPrompt());
        assertFalse(tutorial.canUseExtinguisher());
        Rescuer medic = board.getActiveRescuer();
        medic.moveTo(6, 26);
        assertEquals(java.util.List.of("FIRE BLOCKS THE WAY"), drainLessons(), "the card before the step's text");
        assertArrayEquals(new int[] {6, 24}, tutorial.getMarker(board));
        assertEquals("EXTINGUISHER", tutorial.getMarkerLabel());
        medic.moveTo(7, 24);
        assertTrue(board.getTile(6, 24).takeExtinguisher()); // what GamePanel does when you walk into it
        board.getTeam().giveExtinguisher();
        expectStep(9);

        // 9: put the fire out: [F] at the fire
        assertTrue(tutorial.canUseExtinguisher());
        assertEquals("F", tutorial.getKeyHint());
        assertArrayEquals(new int[] {8, 17}, tutorial.getMarker(board));
        assertEquals("FIRE", tutorial.getMarkerLabel());
        medic.moveTo(8, 19);
        medic.setFacing(Direction.LEFT);
        assertEquals(2, board.getTeam().getExtinguisher().spray(board, medic).size(), "both fires in the line");
        expectStep(10);
        assertEquals("Dodge an aftershock", tutorial.getStepName(10));
    }

    /** Steps 1 to 7, ending as the Medic next to the critical survivor. */
    private void playToTheHall() throws InvalidMoveException {
        expectStep(1);
        assertEquals(1, tutorial.getChapterNumber());
        assertFalse(tutorial.canChangeRole());
        assertFalse(tutorial.canUseAbility("Clear Rubble"));
        assertFalse(tutorial.canUseAbility("Treat"));
        assertFalse(tutorial.canUseAbility("Scent"));
        assertFalse(tutorial.canCallBackup());
        assertNull(takeLessonTitle(), "no card while you learn to walk");
        assertFalse(board.getTile(3, 6).isWalkable(), "the first door starts closed");
        assertNull(tutorial.getMarker(board));

        // 1: walk eight tiles around the first room
        int[][] walk = {{2, 2}, {2, 3}, {2, 4}, {3, 4}, {3, 3}, {3, 2}, {3, 1}, {4, 1}};
        Rescuer walker = board.getActiveRescuer();
        tutorial.update(board, turns);
        for (int i = 0; i < walk.length; i++) {
            expectStep(1);
            assertTrue(tutorial.getPrompt().endsWith("(" + i + "/8)"), tutorial.getPrompt());
            walker.moveTo(walk[i][0], walk[i][1]);
        }
        expectStep(2);
        assertEquals("DONE! You can walk.", tutorial.getDoneText(1));

        // 2: the roles card, then the Medic treats the dummy
        assertEquals("ONE RESCUER, THREE ROLES", takeLessonTitle());
        assertFalse(tutorial.canChangeRole(), "no other roles until the Medic is tested");
        assertTrue(tutorial.canUseAbility("Treat"));
        assertFalse(tutorial.canUseAbility("Clear Rubble"));
        assertArrayEquals(new int[] {4, 4}, tutorial.getMarker(board), "the dummy");
        assertEquals("DUMMY", tutorial.getMarkerLabel());
        Rescuer medicPractising = board.getActiveRescuer();
        medicPractising.moveTo(4, 3);
        medicPractising.setFacing(Direction.RIGHT);
        TrainingDummy dummy = (TrainingDummy) board.getTile(4, 4);
        double before = dummy.getPracticeSeconds();
        assertTrue(medicPractising.specialAction(board).startsWith("Treated"));
        assertEquals(before + Medic.HEAL_SECONDS, dummy.getPracticeSeconds(), 1e-9, "Treat shows: its timer goes up");
        assertTrue(dummy.isBandaged(), "and it gets a bandage");
        assertTrue(medicPractising.isKneeling(), "the Medic kneels to treat");
        tutorial.onAbility(medicPractising.getSpecialName());
        expectStep(3);

        // 3: the Engineer: press 2, a card, then clear the practice rubble
        assertTrue(tutorial.canChangeRole());
        assertTrue(tutorial.canUseAbility("Clear Rubble"));
        assertFalse(tutorial.canUseAbility("Treat"));
        assertNull(tutorial.getMarker(board), "first press 2: the rubble is marked once you're the Engineer");
        assertTrue(tutorial.getPrompt().contains("press 2"), tutorial.getPrompt());
        assertEquals("2", tutorial.getKeyHint(), "a big [2] over your head (decision 0041)");
        assertTrue(tutorial.isRoleKeyHint());
        assertNull(takeLessonTitle(), "the Engineer's card waits until you are the Engineer");
        switchTo(1);
        assertNull(takeLessonTitle(), "no card per role: the roles card covered it (decision 0030)");
        assertArrayEquals(new int[] {5, 2}, tutorial.getMarker(board), "the practice rubble");
        assertTrue(tutorial.getPrompt().startsWith("Engineer:"), tutorial.getPrompt());
        Rescuer practising = board.getActiveRescuer();
        practising.moveTo(4, 2);
        practising.setFacing(Direction.DOWN);
        practising.specialAction(board);
        tutorial.onAbility(practising.getSpecialName());
        expectStep(4);

        // 4: the Dog Handler finds the green survivor through the taped door
        assertTrue(tutorial.canUseAbility("Scent"));
        assertFalse(tutorial.canUseAbility("Clear Rubble"));
        switchTo(2);
        assertNull(takeLessonTitle());
        assertArrayEquals(new int[] {3, 5}, tutorial.getMarker(board), "the spot by the taped door");
        assertEquals("SNIFF HERE", tutorial.getMarkerLabel());
        assertEquals("E", tutorial.getKeyHint(), "the key to press there");
        Rescuer sniffing = board.getActiveRescuer();
        String tooFar = sniffing.specialAction(board); // still where the Engineer cleared the rubble
        assertEquals("No scent within 8 steps. Search further in", tooFar);
        assertEquals(DogHandler.MISS_COOLDOWN_SECONDS, sniffing.getSpecialCooldown(), 1e-9,
                "a sniff that finds nobody only costs a short recharge");
        tutorial.onAbility(sniffing.getSpecialName());
        expectStep(4);
        assertTrue(tutorial.getPrompt().startsWith("Too far"), tutorial.getPrompt());
        sniffing.tick(DogHandler.MISS_COOLDOWN_SECONDS);
        sniffing.moveTo(3, 5);
        String found = sniffing.specialAction(board);
        assertTrue(found.contains("found 1 survivor"), found);
        tutorial.onAbility(sniffing.getSpecialName());
        Survivor minor = board.getSurvivorAt(4, 10);
        assertTrue(minor.isRevealed(), "the dog smelled them through the tape");
        expectStep(5);
        assertFalse(tutorial.canUseAbility("Treat"), "locked until the red survivor");

        // 5: the dog found them, so their card shows at once
        assertEquals(2, tutorial.getChapterNumber());
        assertTrue(board.getTile(3, 6).isWalkable(), "the first door opens");
        assertEquals("GREEN TAG: CAN WALK", takeLessonTitle(), "found: their card, no walking to the door first");
        assertNull(tutorial.takeDoorToShow(), "no separate look at the door: the card's camera shows it");
        assertFalse(tutorial.isShowingDoor(), "no door line in between: it only showed for a step");
        Rescuer medic = board.getActiveRescuer();

        // 5, continued: walk into them and lead them out
        assertTrue(tutorial.getPrompt().startsWith("Walk into"), tutorial.getPrompt());
        assertArrayEquals(new int[] {4, 10}, tutorial.getMarker(board));
        medic.moveTo(4, 9);
        minor.reachedBy(medic);
        expectStep(5);
        assertTrue(tutorial.getPrompt().startsWith("Lead them"), tutorial.getPrompt());
        assertNull(tutorial.getMarker(board), "leading them: the game points at the EXIT instead");
        medic.moveTo(1, 1);
        medic.deliverAll();
        expectStep(6);

        // 6: Engineer clears rubble, lifts the debris, then the serious survivor is carried out
        assertEquals(3, tutorial.getChapterNumber());
        assertArrayEquals(new int[] {3, 15}, tutorial.getMarker(board), "the rubble to clear is marked");
        assertTrue(tutorial.canUseAbility("Clear Rubble"));
        assertFalse(tutorial.canUseAbility("Treat"));
        switchTo(1);
        Rescuer engineer = board.getActiveRescuer();
        engineer.tick(engineer.getCooldownSeconds()); // the practice used it a moment ago (no time passes here)
        engineer.moveTo(3, 14);
        // Behind the rubble only the trapped survivor calls for HELP.
        boolean called = false;
        for (int frame = 0; frame < 8 * 60 && !called; frame++) {
            runFor(FRAME);
            for (Survivor caller : turns.getCallingSurvivors()) {
                assertTrue(caller.isTrapped(), "nobody else calls in training");
                called = true;
            }
        }
        assertTrue(called, "the call is heard for real");
        assertTrue(drainLessons().isEmpty(), "no card: the HELP bubble and the bottom line say it");
        engineer.setFacing(Direction.RIGHT);
        engineer.specialAction(board);
        tutorial.onAbility(engineer.getSpecialName());
        expectStep(6);
        assertEquals("YELLOW TAG: TRAPPED", takeLessonTitle(), "cleared: the card, before 'lift the debris'");
        assertEquals("TRAPPED", tutorial.getMarkerLabel());
        assertEquals("E", tutorial.getKeyHint());
        assertArrayEquals(new int[] {4, 20}, tutorial.getMarker(board), "then the trapped survivor is marked");
        assertEquals(0, engineer.getSpecialCooldown(), 1e-9, "no waiting to lift the debris in training (0043)");
        engineer.moveTo(4, 19);
        engineer.setFacing(Direction.RIGHT);
        engineer.specialAction(board); // lifts the debris
        expectStep(6);
        assertEquals("WALK INTO THEM", tutorial.getMarkerLabel());
        assertArrayEquals(new int[] {4, 20}, tutorial.getMarker(board), "free: now walk into them");
        assertFalse(board.getTile(3, 24).isWalkable(), "the critical survivor's room is still closed");
        Survivor trapped = board.getSurvivorAt(4, 20);
        trapped.reachedBy(engineer);
        tutorial.update(board, turns);
        assertTrue(tutorial.getPrompt().contains("slower"), "carrying slows you: the text says so");
        engineer.moveTo(1, 1);
        engineer.deliverAll();
        expectStep(7);

        // 7: the next door is shown, the Medic stabilises the critical survivor, Q calls backup
        assertTrue(board.getTile(3, 24).isWalkable(), "the critical survivor's room opens");
        assertArrayEquals(new int[] {3, 24}, tutorial.takeDoorToShow());
        assertFalse(tutorial.canCallBackup());
        switchTo(0);
        Rescuer medicAgain = board.getActiveRescuer();
        medicAgain.tick(medicAgain.getCooldownSeconds());
        medicAgain.moveTo(3, 24);
        assertEquals("RED TAG: CRITICAL", takeLessonTitle(), "through their door: the card first");
        assertArrayEquals(new int[] {4, 28}, tutorial.getMarker(board), "the critical survivor is marked");
        medicAgain.moveTo(4, 27);
        medicAgain.setFacing(Direction.RIGHT);
        medicAgain.specialAction(board);
        tutorial.onAbility(medicAgain.getSpecialName());
        expectStep(7);
        assertEquals("BACKUP", tutorial.getMarkerLabel());
        assertEquals("Q", tutorial.getKeyHint());
        assertTrue(tutorial.canCallBackup());
        assertFalse(tutorial.isClockRunning());
        medicAgain.callBackup(board);
        tutorial.onBackupCalled();
        expectStep(8);
        assertEquals("FIRE AND AFTERSHOCKS", tutorial.getChapterName());
    }

    private void switchTo(int role) throws InvalidMoveException {
        board.getTeam().switchTo(role);
        board.getTeam().tick(RescueTeam.GEAR_CHANGE_SECONDS);
        tutorial.update(board, turns); // GamePanel updates the tutorial every frame
    }

    private void runFor(double seconds) {
        double end = turns.getElapsedSeconds() + seconds;
        while (turns.getElapsedSeconds() < end) {
            turns.update(FRAME);
            turns.takeEvents();
            tutorial.update(board, turns);
        }
    }

    /** Every card waiting to be shown, by title. */
    private java.util.List<String> drainLessons() {
        tutorial.update(board, turns);
        java.util.List<String> titles = new java.util.ArrayList<>();
        for (Lesson lesson = tutorial.takeLesson(); lesson != null; lesson = tutorial.takeLesson()) {
            titles.add(lesson.getTitle());
        }
        return titles;
    }

    /** The next stop-and-read card's title, or null. */
    private String takeLessonTitle() {
        tutorial.update(board, turns);
        Lesson lesson = tutorial.takeLesson();
        return lesson == null ? null : lesson.getTitle();
    }

    private void expectStep(int number) {
        tutorial.update(board, turns);
        assertEquals(number, tutorial.getStepNumber(), tutorial.getPrompt());
    }
}
