package rescuegrid.logic;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;

import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.Survivor;
import rescuegrid.model.survivors.CriticalSurvivor;
import rescuegrid.model.tiles.Tile;

/**
 * The stretcher team you radio for (decisions 0020 and 0036): two paramedics
 * walk in from the EXIT, tile by tile, lift the red survivor onto the stretcher
 * and carry them back out. They walk only where you could walk. If rubble or
 * fire cuts them off, they go as close as they can and wait for you to clear it.
 * The survivor counts as rescued once they're on the stretcher.
 *
 * With a clear way in, they reach the survivor BACKUP_SECONDS after the call:
 * the radio takes a moment, then they walk at a pace that fits the distance.
 */
public class StretcherTeam {

    /** What the team is doing. */
    public enum Phase { RADIO, WALKING_IN, LIFTING, WALKING_OUT, SAVED, DONE }

    public static final double MAX_STEP_SECONDS = 0.4;
    public static final double OUT_STEP_FACTOR = 1.15; // a little slower with someone on the stretcher
    public static final double LIFT_SECONDS = 0.8;
    public static final double SAVED_SECONDS = 1.2;   // how long "Saved!" shows at the EXIT
    private static final int FAR = Integer.MAX_VALUE;

    private final Survivor patient;
    private final int[] exit;
    private final double stepSeconds;
    private Phase phase;
    private double clock;        // RADIO: seconds left; LIFTING / SAVED: seconds in the phase
    private int[] here;          // the tile the front paramedic stands on, or is leaving
    private int[] next;          // the tile they are walking to, or null while standing still
    private int[] behind;        // the back paramedic's tile, or null (both on the same tile)
    private double progress;     // 0 to 1, from here to next
    private int stepsLeft;       // to where they are going, with the way as it is now
    private int[] blocker;       // the rubble or fire they are waiting at, or null
    private boolean carrying;

    public StretcherTeam(GameBoard board, Survivor patient, int exitRow, int exitCol) {
        this.patient = patient;
        this.exit = new int[] {exitRow, exitCol};
        this.here = exit.clone();
        int[] target = {patient.getRow(), patient.getCol()};
        int[] clear = distances(board, target, false);
        int steps = clear[index(board, exit)];
        if (steps == FAR) {                       // cut off already: pace them for the way past the blockage
            steps = distances(board, target, true)[index(board, exit)];
        }
        steps = steps == FAR ? 0 : steps;
        this.stepSeconds = steps == 0 ? MAX_STEP_SECONDS
                : Math.min(MAX_STEP_SECONDS, (CriticalSurvivor.BACKUP_SECONDS - 0.5) / steps);
        this.clock = CriticalSurvivor.BACKUP_SECONDS - steps * stepSeconds;
        this.phase = Phase.RADIO;
        this.stepsLeft = steps;
    }

    /** Moves the team on. Called every frame by TurnManager. */
    public void update(GameBoard board, double seconds, List<GameEvent> events) {
        switch (phase) {
            case RADIO:
                if (patient.isLost()) {
                    phase = Phase.DONE;
                    break;
                }
                clock -= seconds;
                if (clock <= 0) {
                    phase = Phase.WALKING_IN;
                    walk(board, -clock, events);
                }
                break;
            case WALKING_IN:
                if (patient.isLost()) {          // too late: back out empty-handed
                    turnRound();
                    break;
                }
                walk(board, seconds, events);
                break;
            case LIFTING:
                clock += seconds;
                if (clock >= LIFT_SECONDS) {
                    turnRound();
                }
                break;
            case WALKING_OUT:
                walk(board, seconds / OUT_STEP_FACTOR, events);
                break;
            case SAVED:
                clock += seconds;
                if (clock >= SAVED_SECONDS) {
                    phase = Phase.DONE;
                }
                break;
            default:
                break;
        }
    }

    /** Walks towards the patient (in) or the EXIT (out), a tile at a time, stopping at anything in the way. */
    private void walk(GameBoard board, double seconds, List<GameEvent> events) {
        double time = seconds;
        for (int guard = 0; guard < 100; guard++) {
            if (next == null) {
                if (arrived(events)) {
                    return;
                }
                planStep(board, events);
                if (next == null) {
                    return; // waiting at the blockage
                }
            }
            if (!isPassable(board, next) && !isTarget(next)) {
                next = null;   // rubble fell or fire spread onto the next tile: stay put and look again
                progress = 0;
                continue;
            }
            progress += time / stepSeconds;
            if (progress < 1) {
                return;
            }
            time = (progress - 1) * stepSeconds;
            behind = here;
            here = next;
            next = null;
            progress = 0;
            if (arrived(events)) {
                return;
            }
        }
    }

    /** True if that step ended the walk: at the patient (lift them) or at the EXIT (leave). */
    private boolean arrived(List<GameEvent> events) {
        if (phase == Phase.WALKING_IN && same(here, patient.getRow(), patient.getCol())) {
            patient.backupArrived();
            events.add(new GameEvent(GameEvent.Type.BACKUP_ARRIVED, "Backup has them on the stretcher"));
            phase = Phase.LIFTING;
            carrying = true;
            clock = 0;
            return true;
        }
        if (phase == Phase.WALKING_OUT && same(here, exit[0], exit[1])) {
            phase = carrying ? Phase.SAVED : Phase.DONE;
            clock = 0;
            return true;
        }
        return false;
    }

    /** From the patient back to the EXIT: the back paramedic now leads. */
    private void turnRound() {
        phase = Phase.WALKING_OUT;
        clock = 0;
        if (next != null && progress > 0) { // walking in, cut short: step back to where they were
            next = null;
            progress = 0;
        }
        if (behind != null) {
            int[] front = behind;
            behind = here;
            here = front;
        }
    }

    /**
     * Chooses the next tile on the shortest clear way. With no clear way, walks to
     * the reachable tile nearest the blockage and waits there, and says so once.
     */
    private void planStep(GameBoard board, List<GameEvent> events) {
        int[] target = targetTile();
        int[] clear = distances(board, target, false);
        int[] wanted = clear;
        int[] goal = target;
        int[] newBlocker = null;
        if (clear[index(board, here)] == FAR) {
            int[] past = distances(board, target, true); // counting rubble and fire as walkable
            goal = nearestReachable(board, past);
            wanted = distances(board, goal, false);
            newBlocker = firstObstacle(board, goal, past);
        }
        boolean wasBlocked = blocker != null;
        blocker = newBlocker;
        if (blocker != null && !wasBlocked && phase == Phase.WALKING_IN) {
            boolean fire = board.getTile(blocker[0], blocker[1]).isBurning();
            events.add(new GameEvent(GameEvent.Type.BACKUP_BLOCKED, fire
                    ? "Backup is blocked by fire: put it out (F) or wait for it to burn out"
                    : "Backup is blocked by rubble: clear it (Engineer, E)"));
        }
        stepsLeft = wanted[index(board, here)] == FAR ? 0 : wanted[index(board, here)];
        if (stepsLeft == 0) {
            next = null;
            return;
        }
        for (Direction direction : Direction.values()) {
            int row = here[0] + direction.getRowChange();
            int col = here[1] + direction.getColChange();
            if (board.inBounds(row, col) && wanted[row * board.getCols() + col] == stepsLeft - 1) {
                next = new int[] {row, col};
                return;
            }
        }
    }

    private int[] targetTile() {
        return phase == Phase.WALKING_OUT ? exit : new int[] {patient.getRow(), patient.getCol()};
    }

    /** Of the tiles the team can reach from here, the one with the shortest way to the target past obstacles. */
    private int[] nearestReachable(GameBoard board, int[] past) {
        int[] fromHere = distances(board, here, false);
        int[] best = here;
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                int i = row * board.getCols() + col;
                if (fromHere[i] == FAR || past[i] == FAR) {
                    continue;
                }
                int bestIndex = index(board, best);
                if (past[bestIndex] == FAR || past[i] < past[bestIndex]
                        || (past[i] == past[bestIndex] && fromHere[i] < fromHere[bestIndex])) {
                    best = new int[] {row, col};
                }
            }
        }
        return best;
    }

    /** From where the team waits, the first rubble or fire tile on the way to the target. */
    private int[] firstObstacle(GameBoard board, int[] from, int[] past) {
        int[] at = from;
        for (int guard = 0; guard < board.getRows() * board.getCols(); guard++) {
            int distance = past[index(board, at)];
            if (distance == FAR || distance == 0) {
                return null;
            }
            int[] step = null;
            for (Direction direction : Direction.values()) {
                int row = at[0] + direction.getRowChange();
                int col = at[1] + direction.getColChange();
                if (board.inBounds(row, col) && past[row * board.getCols() + col] == distance - 1) {
                    step = new int[] {row, col};
                    if (isObstacle(board, step)) {
                        return step;          // prefer pointing at the obstacle itself
                    }
                }
            }
            if (step == null) {
                return null;
            }
            at = step;
        }
        return null;
    }

    /**
     * Steps from every tile to the target (breadth-first search out from the
     * target), over tiles the team can walk on. With pastObstacles, rubble and
     * fire count as walkable too. FAR where there is no way.
     */
    private int[] distances(GameBoard board, int[] target, boolean pastObstacles) {
        int cols = board.getCols();
        int[] distance = new int[board.getRows() * cols];
        Arrays.fill(distance, FAR);
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        distance[index(board, target)] = 0;
        queue.add(target);
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            int d = distance[at[0] * cols + at[1]];
            for (Direction direction : Direction.values()) {
                int row = at[0] + direction.getRowChange();
                int col = at[1] + direction.getColChange();
                if (!board.inBounds(row, col) || distance[row * cols + col] != FAR) {
                    continue;
                }
                int[] tile = {row, col};
                boolean open = isPassable(board, tile) || same(tile, here[0], here[1])
                        || (pastObstacles && isObstacle(board, tile));
                if (open) {
                    distance[row * cols + col] = d + 1;
                    queue.add(tile);
                }
            }
        }
        return distance;
    }

    /** Where the team may walk: anywhere you could, ignoring people (they squeeze past). */
    private static boolean isPassable(GameBoard board, int[] tile) {
        Tile t = board.getTile(tile[0], tile[1]);
        return t.isWalkable() && !t.isBurning();
    }

    /** What you can clear for them: rubble (Engineer) or fire (extinguisher, or it burns out). */
    private static boolean isObstacle(GameBoard board, int[] tile) {
        Tile t = board.getTile(tile[0], tile[1]);
        return t.isClearable() || t.isBurning();
    }

    private boolean isTarget(int[] tile) {
        int[] target = targetTile();
        return same(tile, target[0], target[1]);
    }

    private static boolean same(int[] tile, int row, int col) {
        return tile[0] == row && tile[1] == col;
    }

    private static int index(GameBoard board, int[] tile) {
        return tile[0] * board.getCols() + tile[1];
    }

    // ---- What the picture needs ----

    public Survivor getPatient() {
        return patient;
    }

    public Phase getPhase() {
        return phase;
    }

    public boolean isDone() {
        return phase == Phase.DONE;
    }

    /** True while rubble or fire keeps them from the survivor. */
    public boolean isBlocked() {
        return blocker != null && phase == Phase.WALKING_IN;
    }

    /** {row, col} of the rubble or fire in their way, or null. */
    public int[] getBlocker() {
        return isBlocked() ? blocker.clone() : null;
    }

    /** Seconds until they reach the survivor if the way stays clear; -1 while they are blocked. */
    public double getSecondsToArrive() {
        if (isBlocked()) {
            return -1;
        }
        if (phase == Phase.RADIO) {
            return clock + stepsLeft * stepSeconds;
        }
        if (phase != Phase.WALKING_IN) {
            return 0;
        }
        return Math.max(0, (stepsLeft - progress) * stepSeconds);
    }

    /** True once the stretcher has someone on it. */
    public boolean isCarrying() {
        return carrying;
    }

    /** Seconds into lifting or into "Saved!". */
    public double getPhaseSeconds() {
        return clock;
    }

    public int[] getExit() {
        return exit.clone();
    }

    /** Where the front paramedic is, as a fractional {row, col}. */
    public double[] getFront() {
        return between(here, next, progress);
    }

    /** Where the back paramedic is, one tile behind, or null while they share the front one's tile. */
    public double[] getBack() {
        if (behind == null) {
            return null;
        }
        return between(behind, next == null ? behind : here, progress);
    }

    private static double[] between(int[] from, int[] to, double f) {
        if (to == null) {
            return new double[] {from[0], from[1]};
        }
        return new double[] {from[0] + (to[0] - from[0]) * f, from[1] + (to[1] - from[1]) * f};
    }
}
