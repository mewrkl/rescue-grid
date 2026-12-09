package rescuegrid.model.rescuers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import rescuegrid.assets.AssetManager;
import rescuegrid.graphics.Painter;
import rescuegrid.logic.InvalidMoveException;
import rescuegrid.model.Direction;
import rescuegrid.model.Drawable;
import rescuegrid.model.GameBoard;
import rescuegrid.model.Survivor;
import rescuegrid.model.tiles.Tile;

/**
 * A member of the rescue team: a Medic, Engineer or DogHandler, each with its own
 * specialAction(). Health, cooldown and the move timer change only through
 * takeDamage(), startCooldown() and tick().
 */
public abstract class Rescuer implements Drawable {

    public static final int MAX_HEALTH = 5;
    public static final double STEP_DELAY = 0.15;       // seconds per tile
    public static final double CARRY_STEP_DELAY = 0.30; // seconds per tile while carrying
    /** After the key is released mid-step, the rest of the slide takes at most this long. */
    public static final double FINISH_SECONDS = 0.04;
    private static final double EASE = 0.5; // 0 = even speed; 1 = full ease-out (fast start, gentle stop)

    private static final double HURT_FLASH_SECONDS = 0.4;
    private static final Color SHADOW = Painter.rgba(0, 0, 0, 70);
    private static final Color OUTLINE = Painter.rgb(20, 20, 24);
    private static final Color HURT = Painter.rgb(255, 40, 40);
    private static final Color CARRY_BADGE = Painter.rgb(236, 196, 40);

    private int row;
    private int col;
    private int prevRow;            // where the last step started, for sliding
    private int prevCol;
    private int health;
    private Survivor carriedSurvivor;
    private Survivor follower;      // a minor survivor walking one tile behind
    private Direction facing;
    private double specialCooldown; // seconds until the special can be used again
    private double moveTimer;       // seconds until the next step is allowed (below 0: time owed to the next step)
    private double stepDuration;    // seconds
    private double slideLeft;       // seconds left of the sliding picture (can end before moveTimer)
    private double slideLength;     // seconds
    private double hurtFlash;       // seconds left of the red hurt flash
    private double kneelSeconds;    // seconds left kneeling (the Medic treating someone)
    private int stepCount;          // steps taken, so the walk alternates left and right foot

    public Rescuer(int row, int col) {
        this.row = row;
        this.col = col;
        this.prevRow = row;
        this.prevCol = col;
        this.health = MAX_HEALTH;
        this.carriedSurvivor = null;
        this.follower = null;
        this.facing = Direction.DOWN;
        this.specialCooldown = 0;
        this.moveTimer = 0;
        this.stepDuration = 0;
        this.hurtFlash = 0;
    }

    /** Returns a short HUD message, or throws if the ability can't be used right now. */
    public abstract String specialAction(GameBoard board) throws InvalidMoveException;

    public abstract String getSpecialName();

    public abstract String getSpecialSound();

    public abstract double getCooldownSeconds();

    public abstract String getName();

    public abstract String getImageKey();

    public abstract Color getFallbackColor();

    /** The role symbol: red cross, hard hat or paw. */
    protected abstract void drawRoleIcon(Painter painter, float x, float y, float size);

    public void tick(double seconds) {
        // A step that ends mid-frame carries the leftover into the next one so held
        // walking keeps an even pace; standing still owes nothing.
        moveTimer = moveTimer > 0 ? moveTimer - seconds : 0;
        slideLeft = Math.max(0, slideLeft - seconds);
        specialCooldown = Math.max(0, specialCooldown - seconds);
        hurtFlash = Math.max(0, hurtFlash - seconds);
        kneelSeconds = Math.max(0, kneelSeconds - seconds);
    }

    public static final double KNEEL_SECONDS = 0.8;
    private static final int KNEEL_PIXELS = 4; // how far the body drops

    protected void startKneel() {
        kneelSeconds = KNEEL_SECONDS;
    }

    public boolean isKneeling() {
        return kneelSeconds > 0;
    }

    /** For the effect on the map; null unless overridden (the Medic returns who it treated). */
    public Survivor getLastHelped() {
        return null;
    }

    public boolean canStep() {
        return moveTimer <= 1e-9; // rounding: 0.10 - 6 frames of 1/60 s is a hair above 0
    }

    public boolean canUseSpecial() {
        return specialCooldown <= 0;
    }

    /** Subclasses call this after a successful special action. */
    protected void startCooldown() {
        specialCooldown = getCooldownSeconds();
    }

    /** Used after a miss, so it doesn't cost the full wait. */
    protected void startShortCooldown(double seconds) {
        specialCooldown = Math.min(seconds, getCooldownSeconds());
    }

    public double getStepDelay() {
        return isCarrying() ? CARRY_STEP_DELAY : STEP_DELAY;
    }

    /** Does no checks: the caller must already have checked the step is legal. */
    public void moveTo(int newRow, int newCol) {
        prevRow = row;
        prevCol = col;
        row = newRow;
        col = newCol;
        stepCount++;
        stepDuration = getStepDelay();
        moveTimer = stepDuration + Math.min(0, moveTimer); // the leftover from the last step
        slideLength = stepDuration;
        slideLeft = moveTimer;
        if (carriedSurvivor != null) {
            carriedSurvivor.moveTo(row, col);
        }
        if (follower != null) {
            follower.moveTo(prevRow, prevCol); // steps into the tile we just left
        }
    }

    /** Copies the previous role's position, facing, step in progress and survivors. */
    public void takeOver(Rescuer previous) {
        row = previous.row;
        col = previous.col;
        prevRow = previous.prevRow;
        prevCol = previous.prevCol;
        facing = previous.facing;
        stepCount = previous.stepCount;
        moveTimer = previous.moveTimer;
        stepDuration = previous.stepDuration;
        slideLeft = previous.slideLeft;
        slideLength = previous.slideLength;
        carriedSurvivor = previous.carriedSurvivor;
        follower = previous.follower;
        previous.carriedSurvivor = null;
        previous.follower = null;
    }

    public void moveTo(Tile target) {
        moveTo(target.getRow(), target.getCol());
    }

    public void setFacing(Direction facing) {
        this.facing = facing;
    }

    public Direction getFacing() {
        return facing;
    }

    /** Tiles the ability reaches, for the map; null if it only acts on the faced tile. */
    public boolean[][] getAbilityReach(GameBoard board) {
        return null;
    }

    /** Null if off the map. */
    public Tile getFacedTile(GameBoard board) {
        return board.getTile(row + facing.getRowChange(), col + facing.getColChange());
    }

    /** Part-way between tiles during a step, so movement slides. */
    public double getDrawRow() {
        return prevRow + (row - prevRow) * stepProgress();
    }

    public double getDrawCol() {
        return prevCol + (col - prevCol) * stepProgress();
    }

    /** 0.0 to 1.0 over a step, eased out so the rescuer answers the key at once. */
    public double stepProgress() {
        if (slideLength <= 0 || slideLeft <= 0) {
            return 1.0;
        }
        double t = 1.0 - slideLeft / slideLength;
        return t + EASE * t * (1.0 - t);
    }

    /**
     * Called when the key is released: finishes the slide within FINISH_SECONDS
     * without a jump. Only the picture hurries; the next step still waits the full
     * step time, so tapping is no faster than holding.
     */
    public void finishSlide() {
        if (slideLeft <= FINISH_SECONDS) {
            return;
        }
        double t = 1.0 - slideLeft / slideLength;
        slideLeft = FINISH_SECONDS;
        slideLength = FINISH_SECONDS / (1.0 - t);
    }

    /**
     * Used while the game is frozen: only the slide moves on, so it ends on its
     * tile instead of finishing after play resumes.
     */
    public void settleSlide(double seconds) {
        slideLeft = Math.max(0, slideLeft - seconds);
    }

    public void takeDamage(int amount) {
        health = Math.max(0, health - amount);
        hurtFlash = HURT_FLASH_SECONDS;
    }

    public boolean isDowned() {
        return health <= 0;
    }

    /** Training only: back to full health after the aftershock drill. */
    public void recover() {
        health = MAX_HEALTH;
    }

    /** Training only. */
    public void clearCooldown() {
        specialCooldown = 0;
    }

    public void pickUp(Survivor survivor) {
        if (carriedSurvivor != null) {
            return;
        }
        carriedSurvivor = survivor;
        survivor.markCarried();
        survivor.moveTo(row, col);
    }

    public void lead(Survivor survivor) {
        if (follower != null) {
            return;
        }
        follower = survivor;
        survivor.markFollowing();
    }

    /** Used when the follower is lost; returns them, or null. */
    public Survivor releaseFollower() {
        Survivor released = follower;
        if (released != null) {
            released.markDropped(released.getRow(), released.getCol());
            follower = null;
        }
        return released;
    }

    /** At the Exit: rescues the carried survivor and the follower; returns how many. */
    public int deliverAll() {
        int saved = 0;
        if (deliverSurvivor() != null) {
            saved++;
        }
        if (follower != null) {
            follower.markRescued();
            follower = null;
            saved++;
        }
        return saved;
    }

    /** The survivor on this tile, else on the faced tile, or null. */
    public Survivor findSurvivorNearby(GameBoard board) {
        Survivor here = board.getSurvivorAt(row, col);
        if (here != null) {
            return here;
        }
        Tile faced = getFacedTile(board);
        return faced == null ? null : board.getSurvivorAt(faced.getRow(), faced.getCol());
    }

    public boolean canCallBackup(GameBoard board) {
        Survivor survivor = findSurvivorNearby(board);
        return survivor != null && survivor.canCallBackup();
    }

    /** The HUD dims E when false. The Dog Handler can always sniff; the others override this. */
    public boolean hasSpecialTarget(GameBoard board) {
        return true;
    }

    public String callBackup(GameBoard board) throws InvalidMoveException {
        Survivor survivor = findSurvivorNearby(board);
        if (survivor == null) {
            throw new InvalidMoveException("Stand on or face a critical survivor to call backup");
        }
        survivor.callBackup(); // each survivor type decides if it needs backup
        return "Backup is on the way. You can keep searching";
    }

    /** Returns the dropped survivor, or null. */
    public Survivor dropSurvivor() {
        Survivor dropped = carriedSurvivor;
        if (dropped != null) {
            dropped.markDropped(row, col);
            carriedSurvivor = null;
        }
        return dropped;
    }

    /** Marks the carried survivor rescued and returns them, or null. */
    public Survivor deliverSurvivor() {
        Survivor delivered = carriedSurvivor;
        if (delivered != null) {
            delivered.markRescued();
            carriedSurvivor = null;
        }
        return delivered;
    }

    public boolean isCarrying() {
        return carriedSurvivor != null;
    }

    public boolean isLeading() {
        return follower != null;
    }

    public Survivor getFollower() {
        return follower;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getHealth() {
        return health;
    }

    public Survivor getCarriedSurvivor() {
        return carriedSurvivor;
    }

    public double getSpecialCooldown() {
        return specialCooldown;
    }

    /** Draws in a square for the HUD and menus, with the narrower sprite centred. */
    @Override
    public void draw(Painter painter, float x, float y, float size, AssetManager assets) {
        TextureRegion image = assets.getFrame(getImageKey(), Direction.DOWN.ordinal(), 0,
                AssetManager.TILE_PIXELS, AssetManager.CHARACTER_PIXELS);
        if (image != null) {
            float width = size * AssetManager.TILE_PIXELS / AssetManager.CHARACTER_PIXELS;
            painter.image(image, x + (size - width) / 2, y, width, size);
        } else {
            drawFallback(painter, x, y, size);
        }
        drawBadges(painter, x, y, size, assets);
    }

    /** The sprite is 1.5 tiles tall, so the head reaches into the tile above. */
    public void drawOnMap(Painter painter, float x, float y, float size, AssetManager assets) {
        TextureRegion image = assets.getFrame(getImageKey(), facing.ordinal(), getWalkFrame(),
                AssetManager.TILE_PIXELS, AssetManager.CHARACTER_PIXELS);
        if (image == null) {
            draw(painter, x, y, size, assets);
            return;
        }
        float height = size * AssetManager.CHARACTER_PIXELS / AssetManager.TILE_PIXELS;
        if (isKneeling()) {
            // Kneeling: leave out the bottom rows so the body drops a few pixels.
            int rows = AssetManager.CHARACTER_PIXELS - KNEEL_PIXELS;
            // Frames are stored flipped (y-down), so their region starts at the bottom edge:
            // flip a copy back, take the top rows, and flip it again.
            TextureRegion upper = new TextureRegion(image);
            upper.flip(false, true);
            upper.setRegion(upper.getRegionX(), upper.getRegionY(), AssetManager.TILE_PIXELS, rows);
            upper.flip(false, true);
            float upperHeight = size * rows / AssetManager.TILE_PIXELS;
            painter.image(upper, x, y + size - upperHeight, size, upperHeight);
            drawBadges(painter, x, y + size - upperHeight, size, assets);
            return;
        }
        painter.image(image, x, y + size - height, size, height);
        drawBadges(painter, x, y + size - height, size, assets);
    }

    /** 0 standing, then 1 and 2 on alternate steps while a step is under way. */
    protected int getWalkFrame() {
        if (stepProgress() >= 1.0) {
            return 0;
        }
        return 1 + stepCount % 2;
    }

    private void drawBadges(Painter painter, float x, float y, float size, AssetManager assets) {
        if (isCarrying()) {
            drawCarryBadge(painter, x, y, size, assets);
        }
        if (hurtFlash > 0) {
            Color flash = new Color(HURT);
            flash.a = (float) (0.63 * hurtFlash / HURT_FLASH_SECONDS);
            painter.fillOval(flash, x + size / 8, y + size / 8, size * 3 / 4, size * 3 / 4);
        }
    }

    /** Placeholder when there is no sprite; the dot shows which way they face. */
    private void drawFallback(Painter painter, float x, float y, float size) {
        float margin = size / 8;
        float body = size - 2 * margin;
        painter.fillOval(SHADOW, x + size / 5, y + size * 3 / 4, size * 3 / 5, size / 5);
        painter.fillOval(getFallbackColor(), x + margin, y + margin, body, body);
        painter.outlineOval(OUTLINE, x + margin, y + margin, body, body, 2);
        drawRoleIcon(painter, x, y, size);

        float dot = size / 8;
        float dotX = x + size / 2 + facing.getColChange() * size * 0.34f - dot / 2;
        float dotY = y + size / 2 + facing.getRowChange() * size * 0.34f - dot / 2;
        painter.fillOval(Color.WHITE, dotX, dotY, dot, dot);
        painter.outlineOval(OUTLINE, dotX, dotY, dot, dot, 1);
    }

    private void drawCarryBadge(Painter painter, float x, float y, float size, AssetManager assets) {
        float badge = size / 3;
        float badgeX = x + size - badge;
        TextureRegion icon = assets.getImage("carry_icon");
        if (icon != null) {
            painter.image(icon, badgeX, y, badge, badge);
            return;
        }
        painter.fillOval(CARRY_BADGE, badgeX, y, badge, badge);
        painter.outlineOval(OUTLINE, badgeX, y, badge, badge, 1);
        painter.fillOval(OUTLINE, badgeX + badge / 3, y + badge / 5, badge / 3, badge / 3);
    }
}
