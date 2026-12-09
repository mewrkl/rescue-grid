package rescuegrid.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import rescuegrid.assets.AssetManager;
import rescuegrid.graphics.Painter;
import rescuegrid.logic.StretcherTeam;
import rescuegrid.model.Direction;
import rescuegrid.model.GameBoard;

/**
 * Draws a stretcher team (logic.StretcherTeam decides where they are and when
 * the survivor is rescued): two paramedics with the stretcher between them,
 * or "Saved!" rising from the EXIT. Only the tiles you have explored show them.
 */
final class BackupTeam {

    private static final long STEP_FRAME_MILLIS = 180;
    private static final Color SAVED = Painter.rgb(74, 222, 128);
    private static final Color SAVED_BOX = Painter.rgba(10, 10, 10, 200);

    private BackupTeam() {
    }

    static void draw(StretcherTeam team, Painter painter, Camera camera, AssetManager assets, GameBoard board,
                     int size) {
        StretcherTeam.Phase phase = team.getPhase();
        if (phase == StretcherTeam.Phase.RADIO || phase == StretcherTeam.Phase.DONE) {
            return;
        }
        if (phase == StretcherTeam.Phase.SAVED) {
            int[] exit = team.getExit();
            float rise = (float) (team.getPhaseSeconds() / StretcherTeam.SAVED_SECONDS) * size * 0.6f;
            painter.textOnBox("Saved!", SAVED, SAVED_BOX, camera.toMapX(exit[1]) + size / 2f,
                    camera.toMapY(exit[0]) - size * 0.6f - rise, 4);
            return;
        }
        double[] front = team.getFront();
        double[] back = team.getBack();
        boolean moving = phase != StretcherTeam.Phase.LIFTING && !team.isBlocked();
        Direction facing = heading(back, front, phase);
        boolean showFront = isSeen(board, front);
        boolean showBack = back != null && isSeen(board, back);

        List<Runnable> drawings = new ArrayList<>();
        List<double[]> order = new ArrayList<>();
        if (showFront) {
            order.add(new double[] {front[0], drawings.size()});
            drawings.add(() -> drawMedic(painter, camera, assets, front, facing, moving, 0, size));
        }
        if (showBack) {
            order.add(new double[] {back[0], drawings.size()});
            drawings.add(() -> drawMedic(painter, camera, assets, back, facing, moving, 1, size));
        }
        if (showFront || showBack) {
            double[] middle = back == null ? front : new double[] {(front[0] + back[0]) / 2, (front[1] + back[1]) / 2};
            boolean across = facing == Direction.LEFT || facing == Direction.RIGHT;
            order.add(new double[] {middle[0] + 0.01, drawings.size()});
            drawings.add(() -> drawStretcher(painter, camera, assets, middle, across, team.isCarrying(), size));
        }
        order.sort((a, b) -> Double.compare(a[0], b[0])); // further up the screen is drawn first
        for (double[] entry : order) {
            drawings.get((int) entry[1]).run();
        }
    }

    private static void drawMedic(Painter painter, Camera camera, AssetManager assets, double[] spot,
                                  Direction facing, boolean moving, int offset, int size) {
        int frame = moving ? 1 + (int) ((System.currentTimeMillis() / STEP_FRAME_MILLIS + offset) % 2) : 0;
        TextureRegion image = assets.getFrame("paramedic", facing.ordinal(), frame,
                AssetManager.TILE_PIXELS, AssetManager.CHARACTER_PIXELS);
        if (image == null) {
            return;
        }
        float height = size * AssetManager.CHARACTER_PIXELS / (float) AssetManager.TILE_PIXELS;
        painter.image(image, camera.toMapX(spot[1]), camera.toMapY(spot[0]) + size - height, size, height);
    }

    private static void drawStretcher(Painter painter, Camera camera, AssetManager assets, double[] spot,
                                      boolean across, boolean carrying, int size) {
        int frame = (across ? 0 : 2) + (carrying ? 1 : 0);
        TextureRegion image = assets.getFrame("stretcher", 0, frame, AssetManager.TILE_PIXELS,
                AssetManager.TILE_PIXELS);
        if (image != null) {
            painter.image(image, camera.toMapX(spot[1]), camera.toMapY(spot[0]) - size * 0.2f, size, size);
        }
    }

    /** The way the team faces: from the back paramedic towards the front one. */
    private static Direction heading(double[] back, double[] front, StretcherTeam.Phase phase) {
        if (back == null || (back[0] == front[0] && back[1] == front[1])) {
            return phase == StretcherTeam.Phase.WALKING_OUT ? Direction.DOWN : Direction.UP;
        }
        double dRow = front[0] - back[0];
        double dCol = front[1] - back[1];
        if (Math.abs(dCol) >= Math.abs(dRow)) {
            return dCol >= 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dRow >= 0 ? Direction.DOWN : Direction.UP;
    }

    private static boolean isSeen(GameBoard board, double[] spot) {
        int row = (int) Math.round(spot[0]);
        int col = (int) Math.round(spot[1]);
        return board.inBounds(row, col) && board.getTile(row, col).isExplored();
    }
}
