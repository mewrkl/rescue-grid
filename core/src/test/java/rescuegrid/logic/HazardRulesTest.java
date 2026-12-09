package rescuegrid.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.Survivor;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.survivors.CriticalSurvivor;
import rescuegrid.model.tiles.CrackedFloor;

/**
 * Bugs found by a bug hunt after the Medic bug (2026-11-16): rules that forgot
 * about the survivor following you, the stretcher team, or a level already lost.
 */
class HazardRulesTest {

    private static GameBoard parse(String... rows) {
        return new LevelLoader().parse(rows);
    }

    /** Decisions 0027 and 0035: stepping off the orange tiles keeps you safe; staying on them downs the role. */
    @Test
    void anAftershockOnlyDownsWhoeverStandsOnATileThatFalls() {
        GameBoard board = parse("#######", "#XP...#", "#..C..#", "#######");
        Rescuer rescuer = board.getActiveRescuer();
        rescuer.moveTo(1, 5);
        HazardManager hazards = new HazardManager(1L, 0.0);
        hazards.triggerAftershock(board, new ArrayList<>());
        assertEquals(Rescuer.MAX_HEALTH, rescuer.getHealth(), "safe floor: no damage");

        GameBoard cracked = parse("#######", "#XP...#", "#..C..#", "#######");
        Rescuer onIt = cracked.getActiveRescuer();
        onIt.moveTo(2, 3);
        new HazardManager(1L, 0.0).triggerAftershock(cracked, new ArrayList<>());
        assertTrue(onIt.isDowned(), "on the cracked floor: falling rock downs the role (decision 0035)");
        assertTrue(cracked.getTile(onIt.getRow(), onIt.getCol()).isWalkable(), "and pushed off the rubble");
    }

    @Test
    void fireNeverSpreadsUnderTheSurvivorFollowingYou() throws InvalidMoveException {
        GameBoard board = parse("#######", "#XPm..#", "#..F..#", "#######");
        Rescuer rescuer = board.getActiveRescuer();
        Survivor green = board.getSurvivorAt(1, 3);
        green.reachedBy(rescuer);
        rescuer.moveTo(1, 3);
        rescuer.moveTo(1, 4); // the follower is now right above the fire
        new HazardManager(1L, 1.0).spreadFire(board, new ArrayList<>());
        assertFalse(board.getTile(green.getRow(), green.getCol()).isBurning(), "no fire under them");
        assertTrue(green.isFollowing());
    }

    @Test
    void aCollapseMovesTheFollowerOffTheRubble() throws InvalidMoveException {
        GameBoard board = parse("##########", "#XP......#", "#.m......#", "#........#", "##########");
        Rescuer rescuer = board.getActiveRescuer();
        rescuer.moveTo(1, 2);
        rescuer.setFacing(Direction.DOWN);
        Survivor green = board.getSurvivorAt(2, 2);
        green.reachedBy(rescuer);
        rescuer.moveTo(2, 2);
        rescuer.moveTo(2, 3);
        rescuer.moveTo(2, 4); // the follower is at (2, 3)
        board.replaceTile(2, 3, new CrackedFloor(2, 3));
        new HazardManager(1L, 0.0).triggerAftershock(board, new ArrayList<>());
        assertTrue(board.getTile(green.getRow(), green.getCol()).isWalkable(), "not left standing on rubble");
        assertTrue(green.isFollowing());
    }

    @Test
    void someonePushedByACollapseNeverLandsOnAnotherSurvivor() {
        GameBoard board = parse("######", "##m###", "##C###", "#X#PS#", "######");
        Survivor pushed = board.getSurvivorAt(3, 4);
        pushed.moveTo(2, 2); // waiting on the cracked floor; the only way off is where the other one lies
        new HazardManager(1L, 0.0).triggerAftershock(board, new ArrayList<>());
        int onTheTile = 0;
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isWaiting() && survivor.getRow() == 1 && survivor.getCol() == 2) {
                onTheTile++;
            }
        }
        assertEquals(1, onTheTile);
    }

    /** "Backup is on the way. You can keep searching" must be true, even with little time left. */
    @Test
    void aRedSurvivorDoesNotRunOutOfTimeWhileBackupIsComing() throws InvalidMoveException {
        GameBoard board = parse("#######", "#XP!..#", "#######");
        Survivor red = board.getSurvivorAt(1, 3);
        Rescuer medic = board.getActiveRescuer();
        medic.setFacing(Direction.RIGHT);
        medic.specialAction(board);
        while (red.getTicksLeft() > 2) { // 6 s left, backup takes 10 s
            red.tickCondition();
        }
        red.callBackup();
        LevelData level = LevelData.forLevel(1);
        TurnManager turns = new TurnManager(board, new HazardManager(1L, 0.0), level);
        for (double t = 0; t < CriticalSurvivor.BACKUP_SECONDS + 1; t += 0.05) {
            turns.update(0.05); // the stretcher team walks in (logic.StretcherTeam)
        }
        assertFalse(red.isLost());
        assertTrue(red.isRescued(), "the stretcher team got them out");
    }

    @Test
    void aLevelEndsAsSoonAsTheTargetCanNoLongerBeReached() {
        GameBoard board = parse("#########", "#XPmmmm.#", "#########");
        LevelData level = LevelData.forLevel(1); // target 3 of these 4
        TurnManager turns = new TurnManager(board, new HazardManager(level), level);
        board.getSurvivors().get(0).markLost();
        assertFalse(turns.isMissionOver(), "3 can still be saved");
        board.getSurvivors().get(1).markLost();
        assertTrue(turns.isMissionOver(), "only 2 left: the level is lost, so it ends");
        assertFalse(turns.isSuccess());
    }

    @Test
    void trainingNeverEndsEarlyWhenSomeoneIsLost() {
        LevelData level = LevelData.forLevel(LevelData.TUTORIAL);
        GameBoard board = new LevelLoader().load(level);
        TurnManager turns = new TurnManager(board, new HazardManager(level), level);
        board.getSurvivors().get(0).markLost();
        board.getSurvivors().get(1).markLost();
        assertFalse(turns.isMissionOver(), "training restarts its timed part instead");
    }
}
