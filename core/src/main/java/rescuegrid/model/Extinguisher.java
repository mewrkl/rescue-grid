package rescuegrid.model;

import java.util.ArrayList;
import java.util.List;

import rescuegrid.logic.InvalidMoveException;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.BurntFloor;
import rescuegrid.model.tiles.Tile;

/**
 * A fire extinguisher, shared by the whole team. It sprays up to REACH tiles in
 * front of the rescuer, stopping at the first non-walkable tile, and recharges
 * between sprays (decision 0033).
 */
public class Extinguisher {

    public static final int REACH = 3;
    public static final double RECHARGE_SECONDS = 4.0;

    private double recharge;

    public void tick(double seconds) {
        recharge = Math.max(0, recharge - seconds);
    }

    public boolean isReady() {
        return recharge <= 0;
    }

    public boolean hasFireInReach(GameBoard board, Rescuer rescuer) {
        return !firesInReach(board, rescuer).isEmpty();
    }

    /** Puts out the fires in reach and returns their {row, col} positions. */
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
                break;
            }
        }
        return reached;
    }
}
