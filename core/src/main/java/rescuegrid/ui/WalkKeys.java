package rescuegrid.ui;

import rescuegrid.model.Direction;

/**
 * Which way to face and which way to step, from the direction keys. A key pressed
 * while a step is still sliding is kept for the next step even if released before
 * it starts; otherwise a quick press while walking only turns the rescuer (decision 0046).
 */
final class WalkKeys {

    private Direction queued; // pressed during a step, not stepped yet

    /** Call once at the start of each frame: keeps a new press for the next step. */
    void read(KeyboardInput keys) {
        Direction pressed = GamePanel.pressedDirection(keys);
        if (pressed != null) {
            queued = pressed;
        }
    }

    /** The way to face now, or null if no direction key is down. */
    Direction facing(KeyboardInput keys) {
        return GamePanel.heldDirection(keys);
    }

    /** True if a step is waiting to be taken although its key may be up again. */
    boolean hasQueued() {
        return queued != null;
    }

    /** A kept press comes first (and is used up), then the key held now; null if neither. */
    Direction takeStep(KeyboardInput keys) {
        if (queued != null) {
            Direction step = queued;
            queued = null;
            return step;
        }
        return facing(keys);
    }

    /** Forget a kept press (the game froze, paused or lost focus). */
    void clear() {
        queued = null;
    }
}
