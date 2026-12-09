package rescuegrid.model.tiles;

import com.badlogic.gdx.graphics.Color;

import rescuegrid.assets.AssetManager;
import rescuegrid.graphics.Painter;
import rescuegrid.model.GameBoard;

/**
 * A wall with a red fire extinguisher hanging on it. Walking into it takes the
 * extinguisher (takeExtinguisher), leaving an empty bracket. Place it on a wall
 * with floor below, so its brick front (and the extinguisher) faces the player.
 * Written in level files as 'Z' (decision 0033).
 */
public class ExtinguisherWall extends Wall {

    private static final Color RED = Painter.rgb(214, 40, 40);
    private static final Color RED_DARK = Painter.rgb(140, 22, 26);
    private static final Color RED_LIGHT = Painter.rgb(246, 110, 100);
    private static final Color METAL = Painter.rgb(190, 194, 204);
    private static final Color HOSE = Painter.rgb(30, 30, 34);
    private static final Color LABEL = Painter.rgb(245, 240, 225);

    private boolean taken;

    public ExtinguisherWall(int row, int col) {
        super(row, col);
    }

    /** The first walk into it takes the extinguisher; after that it is a plain wall with a bracket. */
    @Override
    public boolean takeExtinguisher() {
        if (taken) {
            return false;
        }
        taken = true;
        return true;
    }

    @Override
    public void draw(Painter painter, float x, float y, float size, AssetManager assets) {
        super.draw(painter, x, y, size, assets);
        drawExtinguisher(painter, x, y, size);
    }

    @Override
    public void drawOnBoard(Painter painter, float x, float y, float size, AssetManager assets, GameBoard board) {
        super.drawOnBoard(painter, x, y, size, assets, board);
        drawExtinguisher(painter, x, y, size);
    }

    /** In sprite pixels (16 per tile): a bracket, and while it is there a red cylinder with a hose. */
    private void drawExtinguisher(Painter painter, float x, float y, float size) {
        float p = size / 16;
        painter.fillRect(METAL, x + 5 * p, y + 12 * p, 6 * p, p);           // the bracket
        if (taken) {
            painter.fillRect(METAL, x + 5 * p, y + 6 * p, p, 6 * p);
            painter.fillRect(METAL, x + 10 * p, y + 6 * p, p, 6 * p);
            return;
        }
        painter.fillRect(HOSE, x + 7 * p, y + 2 * p, 3 * p, p);             // handle
        painter.fillRect(METAL, x + 7 * p, y + 3 * p, 2 * p, p);            // valve
        painter.fillRect(RED_DARK, x + 6 * p, y + 4 * p, 4 * p, 10 * p);    // the cylinder, outline
        painter.fillRect(RED, x + 6 * p, y + 4 * p, 3 * p, 9 * p);
        painter.fillRect(RED_LIGHT, x + 6 * p, y + 5 * p, p, 7 * p);        // shine
        painter.fillRect(LABEL, x + 7 * p, y + 8 * p, 2 * p, 2 * p);        // label
        painter.fillRect(HOSE, x + 10 * p, y + 3 * p, p, 8 * p);            // hose down the side
        painter.fillRect(HOSE, x + 10 * p, y + 11 * p, 2 * p, p);
    }
}
