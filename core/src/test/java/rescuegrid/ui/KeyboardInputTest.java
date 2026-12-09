package rescuegrid.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;

import rescuegrid.model.Direction;

/**
 * wasPressed() uses the press up: asking twice in one frame gets false the
 * second time, so GamePanel must read each one-shot key once.
 */
class KeyboardInputTest {

    @Test
    void aPressCountsOnlyOnce() {
        KeyboardInput keys = new KeyboardInput();
        keys.keyDown(Input.Keys.NUM_2);
        assertTrue(keys.wasPressed(Input.Keys.NUM_2));
        assertFalse(keys.wasPressed(Input.Keys.NUM_2), "a second read in the same frame gets nothing");
        assertTrue(keys.isHeld(Input.Keys.NUM_2), "the key is still held");
    }

    @Test
    void holdingAKeyIsNotANewPress() {
        KeyboardInput keys = new KeyboardInput();
        keys.keyDown(Input.Keys.E);
        keys.endFrame();
        keys.keyDown(Input.Keys.E); // key repeat while held
        assertFalse(keys.wasPressed(Input.Keys.E));
    }

    /** Rolling from LEFT to RIGHT walks right at once, not after LEFT is let go. */
    @Test
    void theDirectionPressedLastWins() {
        KeyboardInput keys = new KeyboardInput();
        keys.keyDown(Input.Keys.A);
        keys.endFrame();
        assertEquals(Direction.LEFT, GamePanel.heldDirection(keys));
        keys.keyDown(Input.Keys.D); // LEFT still held
        keys.endFrame();
        assertEquals(Direction.RIGHT, GamePanel.heldDirection(keys), "the newer key wins");
        keys.keyDown(Input.Keys.W);
        assertEquals(Direction.UP, GamePanel.heldDirection(keys));
        keys.keyUp(Input.Keys.W);
        keys.endFrame();
        assertEquals(Direction.RIGHT, GamePanel.heldDirection(keys), "letting go falls back to the next newest");
        keys.keyUp(Input.Keys.D);
        assertEquals(Direction.LEFT, GamePanel.heldDirection(keys));
        keys.keyUp(Input.Keys.A);
        keys.endFrame();
        assertEquals(null, GamePanel.heldDirection(keys));
    }

    @Test
    void aTapBetweenFramesStillCounts() {
        KeyboardInput keys = new KeyboardInput();
        keys.keyDown(Input.Keys.RIGHT);
        keys.keyUp(Input.Keys.RIGHT); // down and up before the game looked
        assertEquals(Direction.RIGHT, GamePanel.heldDirection(keys));
        keys.endFrame();
        assertEquals(null, GamePanel.heldDirection(keys));
    }
}
