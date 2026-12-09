package rescuegrid.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;

import rescuegrid.model.GameBoard;

/**
 * The minimap in the top-left corner of the map view (decision 0037; it used to
 * sit at the bottom of the side panel). A small dark card with a "MAP" heading,
 * sized to the level. GamePanel makes it see-through when something you need to
 * see is under it.
 */
class MinimapCard extends Table {

    private static final float MAX_WIDTH = 192;
    private static final float MAX_HEIGHT = 144;

    private final Minimap minimap;
    private final IconSlot mapSlot;
    private final Cell<IconSlot> mapCell;
    private int mapScale = 4;

    MinimapCard(UiStyle style, BaseScreen screen) {
        setBackground(style.smallCard());
        Label heading = style.pixelLabel("MAP", 8, UiStyle.TEXT_SECONDARY);
        add(heading).left().row();
        minimap = new Minimap();
        mapSlot = screen.icon((painter, x, y, size, assets) -> minimap.draw(painter, x, y, mapScale, assets), 32);
        mapCell = add(mapSlot).padTop(8);
    }

    /** Fades the card and the map drawn in it together. */
    void setOpacity(float opacity) {
        getColor().a = opacity;
        minimap.setOpacity(opacity);
    }

    /** A new level: the biggest whole-pixel scale that fits the card. */
    void setBoard(GameBoard board) {
        minimap.setBoard(board);
        int byWidth = (int) ((MAX_WIDTH - 2) / board.getCols());
        int byHeight = (int) ((MAX_HEIGHT - 2) / board.getRows());
        mapScale = Math.max(1, Math.min(byWidth, byHeight));
        float width = board.getCols() * mapScale;
        float height = board.getRows() * mapScale;
        mapSlot.setSize(width, height);
        mapCell.size(width, height);
        invalidateHierarchy();
    }
}
