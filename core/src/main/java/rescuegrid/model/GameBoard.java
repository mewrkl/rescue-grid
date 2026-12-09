package rescuegrid.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.Floor;
import rescuegrid.model.tiles.Tile;

/** The building: a grid of tiles plus the rescue team and the survivors in it. */
public class GameBoard {

    private final Tile[][] grid;
    private final RescueTeam team;
    private final ArrayList<Survivor> survivors;
    private final boolean[][] visible;

    public GameBoard(int rows, int cols) {
        this.grid = new Tile[rows][cols];
        this.team = new RescueTeam();
        this.survivors = new ArrayList<>();
        this.visible = new boolean[rows][cols];
    }

    public int getRows() {
        return grid.length;
    }

    public int getCols() {
        return grid[0].length;
    }

    public boolean inBounds(int row, int col) {
        return row >= 0 && row < getRows() && col >= 0 && col < getCols();
    }

    /** The tile at (row, col), or null if that position is off the map. */
    public Tile getTile(int row, int col) {
        if (!inBounds(row, col)) {
            return null;
        }
        return grid[row][col];
    }

    /** The new tile keeps the old one's explored flag so the fog doesn't return. */
    public void replaceTile(int row, int col, Tile newTile) {
        Tile oldTile = grid[row][col];
        if (oldTile != null && oldTile.isExplored()) {
            newTile.markExplored();
        }
        grid[row][col] = newTile;
    }

    /** Training only: turns every door with this gate number into Floor; returns their {row, col}. */
    public List<int[]> openGate(int gate) {
        List<int[]> opened = new ArrayList<>();
        for (int row = 0; row < getRows(); row++) {
            for (int col = 0; col < getCols(); col++) {
                if (grid[row][col].opensWithGate(gate)) {
                    replaceTile(row, col, new Floor(row, col));
                    opened.add(new int[] {row, col});
                }
            }
        }
        return opened;
    }

    /** The first rescuer added starts on the map. */
    public void addRescuer(Rescuer rescuer) {
        team.add(rescuer);
    }

    public RescueTeam getTeam() {
        return team;
    }

    public Rescuer getActiveRescuer() {
        return team.getActive();
    }

    public void addSurvivor(Survivor survivor) {
        survivors.add(survivor);
    }

    /** Read-only view of all three roles, including the two off the map. */
    public List<Rescuer> getRescuers() {
        return team.getMembers();
    }

    public List<Survivor> getSurvivors() {
        return Collections.unmodifiableList(survivors);
    }

    public int getRescuedCount() {
        int count = 0;
        for (Survivor survivor : survivors) {
            if (survivor.isRescued()) {
                count++;
            }
        }
        return count;
    }

    public int getLostCount() {
        int count = 0;
        for (Survivor survivor : survivors) {
            if (survivor.isLost()) {
                count++;
            }
        }
        return count;
    }

    /** Includes survivors being carried. */
    public int getStillInsideCount() {
        return survivors.size() - getRescuedCount() - getLostCount();
    }

    /** The active rescuer if standing at (row, col), otherwise null. */
    public Rescuer getRescuerAt(int row, int col) {
        Rescuer active = team.getActive();
        if (!active.isDowned() && active.getRow() == row && active.getCol() == col) {
            return active;
        }
        return null;
    }

    /** Advances tiles that change on their own, such as the training dummy's timer. */
    public void updateTiles(double seconds) {
        for (Tile[] line : grid) {
            for (Tile tile : line) {
                tile.update(seconds);
            }
        }
    }

    /** The waiting survivor at (row, col), or null; carried survivors are skipped. */
    public Survivor getSurvivorAt(int row, int col) {
        for (Survivor survivor : survivors) {
            if (survivor.isWaiting() && survivor.getRow() == row && survivor.getCol() == col) {
                return survivor;
            }
        }
        return null;
    }

    public boolean isVisible(int row, int col) {
        return inBounds(row, col) && visible[row][col];
    }

    public void setVisible(int row, int col) {
        visible[row][col] = true;
    }

    public void clearVisible() {
        for (boolean[] rowOfFlags : visible) {
            Arrays.fill(rowOfFlags, false);
        }
    }
}
