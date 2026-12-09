package rescuegrid.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.rescuers.Rescuer;

/**
 * How walking feels: an even pace while a key is held, no glide after letting
 * go, and tapping no faster than holding. Frames are 1/60 s, like the game.
 */
class MovementFeelTest {

    private static final double FRAME = 1 / 60.0;

    private Rescuer rescuerInACorridor(GameBoard[] boardOut) {
        GameBoard board = new LevelLoader().parse(new String[] {
            "##################################", "#XP..............................#", "##################################"});
        boardOut[0] = board;
        Rescuer rescuer = board.getActiveRescuer();
        rescuer.setFacing(Direction.RIGHT);
        return rescuer;
    }

    /** One frame the way GamePanel runs it: step if the key is held and the last step is done, then time passes. */
    private void frame(GameBoard board, Rescuer rescuer, boolean held) {
        if (held && rescuer.canStep()) {
            rescuer.moveTo(rescuer.getRow(), rescuer.getCol() + 1);
        }
        if (!held) {
            rescuer.finishSlide();
        }
        board.getTeam().tick(FRAME);
    }

    @Test
    void holdingAKeyWalksAtTheStatedPace() {
        GameBoard[] board = new GameBoard[1];
        Rescuer rescuer = rescuerInACorridor(board);
        int startCol = rescuer.getCol();
        for (int i = 0; i < 60; i++) {
            frame(board[0], rescuer, true);
        }
        assertEquals(Math.round(1.0 / Rescuer.STEP_DELAY), rescuer.getCol() - startCol,
                "one second of holding walks 1 / STEP_DELAY tiles (rounding used to lose a frame a step)");
    }

    @Test
    void lettingGoStopsTheSlideAlmostAtOnce() {
        GameBoard[] board = new GameBoard[1];
        Rescuer rescuer = rescuerInACorridor(board);
        frame(board[0], rescuer, true); // a step starts
        double before = rescuer.getDrawCol();
        rescuer.finishSlide();
        assertEquals(before, rescuer.getDrawCol(), 1e-9, "letting go doesn't jump the picture");
        int frames = 0;
        while (rescuer.stepProgress() < 1.0) {
            frame(board[0], rescuer, false);
            frames++;
        }
        assertTrue(frames * FRAME <= Rescuer.FINISH_SECONDS + FRAME, "stopped after " + frames + " frames");
        assertEquals(rescuer.getCol(), rescuer.getDrawCol(), 1e-9, "it ends on the tile");
    }

    @Test
    void tappingIsNoFasterThanHolding() {
        GameBoard[] board = new GameBoard[1];
        Rescuer rescuer = rescuerInACorridor(board);
        frame(board[0], rescuer, true);
        frame(board[0], rescuer, false); // let go: the picture hurries ...
        frame(board[0], rescuer, false);
        frame(board[0], rescuer, false);
        assertEquals(1.0, rescuer.stepProgress(), 1e-9);
        assertFalse(rescuer.canStep(), "... but the next step still waits the full step time");
    }

    @Test
    void theSlideStartsQuickly() {
        GameBoard[] board = new GameBoard[1];
        Rescuer rescuer = rescuerInACorridor(board);
        int startCol = rescuer.getCol();
        int halfStep = (int) Math.round(Rescuer.STEP_DELAY / FRAME / 2); // whatever the walking speed
        for (int i = 0; i < halfStep; i++) {
            frame(board[0], rescuer, true);
        }
        assertTrue(rescuer.getDrawCol() - startCol > 0.6, "eased out: past halfway at half time");
    }
}
