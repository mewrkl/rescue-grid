package rescuegrid.model;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import rescuegrid.assets.AssetManager;
import rescuegrid.graphics.Painter;
import rescuegrid.logic.InvalidMoveException;
import rescuegrid.model.rescuers.Rescuer;

/**
 * A person trapped in the building who loses condition every world tick and is
 * lost at 0. Each triage colour is a subclass that reacts differently when reached:
 * Minor follows, Serious is carried, Critical must be stabilised and fetched by backup.
 */
public abstract class Survivor implements Drawable {

    public static final int DEFAULT_CONDITION = 20; // world ticks a serious survivor lasts (60 s)
    /** Condition points per world tick of life, so types can drain at 1, 2 or 3 points a tick. */
    public static final int POINTS_PER_TICK = 2;
    private static final long IDLE_FRAME_MILLIS = 600;
    private static final long BUBBLE_FRAME_MILLIS = 350;

    private static final Color SKIN = Painter.rgb(232, 190, 150);
    private static final Color OUTLINE = Painter.rgb(40, 32, 24);
    private static final Color BAR_BACK = Painter.rgba(0, 0, 0, 160);
    private static final Color BAR_GOOD = Painter.rgb(74, 222, 128);
    private static final Color BAR_LOW = Painter.rgb(250, 204, 21);
    private static final Color BAR_CRITICAL = Painter.rgb(239, 68, 68);
    private static final Color DEBRIS = Painter.rgb(120, 104, 88);
    private static final Color DEBRIS_DARK = Painter.rgb(72, 62, 52);

    private int row;
    private int col;
    private int prevRow;           // tile before the last move, for drawing the slide
    private int prevCol;
    private final int maxCondition;
    private int condition;
    private boolean revealed;
    private boolean carried;
    private boolean following;
    private boolean trapped;
    private boolean rescued;
    private boolean lost;
    private int stepCount;

    /** ticksToLast: how many world ticks a serious survivor of this level would last. */
    public Survivor(int row, int col, int ticksToLast) {
        this.row = row;
        this.col = col;
        this.prevRow = row;
        this.prevCol = col;
        this.maxCondition = ticksToLast * POINTS_PER_TICK;
        this.condition = maxCondition;
        this.revealed = false;
        this.carried = false;
        this.following = false;
        this.trapped = false;
        this.rescued = false;
        this.lost = false;
    }

    /** "Minor", "Serious" or "Critical". */
    public abstract String getInjuryName();

    public abstract Color getTagColor();

    public abstract int getConditionLossPerTick();

    /** Shown in the objective panel; null if nothing is needed. */
    protected abstract String whatTheyNeed();

    /** The next thing the player should do, or null if nothing is needed. */
    public String getNeed() {
        if (trapped) {
            return "Trapped! Engineer (2): face them, press E";
        }
        return whatTheyNeed();
    }

    /** Follow, be carried, or refuse. */
    protected abstract void goWith(Rescuer rescuer) throws InvalidMoveException;

    public void reachedBy(Rescuer rescuer) throws InvalidMoveException {
        if (trapped) {
            throw new InvalidMoveException("Trapped under debris: the Engineer can lift it (E)");
        }
        goWith(rescuer);
    }

    /** Returns a message for the HUD. */
    public String treat(int amount) {
        condition = Math.min(maxCondition, condition + amount);
        return getInjuryName() + " survivor treated";
    }

    /** Only CriticalSurvivor returns true: it can't be moved and needs backup. */
    public boolean needsBackup() {
        return false;
    }

    /** True while a stretcher team is on its way. */
    public boolean isBackupComing() {
        return false;
    }

    public void backupArrived() {
        markRescued();
    }

    /** True if pressing Q next to them would call backup now. */
    public boolean canCallBackup() {
        return false;
    }

    public void callBackup() throws InvalidMoveException {
        throw new InvalidMoveException("Only critical (red) survivors need backup");
    }

    /** Called every frame; condition changes happen in tickCondition() instead. */
    public void update(double seconds) {
        // nothing by default
    }

    /** Called once per world tick. */
    public void tickCondition() {
        if (rescued || lost) {
            return;
        }
        condition -= getConditionLossPerTick();
        if (condition <= 0) {
            condition = 0;
            lost = true;
        }
    }

    public void freeFromDebris() throws InvalidMoveException {
        if (!trapped) {
            throw new InvalidMoveException("Nothing is pinning them down");
        }
        trapped = false;
    }

    /** Used by LevelLoader for survivors that start pinned under debris. */
    public void setTrapped(boolean trapped) {
        this.trapped = trapped;
    }

    public void reveal() {
        revealed = true;
    }

    public void markCarried() {
        carried = true;
    }

    public void markFollowing() {
        following = true;
    }

    public void markDropped(int row, int col) {
        carried = false;
        following = false;
        moveTo(row, col);
        prevRow = row;
        prevCol = col;
    }

    public void moveTo(int row, int col) {
        this.prevRow = this.row;
        this.prevCol = this.col;
        this.row = row;
        this.col = col;
        this.stepCount++;
    }

    public void markRescued() {
        carried = false;
        following = false;
        rescued = true;
    }

    public void markLost() {
        lost = true;
    }

    /** Training only: hides the survivor again at full condition so the timed part can be retried. */
    public void resetForRetry(int row, int col) {
        carried = false;
        following = false;
        rescued = false;
        lost = false;
        revealed = false;
        condition = maxCondition;
        markDropped(row, col);
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    /** progress runs from 0 (start of the step) to 1 (done). */
    public double getDrawRow(double progress) {
        return prevRow + (row - prevRow) * progress;
    }

    public double getDrawCol(double progress) {
        return prevCol + (col - prevCol) * progress;
    }

    public int getCondition() {
        return condition;
    }

    /** World ticks until lost if untreated; 0 once rescued or lost. */
    public int getTicksLeft() {
        if (rescued || lost) {
            return 0;
        }
        int loss = getConditionLossPerTick();
        return (condition + loss - 1) / loss; // rounded up
    }

    public int getMaxCondition() {
        return maxCondition;
    }

    public boolean isRevealed() {
        return revealed;
    }

    public boolean isCarried() {
        return carried;
    }

    public boolean isFollowing() {
        return following;
    }

    public boolean isTrapped() {
        return trapped;
    }

    public boolean isRescued() {
        return rescued;
    }

    public boolean isLost() {
        return lost;
    }

    public boolean isWaiting() {
        return !carried && !following && !rescued && !lost;
    }

    /** Draws in a square for the HUD and How to Play; the map uses drawOnMap(). */
    @Override
    public void draw(Painter painter, float x, float y, float size, AssetManager assets) {
        TextureRegion image = getMapFrame(assets, false); // facing us, as on the map
        if (image != null) {
            float width = size * AssetManager.TILE_PIXELS / AssetManager.CHARACTER_PIXELS;
            painter.image(image, x + (size - width) / 2, y, width, size);
        } else {
            drawFigure(painter, x, y, size);
            drawTag(painter, x, y, size);
        }
        drawOverlays(painter, x, y, size, true);
    }

    /** Draws 1.5 tiles tall like the rescuers; moving is true while following. */
    public void drawOnMap(Painter painter, float x, float y, float size, AssetManager assets, boolean moving) {
        drawOnMap(painter, x, y, size, assets, moving, true);
    }

    /** showBubble is false when the map already marks this survivor another way. */
    public void drawOnMap(Painter painter, float x, float y, float size, AssetManager assets, boolean moving,
                          boolean showBubble) {
        TextureRegion image = getMapFrame(assets, moving);
        if (image == null) {
            draw(painter, x, y, size, assets);
            return;
        }
        float height = size * AssetManager.CHARACTER_PIXELS / AssetManager.TILE_PIXELS;
        painter.image(image, x, y + size - height, size, height);
        drawOverlays(painter, x, y, size, false); // on the map a timer under them replaces the bar
        if (showBubble && isWaiting() && !isBackupComing()) { // once backup is coming, the flare shows instead
            drawHelpBubble(painter, x, y, size, assets);
        }
    }

    /** 3/4 of a tile draws the 16 px bubble at exactly 3x, so its pixels stay square. */
    private void drawHelpBubble(Painter painter, float x, float y, float size, AssetManager assets) {
        int frame = (int) ((System.currentTimeMillis() / BUBBLE_FRAME_MILLIS) % 2);
        TextureRegion bubble = assets.getFrame("emote", 0, frame, AssetManager.TILE_PIXELS, AssetManager.TILE_PIXELS);
        if (bubble != null) {
            float bubbleSize = size * 0.75f;
            painter.image(bubble, x + size * 0.45f, y - size * 1.05f, bubbleSize, bubbleSize);
        }
    }

    /** By default two idle frames alternate; MinorSurvivor overrides this to walk and wave. */
    protected TextureRegion getMapFrame(AssetManager assets, boolean moving) {
        int frame = (int) ((System.currentTimeMillis() / IDLE_FRAME_MILLIS + row + col) % 2);
        return assets.getFrame(getImageKey(), 0, frame, AssetManager.TILE_PIXELS, AssetManager.CHARACTER_PIXELS);
    }

    /** The way they last moved, or DOWN if they haven't. */
    protected Direction getMoveDirection() {
        for (Direction direction : Direction.values()) {
            if (direction.getRowChange() == row - prevRow && direction.getColChange() == col - prevCol) {
                return direction;
            }
        }
        return Direction.DOWN;
    }

    /** The walk animation alternates feet with this. */
    protected int getStepCount() {
        return stepCount;
    }

    /** Debris, badges and (in the HUD and menus) the condition bar. */
    private void drawOverlays(Painter painter, float x, float y, float size, boolean conditionBar) {
        if (trapped) {
            drawDebris(painter, x, y, size);
        }
        drawExtras(painter, x, y, size);
        if (conditionBar) {
            drawConditionBar(painter, x, y, size);
        }
    }

    public String getImageKey() {
        return "survivor_" + getInjuryName().toLowerCase();
    }

    /** Fallback when there is no sprite: a person waving, shirt in the triage colour. */
    protected void drawFigure(Painter painter, float x, float y, float size) {
        float head = size / 4;
        float cx = x + size / 2;
        float bodyX = cx - size / 6;
        float bodyY = y + size * 2 / 5;
        painter.fillRect(getTagColor(), bodyX, bodyY, size / 3, size * 2 / 5);
        painter.fillRect(getTagColor(), cx + size / 6 - 2, y + size / 5, size / 12, size / 4);   // raised arm
        painter.outlineRect(OUTLINE, bodyX, bodyY, size / 3, size * 2 / 5, 1);
        painter.fillOval(SKIN, cx - head / 2, y + size / 6, head, head);
        painter.outlineOval(OUTLINE, cx - head / 2, y + size / 6, head, head, 1);
    }

    /** Hook for subclass badges, such as the critical survivor's backup countdown. */
    protected void drawExtras(Painter painter, float x, float y, float size) {
        // nothing by default
    }

    private void drawTag(Painter painter, float x, float y, float size) {
        float tag = size / 5;
        painter.fillRect(getTagColor(), x + 3, y + 3, tag, tag);
        painter.outlineRect(OUTLINE, x + 3, y + 3, tag, tag, 1);
    }

    private void drawDebris(Painter painter, float x, float y, float size) {
        float block = size / 4;
        float top = y + size * 3 / 5;
        painter.fillRect(DEBRIS, x + size / 8, top, block * 1.4f, block);
        painter.fillRect(DEBRIS_DARK, x + size / 8 + block, top - block / 3, block * 1.2f, block);
        painter.fillRect(DEBRIS, x + size / 2, top + block / 6, block * 1.5f, block * 0.9f);
        painter.outlineRect(OUTLINE, x + size / 8, top, block * 1.4f, block, 1);
        painter.outlineRect(OUTLINE, x + size / 2, top + block / 6, block * 1.5f, block * 0.9f, 1);
    }

    private void drawConditionBar(Painter painter, float x, float y, float size) {
        float barWidth = size * 3 / 4;
        float barX = x + (size - barWidth) / 2;
        float barY = y + size - size / 10;
        float ratio = (float) condition / maxCondition;
        painter.fillRect(BAR_BACK, barX - 1, barY - 1, barWidth + 2, size / 16 + 2);
        painter.fillRect(ratio > 0.5f ? BAR_GOOD : ratio > 0.25f ? BAR_LOW : BAR_CRITICAL,
                barX, barY, barWidth * ratio, size / 16);
    }

    protected static Color getSkinColor() {
        return SKIN;
    }

    protected static Color getOutlineColor() {
        return OUTLINE;
    }
}
