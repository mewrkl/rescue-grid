package rescuegrid.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.Survivor;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.survivors.CriticalSurvivor;
import rescuegrid.model.tiles.Floor;

/**
 * The stretcher team (decisions 0020, 0036): E and Q know when they can act, and
 * backup walks only where you could, arrives on time with a clear way, and
 * waits for you at rubble or fire.
 */
class StretcherTeamTest {

    private static final double FRAME = 0.05;

    private final LevelLoader loader = new LevelLoader();

    /** Exit top-left; a wall with one gap; the red survivor behind it, next to a desk. */
    private GameBoard board() {
        return loader.parse(new String[] {
            "#########",
            "#XP.#...#",
            "#...#.!k#",
            "#.......#",
            "#########",
        });
    }

    /** Stabilises the red survivor at (row, col) and radios for backup. */
    private static Survivor callBackupFor(GameBoard board, int row, int col) throws InvalidMoveException {
        Survivor red = board.getSurvivorAt(row, col);
        red.treat(0);
        red.callBackup();
        return red;
    }

    private static void run(StretcherTeam team, GameBoard board, double seconds, List<GameEvent> events) {
        for (double t = 0; t < seconds; t += FRAME) {
            team.update(board, FRAME, events);
        }
    }

    @Test
    void qAndEAreOnlyReadyWhenTheyCanDoSomething() throws InvalidMoveException {
        GameBoard board = board();
        Rescuer medic = board.getRescuers().get(0);
        Rescuer engineer = board.getRescuers().get(1);
        Survivor red = board.getSurvivorAt(2, 6);
        medic.moveTo(3, 6);
        medic.setFacing(Direction.LEFT);
        assertFalse(medic.hasSpecialTarget(board), "facing empty floor: nothing to treat");
        medic.setFacing(Direction.UP);
        assertTrue(medic.hasSpecialTarget(board), "facing the red survivor");
        assertFalse(medic.canCallBackup(board), "not stabilised yet");
        medic.specialAction(board);
        assertTrue(medic.canCallBackup(board), "stabilised: Q is ready");
        medic.callBackup(board);
        assertFalse(medic.canCallBackup(board), "already on the way");
        assertTrue(red.isBackupComing());

        engineer.moveTo(3, 6);
        engineer.setFacing(Direction.UP);
        assertFalse(engineer.hasSpecialTarget(board), "no rubble and nobody trapped");
    }

    @Test
    void withAClearWayTheyArriveOnTimeWalkingOnlyOnFloorThenCarryThemOut() throws InvalidMoveException {
        GameBoard board = board();
        Survivor red = callBackupFor(board, 2, 6);
        StretcherTeam team = new StretcherTeam(board, red, 1, 1);
        List<GameEvent> events = new ArrayList<>();

        for (double t = 0; t < CriticalSurvivor.BACKUP_SECONDS - 0.2; t += FRAME) {
            team.update(board, FRAME, events);
            double[] front = team.getFront();
            int row = (int) Math.round(front[0]);
            int col = (int) Math.round(front[1]);
            assertTrue(board.getTile(row, col).isWalkable(), "never on a wall or the desk: " + row + "," + col);
        }
        assertFalse(red.isRescued(), "not quite yet");
        run(team, board, 0.4, events);
        assertTrue(red.isRescued(), "on the stretcher at 10 s");
        assertTrue(events.stream().anyMatch(e -> e.getType() == GameEvent.Type.BACKUP_ARRIVED));

        run(team, board, 20, events);
        assertTrue(team.isDone(), "carried out by the EXIT, and gone");
    }

    @Test
    void rubbleInTheWayStopsThemUntilItIsCleared() throws InvalidMoveException {
        GameBoard board = loader.parse(new String[] {
            "#########",
            "#XP.R.!.#",
            "#########",
        });
        Survivor red = callBackupFor(board, 1, 6);
        StretcherTeam team = new StretcherTeam(board, red, 1, 1);
        List<GameEvent> events = new ArrayList<>();

        run(team, board, 30, events);
        assertFalse(red.isRescued(), "they never walk through rubble");
        assertTrue(team.isBlocked());
        assertArrayEquals(new int[] {1, 4}, team.getBlocker(), "it points at the rubble");
        assertArrayEquals(new double[] {1, 3}, team.getFront(), "waiting right in front of it");
        assertEquals(-1, team.getSecondsToArrive(), "no countdown while blocked");
        assertEquals(1, events.stream().filter(e -> e.getType() == GameEvent.Type.BACKUP_BLOCKED).count(),
                "you are told once");

        board.replaceTile(1, 4, new Floor(1, 4)); // the Engineer clears it
        run(team, board, 3, events);
        assertTrue(red.isRescued(), "on their way again as soon as it is clear");
        assertNull(team.getBlocker());
    }

    @Test
    void fireInTheWayStopsThemAndTheyTakeAWayRoundIfThereIsOne() throws InvalidMoveException {
        GameBoard blocked = loader.parse(new String[] {
            "#########",
            "#XP.F.!.#",
            "#########",
        });
        Survivor red = callBackupFor(blocked, 1, 6);
        StretcherTeam team = new StretcherTeam(blocked, red, 1, 1);
        List<GameEvent> events = new ArrayList<>();
        run(team, blocked, 30, events);
        assertFalse(red.isRescued(), "they never walk through fire");
        assertTrue(events.get(0).getMessage().contains("fire"), events.get(0).getMessage());

        GameBoard roundIt = loader.parse(new String[] {
            "#########",
            "#XP.F.!.#",
            "#.......#",
            "#########",
        });
        Survivor other = callBackupFor(roundIt, 1, 6);
        StretcherTeam detour = new StretcherTeam(roundIt, other, 1, 1);
        List<GameEvent> none = new ArrayList<>();
        run(detour, roundIt, CriticalSurvivor.BACKUP_SECONDS + 0.2, none);
        assertTrue(other.isRescued(), "below the fire there is a way round: no waiting");
        assertTrue(none.stream().noneMatch(e -> e.getType() == GameEvent.Type.BACKUP_BLOCKED));
    }

    @Test
    void turnManagerSendsOneTeamAndTheSurvivorsTimeStandsStillWhileTheyWait() throws InvalidMoveException {
        GameBoard board = loader.parse(new String[] {
            "#########",
            "#XP.R.!.#",
            "#########",
        });
        LevelData level = LevelData.forLevel(1);
        TurnManager turns = new TurnManager(board, new HazardManager(1L, 0.0), level);
        Survivor red = callBackupFor(board, 1, 6);
        int ticksLeft = red.getTicksLeft();
        for (double t = 0; t < 20; t += FRAME) {
            turns.update(FRAME);
        }
        assertEquals(1, turns.getStretcherTeams().size(), "one team, however long they wait");
        assertTrue(turns.getStretcherTeamFor(red).isBlocked());
        assertEquals(ticksLeft, red.getTicksLeft(), "backup looks after them while blocked");
        assertEquals(1, board.getStillInsideCount(), "still inside, waiting for you");
    }
}
