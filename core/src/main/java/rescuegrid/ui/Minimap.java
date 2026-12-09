package rescuegrid.ui;

import com.badlogic.gdx.graphics.Color;

import rescuegrid.assets.AssetManager;
import rescuegrid.graphics.Painter;
import rescuegrid.model.Drawable;
import rescuegrid.model.GameBoard;
import rescuegrid.model.Survivor;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.tiles.Tile;

/**
 * The corner map: explored tiles, the exit, the rescuer and revealed
 * survivors. Here size means pixels per tile.
 */
public class Minimap implements Drawable {

    private static final Color BACKGROUND = Painter.rgba(0, 0, 0, 210);
    private static final Color FRAME = Painter.rgba(255, 255, 255, 70);
    private static final Color EXIT = Painter.rgb(74, 222, 128);
    private static final Color SURVIVOR = Painter.rgb(250, 204, 21);
    private static final int BLINK_MILLIS = 400;

    private GameBoard board;
    private float opacity = 1f;              // below 1 while something you need is under the card
    private final Color scratch = new Color();

    public Minimap() {
        this.board = null;
    }

    public void setBoard(GameBoard board) {
        this.board = board;
    }

    /** 1 = solid; less lets the map show through (the card's own fade can't reach this drawing). */
    public void setOpacity(float opacity) {
        this.opacity = opacity;
    }

    private Color faded(Color color) {
        return scratch.set(color.r, color.g, color.b, color.a * opacity);
    }

    @Override
    public void draw(Painter painter, float x, float y, float size, AssetManager assets) {
        if (board == null) {
            return;
        }
        float width = board.getCols() * size;
        float height = board.getRows() * size;
        painter.outlineRect(faded(FRAME), x - 1, y - 1, width + 2, height + 2, 1);
        painter.fillRect(faded(BACKGROUND), x, y, width, height);

        // 1. Explored tiles in their own colour (the exit stands out in bright green).
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                Tile tile = board.getTile(row, col);
                if (tile.isExplored()) {
                    painter.fillRect(faded(tile.isExit() ? EXIT : tile.getFallbackColor()),
                            x + col * size, y + row * size, size, size);
                }
            }
        }

        // 2. Revealed survivors, blinking so they catch your eye.
        boolean blinkOn = (System.currentTimeMillis() / BLINK_MILLIS) % 2 == 0;
        if (blinkOn) {
            for (Survivor survivor : board.getSurvivors()) {
                if (survivor.isWaiting() && survivor.isRevealed()) {
                    painter.fillRect(faded(SURVIVOR), x + survivor.getCol() * size, y + survivor.getRow() * size,
                            size, size);
                }
            }
        }

        // 3. The rescuer on the map as a dot in their role's colour.
        Rescuer rescuer = board.getActiveRescuer();
        float dot = size * 2;
        float centerX = x + rescuer.getCol() * size + size / 2;
        float centerY = y + rescuer.getRow() * size + size / 2;
        painter.fillOval(faded(rescuer.getFallbackColor()), centerX - dot / 2, centerY - dot / 2, dot, dot);
        painter.outlineOval(faded(Color.WHITE), centerX - dot / 2, centerY - dot / 2, dot, dot, 1);
    }
}
