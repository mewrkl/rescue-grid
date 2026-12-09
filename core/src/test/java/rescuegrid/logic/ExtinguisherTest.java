package rescuegrid.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import rescuegrid.model.Direction;
import rescuegrid.model.Extinguisher;
import rescuegrid.model.GameBoard;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.Tile;

/** Fire extinguishers (decision 0033): taken from a wall, F puts out a line of up to 3 fires. */
class ExtinguisherTest {

    @Test
    void walkingIntoTheWallTakesItOnce() {
        GameBoard board = new LevelLoader().parse(new String[] {"##Z###", "#XP..#", "######"});
        Tile wall = board.getTile(0, 2);
        assertTrue(wall.takeExtinguisher());
        assertFalse(wall.takeExtinguisher(), "only one extinguisher per wall");
        assertFalse(board.getTile(0, 1).takeExtinguisher(), "a plain wall has none");
        assertNull(board.getTeam().getExtinguisher(), "the team has none until it takes one");
        board.getTeam().giveExtinguisher();
        assertTrue(board.getTeam().getExtinguisher() != null);
    }

    @Test
    void aSprayPutsOutALineOfThreeAndStopsAtAWall() throws InvalidMoveException {
        GameBoard board = new LevelLoader().parse(new String[] {"#########", "#XPFFFF.#", "#..FF#F.#", "#########"});
        Rescuer rescuer = board.getActiveRescuer();
        rescuer.setFacing(Direction.RIGHT);
        Extinguisher extinguisher = new Extinguisher();
        assertEquals(3, extinguisher.spray(board, rescuer).size());
        assertFalse(board.getTile(1, 3).isBurning());
        assertFalse(board.getTile(1, 5).isBurning());
        assertTrue(board.getTile(1, 6).isBurning(), "only 3 reach");
        assertTrue(board.getTile(1, 3).isWalkable(), "it leaves burnt floor you can walk on");

        rescuer.moveTo(2, 2);
        extinguisher.tick(Extinguisher.RECHARGE_SECONDS);
        assertEquals(2, extinguisher.spray(board, rescuer).size());
        assertTrue(board.getTile(2, 6).isBurning(), "the wall stopped the spray");
    }

    @Test
    void noFireInFrontWastesNothing() {
        GameBoard board = new LevelLoader().parse(new String[] {"######", "#XP..#", "######"});
        Rescuer rescuer = board.getActiveRescuer();
        rescuer.setFacing(Direction.RIGHT);
        Extinguisher extinguisher = new Extinguisher();
        assertThrows(InvalidMoveException.class, () -> extinguisher.spray(board, rescuer));
        assertTrue(extinguisher.isReady(), "a miss doesn't start the recharge");
    }

    @Test
    void itRechargesBetweenSprays() throws InvalidMoveException {
        GameBoard board = new LevelLoader().parse(new String[] {"#######", "#XPFF.#", "#######"});
        Rescuer rescuer = board.getActiveRescuer();
        rescuer.setFacing(Direction.RIGHT);
        Extinguisher extinguisher = new Extinguisher();
        extinguisher.spray(board, rescuer);
        board.replaceTile(1, 3, new rescuegrid.model.tiles.Fire(1, 3));
        assertThrows(InvalidMoveException.class, () -> extinguisher.spray(board, rescuer));
        extinguisher.tick(Extinguisher.RECHARGE_SECONDS);
        assertEquals(1, extinguisher.spray(board, rescuer).size());
    }

    /** Every level and the training has one, on a wall the player can walk up to. */
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void everyLevelHasAnExtinguisher(int levelNumber) {
        GameBoard board = new LevelLoader().load(LevelData.forLevel(levelNumber));
        int found = 0;
        for (int row = 0; row + 1 < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                if (board.getTile(row, col).getClass().getSimpleName().equals("ExtinguisherWall")) {
                    assertTrue(board.getTile(row + 1, col).isWalkable(), "floor below it, at " + row + "," + col);
                    found++;
                }
            }
        }
        assertTrue(found >= 1, "level " + levelNumber + " has an extinguisher");
    }

    @Test
    void trainingTeachesFOnlyFromTheHall() {
        assertFalse(new Tutorial().canUseExtinguisher(), "F is locked at the start of training");
    }
}
