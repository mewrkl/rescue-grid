package rescuegrid.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.Survivor;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.Fire;
import rescuegrid.model.tiles.Rubble;
import rescuegrid.model.tiles.Tile;

/**
 * Fire damage, fire spreading and burning out, and aftershocks.
 * Uses one seeded Random per level so a level plays out the same way each time.
 * Tile changes are collected first and applied afterwards, so a tile that just
 * caught fire can't spread again in the same tick.
 */
public class HazardManager {

    public static final int RANDOM_COLLAPSES = 3;

    private final Random random;
    private final double spreadChance;
    private final List<Tile> plannedCollapses;

    public HazardManager(long seed, double spreadChance) {
        this.random = new Random(seed);
        this.spreadChance = spreadChance;
        this.plannedCollapses = new ArrayList<>();
    }

    public HazardManager(LevelData level) {
        this(level.getSeed(), level.getFireSpreadChance());
    }

    /** The rescuer on the map loses 1 health if they stand next to fire. */
    public void applyFireDamage(GameBoard board, List<GameEvent> events) {
        Rescuer rescuer = board.getActiveRescuer();
        if (!rescuer.isDowned() && isNextToFire(board, rescuer.getRow(), rescuer.getCol())) {
            hurt(rescuer, 1, rescuer.getName() + " is burning", events);
        }
    }

    /** Each fire may spread to each flammable neighbour, with spreadChance per neighbour. */
    public void spreadFire(GameBoard board, List<GameEvent> events) {
        List<Tile> catching = new ArrayList<>();
        boolean[][] alreadyChosen = new boolean[board.getRows()][board.getCols()];
        for (Tile tile : allTiles(board)) {
            if (!tile.isBurning()) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                int row = tile.getRow() + direction.getRowChange();
                int col = tile.getCol() + direction.getColChange();
                Tile neighbour = board.getTile(row, col);
                if (neighbour == null || !neighbour.isFlammable() || alreadyChosen[row][col]
                        || isWithRescuer(board, row, col)) {
                    continue;
                }
                if (random.nextDouble() < spreadChance) {
                    alreadyChosen[row][col] = true;
                    catching.add(neighbour);
                }
            }
        }
        for (Tile tile : catching) {
            board.replaceTile(tile.getRow(), tile.getCol(), new Fire(tile.getRow(), tile.getCol()));
            Survivor survivor = board.getSurvivorAt(tile.getRow(), tile.getCol());
            if (survivor != null) {
                survivor.markLost();
                events.add(new GameEvent(GameEvent.Type.SURVIVOR_LOST, "A survivor was caught by the fire"));
            }
        }
        if (!catching.isEmpty()) {
            events.add(new GameEvent(GameEvent.Type.FIRE_SPREAD, ""));
        }
    }

    /** Only Fire reacts to onWorldTick: it burns out. */
    public void burnOutFires(GameBoard board) {
        for (Tile tile : allTiles(board)) {
            tile.onWorldTick(board);
        }
    }

    /**
     * Chooses the random floor tiles the next aftershock will collapse. Called at
     * the warning, so the player can see which tiles are about to fall.
     */
    public void planCollapses(GameBoard board) {
        List<Tile> candidates = new ArrayList<>();
        for (Tile tile : allTiles(board)) {
            int row = tile.getRow();
            int col = tile.getCol();
            if (tile.canCollapse() && !isWithRescuer(board, row, col)
                    && board.getSurvivorAt(row, col) == null && !isNextToExit(board, row, col)) {
                candidates.add(tile);
            }
        }
        Collections.shuffle(candidates, random);
        plannedCollapses.clear();
        for (int i = 0; i < RANDOM_COLLAPSES && i < candidates.size(); i++) {
            plannedCollapses.add(candidates.get(i));
        }
    }


    /**
     * Training's aftershock drill: exactly these tiles will fall ({row, col} each),
     * even the one the rescuer stands on, so they have to step off. Tiles that
     * can't collapse, or have a survivor on them, are left out.
     */
    public void planCollapsesAt(GameBoard board, List<int[]> spots) {
        plannedCollapses.clear();
        for (int[] spot : spots) {
            Tile tile = board.getTile(spot[0], spot[1]);
            if (tile != null && tile.canCollapse() && board.getSurvivorAt(spot[0], spot[1]) == null) {
                plannedCollapses.add(tile);
            }
        }
    }

    public boolean willCollapse(GameBoard board, int row, int col) {
        Tile tile = board.getTile(row, col);
        return tile != null && (tile.collapsesInAftershock() || isStillPlanned(board, tile));
    }

    /** A planned tile only falls if nothing replaced it meanwhile (fire, for example). */
    private boolean isStillPlanned(GameBoard board, Tile tile) {
        return plannedCollapses.contains(tile) && board.getTile(tile.getRow(), tile.getCol()) == tile;
    }

    public void triggerAftershock(GameBoard board, List<GameEvent> events) {
        if (plannedCollapses.isEmpty()) {
            planCollapses(board);
        }

        // Only CrackedFloor reacts: it becomes Rubble.
        for (Tile tile : allTiles(board)) {
            tile.onAftershock(board);
        }

        // A survivor may have been put down on a planned tile since the warning.
        for (Tile tile : plannedCollapses) {
            int row = tile.getRow();
            int col = tile.getCol();
            if (isStillPlanned(board, tile) && board.getSurvivorAt(row, col) == null) {
                board.replaceTile(row, col, new Rubble(row, col));
            }
        }
        plannedCollapses.clear();

        // Only people on a tile that just collapsed are affected; anywhere else is safe.
        pushPeopleOffRubble(board, events);
        events.add(new GameEvent(GameEvent.Type.AFTERSHOCK, ""));
    }

    /** Damages a rescuer. If that downs them, TurnManager sends in the next role. */
    private void hurt(Rescuer rescuer, int amount, String message, List<GameEvent> events) {
        rescuer.takeDamage(amount);
        if (rescuer.isDowned()) {
            events.add(new GameEvent(GameEvent.Type.RESCUER_DOWNED, rescuer.getName() + " is down"));
        } else {
            events.add(new GameEvent(GameEvent.Type.RESCUER_HURT, message));
        }
    }

    private void pushPeopleOffRubble(GameBoard board, List<GameEvent> events) {
        Rescuer rescuer = board.getActiveRescuer();
        if (!rescuer.isDowned() && !board.getTile(rescuer.getRow(), rescuer.getCol()).isWalkable()) {
            Tile free = findFreeNeighbour(board, rescuer.getRow(), rescuer.getCol());
            if (free != null) {
                rescuer.moveTo(free); // the follower steps onto the old tile; moved off it below
            }
            // Falling rock downs the role at once: the orange floor gave a warning.
            rescuer.takeDamage(Rescuer.MAX_HEALTH);
            events.add(new GameEvent(GameEvent.Type.RESCUER_DOWNED,
                    "Falling rock! The " + rescuer.getName() + " is down"));
        }
        // The follower may be on collapsed floor too.
        Survivor follower = rescuer.getFollower();
        if (follower != null && !board.getTile(follower.getRow(), follower.getCol()).isWalkable()) {
            Tile free = findFreeNeighbour(board, follower.getRow(), follower.getCol());
            if (free != null) {
                follower.moveTo(free.getRow(), free.getCol());
            } else {
                follower.moveTo(rescuer.getRow(), rescuer.getCol()); // nowhere else to go: stay with the rescuer
            }
        }
        for (Survivor survivor : board.getSurvivors()) {
            if (!survivor.isWaiting() || board.getTile(survivor.getRow(), survivor.getCol()).isWalkable()) {
                continue;
            }
            Tile free = findFreeNeighbour(board, survivor.getRow(), survivor.getCol());
            if (free != null) {
                survivor.moveTo(free.getRow(), free.getCol());
            } else {
                survivor.markLost();
                events.add(new GameEvent(GameEvent.Type.SURVIVOR_LOST, "A survivor was buried by the collapse"));
            }
        }
    }

    private Tile findFreeNeighbour(GameBoard board, int row, int col) {
        for (Direction direction : Direction.values()) {
            int r = row + direction.getRowChange();
            int c = col + direction.getColChange();
            Tile tile = board.getTile(r, c);
            if (tile != null && tile.isWalkable() && !isWithRescuer(board, r, c)
                    && board.getSurvivorAt(r, c) == null) {
                return tile;
            }
        }
        return null;
    }

    private boolean isNextToFire(GameBoard board, int row, int col) {
        for (Direction direction : Direction.values()) {
            Tile tile = board.getTile(row + direction.getRowChange(), col + direction.getColChange());
            if (tile != null && tile.isBurning()) {
                return true;
            }
        }
        return false;
    }

    /** True if the rescuer on the map, or the survivor following them, is at (row, col). */
    private boolean isWithRescuer(GameBoard board, int row, int col) {
        if (board.getRescuerAt(row, col) != null) {
            return true;
        }
        Survivor follower = board.getActiveRescuer().getFollower();
        return follower != null && follower.getRow() == row && follower.getCol() == col;
    }

    private boolean isNextToExit(GameBoard board, int row, int col) {
        for (Direction direction : Direction.values()) {
            Tile tile = board.getTile(row + direction.getRowChange(), col + direction.getColChange());
            if (tile != null && tile.isExit()) {
                return true;
            }
        }
        return false;
    }

    /** Every tile, collected into a list first so we can safely replace tiles afterwards. */
    private List<Tile> allTiles(GameBoard board) {
        List<Tile> tiles = new ArrayList<>();
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                tiles.add(board.getTile(row, col));
            }
        }
        return tiles;
    }
}
