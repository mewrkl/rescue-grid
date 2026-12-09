package rescuegrid.ui;

import java.util.HashMap;
import java.util.HashSet;

import com.badlogic.gdx.InputAdapter;

/** Tracks held keys (for hold-to-walk) and new presses (for one-shot keys like E). */
public class KeyboardInput extends InputAdapter {

    private final HashSet<Integer> heldKeys;
    private final HashSet<Integer> newPresses;
    private final HashMap<Integer, Long> pressOrder; // press count when each key last went down
    private long presses;

    public KeyboardInput() {
        this.heldKeys = new HashSet<>();
        this.newPresses = new HashSet<>();
        this.pressOrder = new HashMap<>();
        this.presses = 0;
    }

    @Override
    public boolean keyDown(int keycode) {
        // add() is false if the key was already held, so a held key counts as one press.
        if (heldKeys.add(keycode)) {
            newPresses.add(keycode);
            pressOrder.put(keycode, ++presses);
        }
        return true;
    }

    @Override
    public boolean keyUp(int keycode) {
        heldKeys.remove(keycode);
        return true;
    }

    public boolean isHeld(int keycode) {
        return heldKeys.contains(keycode);
    }

    /**
     * Held now, or pressed since the last frame: a tap that goes down and up
     * between two frames still counts, so a tap always turns the rescuer.
     */
    public boolean isDown(int keycode) {
        return heldKeys.contains(keycode) || newPresses.contains(keycode);
    }

    /**
     * Of these keys, the one pressed most recently that is still down (see isDown),
     * or -1. Rolling onto another direction key turns at once, before the first is released.
     */
    public int newestDown(int... keycodes) {
        int newest = -1;
        long newestOrder = -1;
        for (int keycode : keycodes) {
            long order = pressOrder.getOrDefault(keycode, 0L);
            if (isDown(keycode) && order > newestOrder) {
                newest = keycode;
                newestOrder = order;
            }
        }
        return newest;
    }

    /**
     * Of these keys, the one pressed most recently since the last frame, or -1.
     * Unlike wasPressed() it doesn't consume the press.
     */
    public int newestPressed(int... keycodes) {
        int newest = -1;
        long newestOrder = -1;
        for (int keycode : keycodes) {
            long order = pressOrder.getOrDefault(keycode, 0L);
            if (newPresses.contains(keycode) && order > newestOrder) {
                newest = keycode;
                newestOrder = order;
            }
        }
        return newest;
    }

    /** True once for each new press of this key. */
    public boolean wasPressed(int keycode) {
        return newPresses.remove(keycode);
    }

    /** Call at the end of every frame; drops presses nobody consumed. */
    public void endFrame() {
        newPresses.clear();
    }

    /** Forget everything (e.g. when the window loses focus mid-press). */
    public void clear() {
        heldKeys.clear();
        newPresses.clear();
        pressOrder.clear();
    }
}
