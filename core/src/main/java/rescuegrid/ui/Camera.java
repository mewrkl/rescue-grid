package rescuegrid.ui;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Matrix4;

/**
 * Keeps the active rescuer centred in the view (decision 0040). Near a map edge
 * it shows dark space rather than clamping, because every level starts beside
 * the exit on an edge.
 */
public class Camera {

    private final int viewRows;
    private final int viewCols;
    private final int tileSize;
    private final OrthographicCamera view;
    private float offsetX;
    private float offsetY;
    private float bottomCover; // pixels at the bottom hidden by the training card

    public Camera(int viewRows, int viewCols, int tileSize) {
        this.viewRows = viewRows;
        this.viewCols = viewCols;
        this.tileSize = tileSize;
        this.view = new OrthographicCamera();
        // y-down, so row 0 of the level file is at the top.
        this.view.setToOrtho(true, viewCols * tileSize, viewRows * tileSize);
        this.offsetX = 0;
        this.offsetY = 0;
    }

    /** The rescuer is centred in the part of the view above these pixels. */
    public void setBottomCover(float pixels) {
        bottomCover = Math.max(0, pixels);
    }

    public float getBottomCover() {
        return bottomCover;
    }

    /** Position is in tiles and may be fractional while sliding. */
    public void follow(double row, double col) {
        float shownHeight = viewRows * tileSize - bottomCover;
        offsetX = (float) (col * tileSize - (viewCols * tileSize - tileSize) / 2.0);
        offsetY = (float) (row * tileSize - (shownHeight - tileSize) / 2.0);
    }

    /** Shake is in pixels. Rounded to whole pixels so tiles never land between pixels. */
    public Matrix4 getProjection(float shakeX, float shakeY) {
        view.position.set(Math.round(offsetX + shakeX) + viewCols * tileSize / 2f,
                Math.round(offsetY + shakeY) + viewRows * tileSize / 2f, 0);
        view.update();
        return view.combined;
    }

    /** Map pixels; the camera projection turns these into screen positions. */
    public float toMapX(double col) {
        return (float) (col * tileSize);
    }

    public float toMapY(double row) {
        return (float) (row * tileSize);
    }

    /** Screen pixels right now; can be off screen. */
    public float toScreenX(double col) {
        return toMapX(col) - offsetX;
    }

    public float toScreenY(double row) {
        return toMapY(row) - offsetY;
    }

    /** The first map column at least partly on screen. */
    public int getFirstCol() {
        return Math.max(0, (int) Math.floor(offsetX / tileSize));
    }

    /** Never below 0, even while the top margin shows. */
    public int getFirstRow() {
        return Math.max(0, (int) Math.floor(offsetY / tileSize));
    }

    /** True if any part of the tile is on screen and not behind the bottom cover. */
    public boolean isInView(double row, double col) {
        float x = toMapX(col) - offsetX;
        float y = toMapY(row) - offsetY;
        return x > -tileSize && x < viewCols * tileSize && y > -tileSize && y < viewRows * tileSize - bottomCover;
    }
}
