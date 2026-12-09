package rescuegrid.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;

import rescuegrid.logic.LevelLoader;
import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;
import rescuegrid.model.rescuers.Rescuer;

/**
 * A direction pressed while a step is still sliding is kept for the next step,
 * and a freeze leaves the rescuer on their tile instead of finishing the step
 * after the card.
 */
class WalkKeysTest {

    private static final double FRAME = 1 / 60.0;

    private GameBoard board;
    private Rescuer rescuer;
    private KeyboardInput keys;
    private WalkKeys walkKeys;

    @BeforeEach
    void openRoom() {
        board = new LevelLoader().parse(new String[] {
            "##########", "#X.......#", "#........#", "#.......P#", "#........#", "##########"});
        rescuer = board.getActiveRescuer();
        keys = new KeyboardInput();
        walkKeys = new WalkKeys();
    }

    /** One frame, deciding the way GamePanel.handleMovement does (walls only). */
    private void frame() {
        walkKeys.read(keys);
        Direction facing = walkKeys.facing(keys);
        if (facing == null && !walkKeys.hasQueued()) {
            rescuer.finishSlide();
        } else {
            if (facing != null) {
                rescuer.setFacing(facing);
            }
            if (rescuer.canStep()) {
                Direction step = walkKeys.takeStep(keys);
                rescuer.setFacing(step);
                int row = rescuer.getRow() + step.getRowChange();
                int col = rescuer.getCol() + step.getColChange();
                if (board.getTile(row, col).isWalkable()) {
                    rescuer.moveTo(row, col);
                }
            }
        }
        board.getTeam().tick(FRAME);
        keys.endFrame();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            frame();
        }
    }

    @Test
    void aQuickPressWhileWalkingStillSteps() {
        keys.keyDown(Input.Keys.A);
        frames(4);                      // walking left, a step still sliding
        assertEquals(3, rescuer.getRow());
        keys.keyDown(Input.Keys.W);     // A still held
        frames(5);                      // let go before the step could start (~83 ms)
        keys.keyUp(Input.Keys.W);
        frames(12);
        assertEquals(2, rescuer.getRow(), "the press stepped up, not only turned");
        assertEquals(Direction.LEFT, rescuer.getFacing(), "then walking left carries on");
    }

    @Test
    void aTapFromStandingIsOneStep() {
        keys.keyDown(Input.Keys.W);
        frame();
        keys.keyUp(Input.Keys.W);
        frames(30);
        assertEquals(2, rescuer.getRow(), "one tile, no more");
    }

    @Test
    void aFreezeDropsAKeptPressAndSettlesTheSlide() {
        keys.keyDown(Input.Keys.W);
        frames(2);                      // a step up is sliding
        keys.keyDown(Input.Keys.A);
        frame();                        // A pressed: kept for the next step
        rescuer.finishSlide();          // the training freezes (GamePanel.stopWalking)
        walkKeys.clear();
        keys.clear();
        for (int i = 0; i < 6; i++) {
            rescuer.settleSlide(FRAME); // frozen: only the picture moves on
        }
        assertEquals(rescuer.getRow(), rescuer.getDrawRow(), 1e-9, "on the tile during the card, not after it");
        int col = rescuer.getCol();
        frames(30);                     // play resumes with no key down
        assertEquals(col, rescuer.getCol(), "nothing walks on its own after the card");
    }
}
