package rescuegrid.model;

import java.util.ArrayList;
import java.util.List;

import rescuegrid.logic.InvalidMoveException;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.BurntFloor;
import rescuegrid.model.tiles.Tile;

/**
 * A fire extinguisher, taken from a wall (ExtinguisherWall). The team keeps it
 * whichever role is on the map. F sprays a line in front of the rescuer: up to
 * REACH tiles, putting out every fire on the way and stopping at the first thing
 * that isn't floor (a wall, furniture, rubble). Unlimited, but it recharges
 * between sprays (decision 0033).
 */
public class Extinguisher {

    public static final int REACH = 3;
    public static final double RECHARGE_SECONDS = 4.0;

    private double recharge;

    /** Called every frame with the seconds since the last frame. */
    public void tick(double seconds) {
        recharge = Math.max(0, recharge - seconds);
    }

    public boolean isReady() {
        return recharge <= 0;
    }

    /** True if a spray from where the rescuer stands would put out some fire. */
    public boolean hasFireInReach(GameBoard board, Rescuer rescuer) {
        return !firesInReach(board, rescuer).isEmpty();
    }

    /**
     * Puts out the fire in a line in front of the rescuer. Returns where ({row, col}
     * each), for the spray's puffs on the map.
     */
    public List<int[]> spray(GameBoard board, Rescuer rescuer) throws InvalidMoveException {
        if (!isReady()) {
            throw new InvalidMoveException("The extinguisher is recharging");
        }
        List<int[]> fires = firesInReach(board, rescuer);
        if (fires.isEmpty()) {
            throw new InvalidMoveException("No fire in front of you: face the fire, then press F");
        }
        for (int[] spot : fires) {
            board.replaceTile(spot[0], spot[1], new BurntFloor(spot[0], spot[1]));
        }
        recharge = RECHARGE_SECONDS;
        return fires;
    }

    /** The burning tiles the spray reaches, nearest first. */
    private List<int[]> firesInReach(GameBoard board, Rescuer rescuer) {
        List<int[]> reached = new ArrayList<>();
        Direction facing = rescuer.getFacing();
        for (int step = 1; step <= REACH; step++) {
            int row = rescuer.getRow() + facing.getRowChange() * step;
            int col = rescuer.getCol() + facing.getColChange() * step;
            Tile tile = board.getTile(row, col);
            if (tile == null) {
                break;
            }
            if (tile.isBurning()) {
                reached.add(new int[] {row, col});
                continue;
            }
            if (!tile.isWalkable()) {
                break; // walls, furniture and rubble stop the spray
            }
        }
        return reached;
    }
}
