package rescuegrid.ui;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;

import rescuegrid.graphics.Painter;
import rescuegrid.logic.LevelData;
import rescuegrid.logic.Objective;
import rescuegrid.logic.TurnManager;
import rescuegrid.logic.Tutorial;
import rescuegrid.model.Extinguisher;
import rescuegrid.model.GameBoard;
import rescuegrid.model.rescuers.DogHandler;
import rescuegrid.model.rescuers.Engineer;
import rescuegrid.model.rescuers.Medic;
import rescuegrid.model.rescuers.Rescuer;

/**
 * The panel right of the map: time, next aftershock, survivors and objectives,
 * team health, abilities, who is with you, and keys. Everything has a label, so
 * nothing is told by colour alone. It only reads the game.
 */
public class HudPanel extends Table {

    public static final int WIDTH = 256;

    private static final float CONTENT_WIDTH = WIDTH - 48;
    private static final double AFTERSHOCK_ALERT_SECONDS = 5.0;
    private static final int TEAM_SIZE = 3;
    private static final int MAX_SURVIVORS = 6;
    private static final int OBJECTIVE_LINES = 3;
    private static final float ICON_SIZE = 32;
    private static final float PIP_SIZE = 28;
    private static final float SECTION_GAP = 12;
    private static final float DIMMED = 0.5f;       // alpha for an action that can't be used now
    private static final Color OPEN_BOX = Painter.rgba(255, 255, 255, 50);
    private static final double LOST_FLASH_SECONDS = 2.0; // a box flashes red when someone is lost

    private final Label levelLabel;
    private final Label insideCount;   // "2 inside · 3 saved · 1 lost", in words over the boxes
    private final Label savedCount;
    private final Label lostCount;
    private long lostFlashUntil;       // System.nanoTime() until which the newest lost box flashes
    private final Label timeLabel;
    private final ProgressBar aftershockBar;
    private final Label aftershockSeconds;
    private final SurvivorPip[] pips;
    private final IconSlot[] pipSlots;
    private final Drawable doneBox;
    private final Drawable openBox;
    private final Image[] objectiveBoxes;
    private final Label[] objectiveLines;
    private final Label[] numberLabels;
    private final Label[] nameLabels;
    private final HealthBar[] healthBars;
    private final Table abilityRow;
    private final Label abilityLabel;
    private final ProgressBar cooldownBar;
    private final Table backupRow;
    private final Table sprayRow;
    private final CarriedSurvivor carried;
    private final Label carryingLabel;
    private final CarriedSurvivor follower;
    private final Label leadingLabel;
    private final UiStyle style;
    private final Table aftershockSection;
    private final Table objectiveSection;
    private final Table keysSection;
    private final Table trainingSection;
    private final Cell<Table> aftershockCell;
    private final Cell<Table> objectiveCell;
    private final Cell<Table> bottomCell;
    private int shownTrainingStep = -1;

    public HudPanel(UiStyle style, BaseScreen screen) {
        setBackground(style.solid(UiStyle.BACKGROUND));
        top().left().pad(12, 24, 12, 24);
        defaults().left();

        levelLabel = style.pixelLabel("LEVEL 1", 16, UiStyle.TEXT);
        timeLabel = style.label("Time 0:00", UiStyle.TEXT_SECONDARY);
        Table top = new Table();
        top.add(levelLabel).expandX().left();
        top.add(timeLabel).right();
        add(top).width(CONTENT_WIDTH).row();

        // Hidden in training, where the panel lists the steps instead.
        aftershockSection = new Table();
        aftershockSection.defaults().left();
        aftershockSection.add(heading(style, "NEXT AFTERSHOCK")).padTop(SECTION_GAP).row();
        aftershockBar = new ProgressBar(0, 1, 0.001f, false, style.meterStyle());
        aftershockSeconds = style.label("0 s", UiStyle.TEXT_SECONDARY);
        Table shock = new Table();
        shock.add(aftershockBar).expandX().fillX();
        shock.add(aftershockSeconds).width(32).padLeft(8).right();
        aftershockSection.add(shock).width(CONTENT_WIDTH).padTop(8).row();
        aftershockCell = add(aftershockSection).left();
        row();

        // One box per survivor (solid = needed, dashed = extra), then the checklist.
        Table survivorHeading = new Table();
        survivorHeading.add(heading(style, "SURVIVORS")).expandX().left();
        survivorHeading.add(style.label("dashed = extra", UiStyle.TEXT_SECONDARY)).right();
        add(survivorHeading).width(CONTENT_WIDTH).padTop(SECTION_GAP).row();
        insideCount = style.label("0 inside", UiStyle.TEXT);
        savedCount = style.label("0 saved", UiStyle.TEXT);
        lostCount = style.label("0 lost", UiStyle.TEXT_SECONDARY);
        Table counts = new Table();
        counts.add(insideCount);
        counts.add(style.label("  ·  ", UiStyle.TEXT_SECONDARY));
        counts.add(savedCount);
        counts.add(style.label("  ·  ", UiStyle.TEXT_SECONDARY));
        counts.add(lostCount);
        add(counts).width(CONTENT_WIDTH).padTop(4).left().row();
        pips = new SurvivorPip[MAX_SURVIVORS];
        pipSlots = new IconSlot[MAX_SURVIVORS];
        Table pipRow = new Table();
        for (int i = 0; i < MAX_SURVIVORS; i++) {
            pips[i] = new SurvivorPip();
            pipSlots[i] = screen.icon(pips[i], PIP_SIZE);
            pipRow.add(pipSlots[i]).size(PIP_SIZE).padRight(4);
        }
        add(pipRow).padTop(8).row();
        doneBox = style.solid(UiStyle.TEXT_SECONDARY);
        openBox = style.solid(OPEN_BOX);
        objectiveBoxes = new Image[OBJECTIVE_LINES];
        objectiveLines = new Label[OBJECTIVE_LINES];
        objectiveSection = new Table();
        objectiveSection.defaults().left();
        for (int i = 0; i < OBJECTIVE_LINES; i++) {
            objectiveBoxes[i] = new Image(openBox);
            objectiveLines[i] = style.label(" ", UiStyle.TEXT);
            Table line = new Table();
            line.add(objectiveBoxes[i]).size(8);
            line.add(objectiveLines[i]).padLeft(8);
            objectiveSection.add(line).padTop(i == 0 ? 8 : 0).row();
        }
        objectiveCell = add(objectiveSection).left();
        row();

        Table teamHeading = new Table();
        teamHeading.add(heading(style, "TEAM HEALTH")).expandX().left();
        teamHeading.add(style.label("1 2 3 to switch", UiStyle.TEXT_SECONDARY)).right();
        add(teamHeading).width(CONTENT_WIDTH).padTop(SECTION_GAP).row();
        rescuegrid.model.Drawable[] faces = {new Medic(0, 0), new Engineer(0, 0), new DogHandler(0, 0)};
        numberLabels = new Label[TEAM_SIZE];
        nameLabels = new Label[TEAM_SIZE];
        healthBars = new HealthBar[TEAM_SIZE];
        for (int i = 0; i < TEAM_SIZE; i++) {
            numberLabels[i] = style.label(String.valueOf(i + 1), UiStyle.TEXT_SECONDARY);
            nameLabels[i] = style.label(" ", UiStyle.TEXT_SECONDARY);
            healthBars[i] = new HealthBar(style.getWhitePixel(), Rescuer.MAX_HEALTH);
            Table words = new Table();
            words.add(nameLabels[i]).left().row();
            words.add(healthBars[i]).left().padTop(4);
            Table row = new Table();
            row.add(numberLabels[i]).width(16);
            row.add(screen.icon(faces[i], ICON_SIZE)).size(ICON_SIZE);
            row.add(words).left().padLeft(12);
            add(row).padTop(i == 0 ? 8 : 4).row();
        }

        add(heading(style, "ABILITIES")).padTop(SECTION_GAP).row();
        abilityLabel = style.label(" ", UiStyle.TEXT);
        cooldownBar = new ProgressBar(0, 1, 0.001f, false, style.meterStyle());
        Table words = new Table();
        words.add(abilityLabel).left().row();
        words.add(cooldownBar).width(120).left().padTop(4);
        abilityRow = new Table();
        abilityRow.add(style.keycap("E")).minWidth(32).height(32);
        abilityRow.add(words).left().padLeft(12);
        add(abilityRow).padTop(8).row();
        backupRow = new Table();
        backupRow.add(style.keycap("Q")).minWidth(32).height(32);
        backupRow.add(style.label("Backup", UiStyle.TEXT)).left().padLeft(8);
        sprayRow = new Table();
        sprayRow.add(style.keycap("F")).minWidth(32).height(32);
        sprayRow.add(style.label("Spray", UiStyle.TEXT)).left().padLeft(8);
        Table otherKeys = new Table(); // Q and F share a row: the panel has no height to spare
        otherKeys.left();
        otherKeys.add(backupRow).left();
        otherKeys.add(sprayRow).left().padLeft(16);
        add(otherKeys).width(CONTENT_WIDTH).padTop(8).left().row();

        // Always shown, so the limits are clear: one carried (yellow) and one following (green).
        add(heading(style, "WITH YOU")).padTop(SECTION_GAP).row();
        carried = new CarriedSurvivor();
        carryingLabel = style.label(" ", UiStyle.TEXT_SECONDARY);
        follower = new CarriedSurvivor();
        leadingLabel = style.label(" ", UiStyle.TEXT_SECONDARY);
        Table withYou = new Table();
        withYou.add(screen.icon(carried, ICON_SIZE)).size(ICON_SIZE);
        withYou.add(carryingLabel).padLeft(4).padRight(8);
        withYou.add(screen.icon(follower, ICON_SIZE)).size(ICON_SIZE);
        withYou.add(leadingLabel).padLeft(4);
        add(withYou).padTop(8).row();

        // The bottom: the training's steps, or in a level the keys not shown elsewhere.
        this.style = style;
        keysSection = buildKeys(style);
        trainingSection = new Table();
        trainingSection.top().left();
        bottomCell = add(keysSection).width(CONTENT_WIDTH).left().padTop(SECTION_GAP);
        row();
        add().expandY();
    }

    /** The keys the rest of the panel doesn't show. */
    private static Table buildKeys(UiStyle style) {
        Table keys = new Table();
        keys.defaults().left();
        keys.add(heading(style, "KEYS")).colspan(4).row();
        String[][] rows = {{"WASD", "Walk", "Tab", "Next role"}, {"ESC", "Pause", "F11", "Full screen"}};
        for (String[] row : rows) {
            keys.add(style.keycap(row[0])).minWidth(32).height(24).padTop(8);
            keys.add(style.label(row[1], UiStyle.TEXT_SECONDARY)).padLeft(8).padTop(8).width(56).left();
            keys.add(style.keycap(row[2])).minWidth(32).height(24).padTop(8);
            keys.add(style.label(row[3], UiStyle.TEXT_SECONDARY)).padLeft(8).padTop(8);
            keys.row();
        }
        return keys;
    }

    /**
     * Training swaps the aftershock timer and the objectives for a checklist of
     * its steps at the bottom; a level shows them and the keys instead.
     */
    public void setTraining(boolean training) {
        aftershockCell.setActor(training ? null : aftershockSection);
        objectiveCell.setActor(training ? null : objectiveSection);
        bottomCell.setActor(training ? trainingSection : keysSection);
        shownTrainingStep = -1;
        invalidateHierarchy();
    }

    /**
     * The training checklist: finished chapters ticked, the current chapter's
     * steps listed (done, now, next), later chapters by name. Rebuilt only when
     * the step changes.
     */
    public void refreshTraining(Tutorial tutorial) {
        int current = tutorial.getStepNumber();
        if (current == shownTrainingStep) {
            return;
        }
        shownTrainingStep = current;
        trainingSection.clearChildren();
        trainingSection.add(heading(style, "TRAINING  " + current + " / " + tutorial.getStepCount()))
                .left().row();
        int chapter = tutorial.getChapterNumber();
        for (int c = 1; c <= tutorial.getChapterCount(); c++) {
            boolean done = c < chapter;
            trainingSection.add(checkLine(tutorial.getChapterName(c), done ? CheckState.DONE
                    : c == chapter ? CheckState.NOW : CheckState.TODO, true)).left().padTop(8).row();
            if (c != chapter) {
                continue;
            }
            for (int step = 1; step <= tutorial.getStepCount(); step++) {
                if (tutorial.getChapterOf(step) != c) {
                    continue;
                }
                CheckState state = step < current ? CheckState.DONE
                        : step == current ? CheckState.NOW : CheckState.TODO;
                trainingSection.add(checkLine(tutorial.getStepName(step), state, false)).left().padLeft(16)
                        .padTop(4).row();
            }
        }
    }

    private enum CheckState { DONE, NOW, TODO }

    private Table checkLine(String text, CheckState state, boolean chapter) {
        Table line = new Table();
        Image box = new Image(state == CheckState.DONE ? style.solid(UiStyle.SUCCESS)
                : state == CheckState.NOW ? style.solid(UiStyle.SELECTED) : style.solid(OPEN_BOX));
        Label label = chapter ? style.pixelLabel(text, 8, state == CheckState.TODO ? UiStyle.TEXT_SECONDARY
                : UiStyle.TEXT) : style.label(text, state == CheckState.NOW ? UiStyle.SELECTED
                : UiStyle.TEXT_SECONDARY);
        line.add(box).size(8);
        line.add(label).padLeft(8);
        return line;
    }

    private static Label heading(UiStyle style, String text) {
        return style.pixelLabel(text, 8, UiStyle.TEXT_SECONDARY);
    }


    /** Called every frame by GamePanel. */
    public void refresh(GameBoard board, Rescuer active, TurnManager turns, LevelData level,
                        List<Objective> objectives) {
        levelLabel.setText(level.getTitle());
        timeLabel.setText("Time " + formatTime(turns.getElapsedSeconds()));
        refreshAftershock(turns, level);
        refreshSurvivors(board, level, objectives);
        refreshTeam(board, active);
        refreshAbilities(board, active);
    }

    /** The bar empties as the aftershock gets closer and turns orange in the last seconds. */
    private void refreshAftershock(TurnManager turns, LevelData level) {
        if (!turns.isAftershockCounting()) {      // training: none until the planned one
            aftershockBar.setValue(0);
            aftershockSeconds.setText("off");
            aftershockBar.setColor(UiStyle.TEXT_SECONDARY);
            aftershockSeconds.setColor(UiStyle.TEXT_SECONDARY);
            return;
        }
        double left = turns.getSecondsUntilAftershock();
        double total = level.getAftershockTicks() * TurnManager.TICK_SECONDS;
        aftershockBar.setValue((float) (left / total));
        aftershockSeconds.setText((int) Math.ceil(left) + " s");
        Color color = left <= AFTERSHOCK_ALERT_SECONDS ? UiStyle.WARNING : UiStyle.TEXT_SECONDARY;
        aftershockBar.setColor(color);
        aftershockSeconds.setColor(color);
    }

    /** Makes the newest lost survivor's box flash red for a moment. */
    void flashLost() {
        lostFlashUntil = System.nanoTime() + (long) (LOST_FLASH_SECONDS * 1e9);
    }

    /** Saved survivors fill the boxes from the left, lost ones from the right; then the checklist. */
    private void refreshSurvivors(GameBoard board, LevelData level, List<Objective> objectives) {
        int count = board.getSurvivors().size();
        int saved = board.getRescuedCount();
        int lost = board.getLostCount();
        insideCount.setText(board.getStillInsideCount() + " inside");
        savedCount.setText(saved + " saved");
        lostCount.setText(lost + " lost");
        lostCount.setColor(lost > 0 ? UiStyle.ERROR : UiStyle.TEXT_SECONDARY);
        boolean flashing = System.nanoTime() < lostFlashUntil;
        for (int i = 0; i < MAX_SURVIVORS; i++) {
            pipSlots[i].setVisible(i < count);
            SurvivorPip.State state = SurvivorPip.State.INSIDE;
            if (i < saved) {
                state = SurvivorPip.State.SAVED;
            } else if (i >= count - lost) {
                state = SurvivorPip.State.LOST;
            }
            // The newest lost box (the leftmost lost one: they fill from the right) flashes for a moment.
            pips[i].set(state, i < level.getTarget(), flashing && i == count - lost);
        }
        for (int i = 0; i < OBJECTIVE_LINES && i < objectives.size(); i++) {
            Objective objective = objectives.get(i);
            objectiveBoxes[i].setDrawable(objective.isDone() ? doneBox : openBox);
            objectiveLines[i].setText(objective.getText());
            objectiveLines[i].setColor(objective.isDone() ? UiStyle.TEXT_SECONDARY : UiStyle.TEXT);
        }
    }

    private void refreshTeam(GameBoard board, Rescuer active) {
        List<Rescuer> team = board.getRescuers();
        for (int i = 0; i < TEAM_SIZE && i < team.size(); i++) {
            Rescuer rescuer = team.get(i);
            boolean isActive = rescuer == active;
            numberLabels[i].setColor(isActive ? UiStyle.SELECTED : UiStyle.TEXT_SECONDARY);
            if (rescuer.isDowned()) {
                nameLabels[i].setText(rescuer.getName() + "  down");
                nameLabels[i].setColor(UiStyle.ERROR);
            } else {
                nameLabels[i].setText(rescuer.getName() + (isActive ? "  (you)" : ""));
                nameLabels[i].setColor(isActive ? UiStyle.TEXT : UiStyle.TEXT_SECONDARY);
            }
            healthBars[i].setVisible(!rescuer.isDowned());
            healthBars[i].setHealth(rescuer.getHealth(), isActive ? UiStyle.TEXT : UiStyle.TEXT_SECONDARY);
        }
    }

    /**
     * E: the bar refills while the ability recharges. The whole row is dimmed
     * while it recharges or has nothing to act on. Q is dimmed unless a
     * stabilised red survivor is right here.
     */
    private void refreshAbilities(GameBoard board, Rescuer active) {
        boolean ready = active.canUseSpecial();
        abilityLabel.setText(active.getSpecialName() + (ready ? "" : "  recharging"));
        float charged = 1 - (float) (active.getSpecialCooldown() / active.getCooldownSeconds());
        cooldownBar.setValue(ready ? 1 : charged);
        abilityRow.getColor().a = ready && active.hasSpecialTarget(board) ? 1f : DIMMED;
        backupRow.getColor().a = active.canCallBackup(board) ? 1f : DIMMED;
        Extinguisher extinguisher = board.getTeam().getExtinguisher();
        boolean canSpray = extinguisher != null && extinguisher.isReady() && extinguisher.hasFireInReach(board, active);
        sprayRow.getColor().a = canSpray ? 1f : DIMMED;

        carried.set(active.getCarriedSurvivor());
        showSlot(carryingLabel, "Carry", active.isCarrying());
        follower.set(active.getFollower());
        showSlot(leadingLabel, "Follow", active.isLeading());
    }

    /** "Carry 0/1" in grey when the slot is free, "Carry 1/1" in white when it is taken. */
    private void showSlot(Label label, String name, boolean taken) {
        label.setText(name + " " + (taken ? 1 : 0) + "/1");
        label.setColor(taken ? UiStyle.TEXT : UiStyle.TEXT_SECONDARY);
    }

    private String formatTime(double seconds) {
        int total = (int) seconds;
        return String.format("%d:%02d", total / 60, total % 60);
    }
}
