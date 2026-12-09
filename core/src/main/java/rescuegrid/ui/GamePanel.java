package rescuegrid.ui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.Viewport;

import rescuegrid.assets.AssetManager;
import rescuegrid.assets.SoundManager;
import rescuegrid.graphics.Painter;
import rescuegrid.logic.GameEvent;
import rescuegrid.logic.HazardManager;
import rescuegrid.logic.InvalidMoveException;
import rescuegrid.logic.LevelData;
import rescuegrid.logic.Lesson;
import rescuegrid.logic.LevelLoader;
import rescuegrid.logic.MissionReport;
import rescuegrid.logic.MovementCalculator;
import rescuegrid.logic.ObjectiveTracker;
import rescuegrid.logic.StretcherTeam;
import rescuegrid.logic.TurnManager;
import rescuegrid.logic.Tutorial;
import rescuegrid.model.Direction;
import rescuegrid.model.Extinguisher;
import rescuegrid.model.GameBoard;
import rescuegrid.model.GameState;
import rescuegrid.model.Survivor;
import rescuegrid.model.rescuers.DogHandler;
import rescuegrid.model.rescuers.Engineer;
import rescuegrid.model.rescuers.Medic;
import rescuegrid.model.rescuers.Rescuer;
import rescuegrid.model.survivors.CriticalSurvivor;
import rescuegrid.model.survivors.MinorSurvivor;
import rescuegrid.model.survivors.SeriousSurvivor;
import rescuegrid.model.tiles.CrackedFloor;
import rescuegrid.model.tiles.Fire;
import rescuegrid.model.tiles.Rubble;
import rescuegrid.model.tiles.Tile;

/**
 * The game screen. libGDX calls render(delta) about 60 times a second;
 * update() moves the game forward by delta and the draw methods paint it.
 */
public class GamePanel extends BaseScreen {

    public static final int TILE_SIZE = 64;
    public static final int VIEW_COLS = 15;
    public static final int VIEW_ROWS = 11;
    public static final int VIEW_WIDTH = VIEW_COLS * TILE_SIZE;
    public static final int VIEW_HEIGHT = VIEW_ROWS * TILE_SIZE;

    private static final float MAX_FRAME_SECONDS = 0.1f;  // caps a huge gap, e.g. while the window is dragged
    private static final float COVERING_ALPHA = 0.25f;   // a corner card while it hides the rescuer, exit or marker
    private static final float OBJECTIVE_BOTTOM = 72;    // the next-step card sits above the message line
    private static final Color OBJECTIVE_ARROW = Painter.rgb(250, 204, 21);
    private static final Color ARROW_OUTLINE = Painter.rgba(10, 10, 10, 230);
    private static final float ARROW_BOB_PIXELS = 8;
    private static final double ARROW_BOB_HZ = 1.4;
    private static final Color PROMPT_BACK = Painter.rgba(10, 10, 10, 210);
    private static final Color KEYCAP_FACE = Painter.rgb(38, 38, 38);
    private static final Color KEYCAP_EDGE = Painter.rgb(90, 90, 90);
    private static final String[] ROLE_NAMES = {"MEDIC", "ENGINEER", "DOG HANDLER"};
    private static final Color EXIT_GUIDE = Painter.rgb(74, 222, 128); // same green as the exit on the minimap
    private static final Color PAW_READY = Painter.rgba(255, 255, 255, 46);
    private static final Color HEAL = Painter.hex(0x4ADE80);
    private static final double HEAL_EFFECT_SECONDS = 1.4;
    private static final double TIMER_FLASH_SECONDS = 1.0;         // a treated survivor's timer stays green this long
    private static final double SPRAY_SECONDS = 0.7;               // the extinguisher's puff
    private static final double AFTERSHOCK_SHAKE_SECONDS = 0.8;
    private static final int AFTERSHOCK_SHAKE_PIXELS = 10;
    private static final double WARNING_SHAKE_SECONDS = 1.0;
    private static final int WARNING_SHAKE_PIXELS = 2;

    private static final Color UNEXPLORED = Color.BLACK;
    private static final Color REMEMBERED = Painter.rgba(0, 0, 0, 150);
    private static final Color FACED_TILE = Painter.rgba(255, 255, 255, 150);
    private static final double RADIO_SECONDS = 1.6;     // the radio bubble after calling backup
    private static final long BUBBLE_FRAME_MILLIS = 250;
    private static final long FLARE_FRAME_MILLIS = 120;
    private static final Color FLARE_BOX = Painter.rgba(10, 10, 10, 200);
    private static final Color PAUSE_SCRIM = Painter.rgba(0, 0, 0, 170);
    private static final Color GEAR_BAR_BACK = Painter.rgba(0, 0, 0, 180);
    private static final double WARNING_PULSES_PER_SECOND = 1.5;
    private static final float EDGE_GLOW_WIDTH = 48;
    private static final float EDGE_GLOW_ALPHA = 0.22f;
    private static final Color HINT_BOX = Painter.rgba(0, 0, 0, 200);
    private static final float TUTORIAL_TEXT_WIDTH = 600;
    private static final double PAN_GLIDE_SECONDS = 0.8; // training camera look: glide there, hold, glide back
    private static final double PAN_HOLD_SECONDS = 0.9;
    private static final float TIMER_LINE = 28;           // height of the "45 s" box under a survivor
    private static final double LESSON_MIN_SECONDS = 0.6; // so a key already held can't skip a card
    private static final double FIRE_DEMO_SECONDS = 1.2;  // the fire card spreads the fire after this long
    private static final float LESSON_TEXT_WIDTH = 520;
    private static final float LESSON_PICTURE = 64;
    private static final double DONE_SECONDS = 0.8;      // training: a finished step freezes the game this long
    private static final double DONE_BEFORE_CARD_SECONDS = 1.4; // ...longer if a card comes next, or it covers "DONE!" unread
    private static final double CHAPTER_DONE_SECONDS = 1.6; // ...longer when a chapter starts, to show its title
    private static final double END_PAUSE_SECONDS = 1.6;  // the result over the map before the result screen
    private static final double IDLE_HINT_SECONDS = 20;   // no progress this long: a hint on the radio
    private static final double NUDGE_SECONDS = 10;       // training: standing still this long shows the way
    private static final double NUDGE_FLASH_SECONDS = 1.6; // ...and the step's text flashes this long
    private static final int NUDGE_PAN_DISTANCE = 4;      // in tiles; nearer targets get no camera look
    private static final float BRIEFING_WIDTH = 520;

    private final AssetManager assets;
    private final SoundManager sounds;
    private final Painter painter;
    private final HudPanel hud;
    private final ObjectivePanel objectivePanel;
    private final MinimapCard minimapCard;
    private final ObjectiveTracker objectives;
    private final Table tutorialCard;
    private final Label tutorialStep;
    private final Label tutorialPrompt;
    private final ProgressBar tutorialProgress;
    private final Label tutorialKey;
    private Cell<Label> tutorialKeyCell;
    private final Table chapterCard;
    private final Label chapterNumber;
    private final Label chapterName;
    private final Toast toast;
    private final Table pauseCard;
    private final Label pauseTitle;
    private final Label pauseMessage;
    private final Label pauseHint;
    private final MenuList pauseMenu;
    private final Table briefingCard;
    private final Table lessonCard;
    private final Label lessonTitle;
    private final Label lessonBody;
    private final LessonPicture lessonPicture;
    private Lesson lesson;            // the training card being shown (state LESSON), or null
    private double lessonSeconds;
    private boolean fireDemoDone;
    private final Label briefingTitle;
    private final Label briefingGoal;
    private final Label briefingInfo;
    private final Label briefingNew;
    private final Label[] briefingStars;
    private final Table endCard;
    private final Label endTitle;
    private final Label endLine;
    private final Camera camera;
    private final OrthographicCamera overlayCamera; // for things that never scroll (edge glow, arrows)
    private final KeyboardInput keys;
    private final LevelLoader loader;
    private final MovementCalculator movement;
    private final Random shakeRandom; // only for the screen shake, never for game rules

    private GameBoard board;
    private LevelData level;
    private TurnManager turns;
    private Tutorial tutorial; // null except in the training level
    private int exitRow;
    private int exitCol;
    private GameState state;
    private double shakeSecondsLeft;
    private int shakePixels;
    private Survivor bumped;        // last survivor walked into, so holding the key asks only once
    private Tile bumpedTile;        // last furniture walked into, so holding the key thuds once
    private final Set<String> furnitureNamed = new HashSet<>(); // bump names already shown this level
    private double panSeconds;      // training: time into the camera's look at a door, or -1
    private int panRow;
    private int panCol;
    private int shownStep;          // training: compared each frame to notice a finished step
    private int shownChapter;
    private double doneSecondsLeft;
    private String doneText = "DONE!";
    private boolean lookAtNext;        // training: once the freeze is over, show the next target if it's off screen
    private final WalkKeys walkKeys = new WalkKeys();
    private float cardCover;        // training: map pixels hidden by the card, eased
    private double endSecondsLeft;  // ENDING: time left before the result screen
    private double idleSeconds;     // seconds without progress, for the radio hint
    private double nudgeSeconds;    // training: seconds standing still on this prompt
    private String nudgePrompt;
    private int nudgeRow;
    private int nudgeCol;
    private double flashSecondsLeft;
    private double radioSecondsLeft;
    private final List<HealEffect> heals = new ArrayList<>();
    private final List<double[]> sprays = new ArrayList<>();        // {row, col, age} of fire just put out
    private int lastProgressMark;

    public GamePanel(GameFrame game) {
        super(game);
        this.assets = game.getAssets();
        this.sounds = game.getSounds();
        this.painter = game.getPainter();
        this.hud = new HudPanel(style, this);
        this.objectivePanel = new ObjectivePanel(style);
        this.minimapCard = new MinimapCard(style, this);
        this.objectives = new ObjectiveTracker();
        this.tutorialStep = style.pixelLabel(" ", 8, UiStyle.TEXT_SECONDARY);
        this.tutorialPrompt = style.pixelLabel(" ", 16, UiStyle.TEXT);
        this.tutorialProgress = new ProgressBar(0, 1, 0.001f, false, style.meterStyle());
        this.tutorialKey = style.keycap(" ");
        this.tutorialCard = buildTutorialCard();
        this.chapterNumber = style.pixelLabel(" ", 8, UiStyle.TEXT_SECONDARY);
        this.chapterName = style.pixelLabel(" ", 24, UiStyle.TEXT);
        this.chapterCard = buildChapterCard();
        this.toast = new Toast(style);
        this.pauseTitle = style.pixelLabel("PAUSED", 24, UiStyle.TEXT);
        this.pauseMessage = style.label(" ", UiStyle.TEXT_SECONDARY);
        this.pauseHint = style.label(" ", UiStyle.TEXT_SECONDARY);
        this.pauseMenu = new MenuList(style, () -> game.playSound("click"));
        this.pauseCard = buildPauseCard();
        this.briefingTitle = style.pixelLabel(" ", 24, UiStyle.TEXT);
        this.briefingGoal = style.label(" ", UiStyle.TEXT);
        this.briefingInfo = style.label(" ", UiStyle.TEXT_SECONDARY);
        this.briefingNew = style.label(" ", UiStyle.TEXT);
        this.briefingStars = new Label[MissionReport.STAR_COUNT];
        this.briefingCard = buildBriefingCard();
        this.lessonTitle = style.pixelLabel(" ", 16, UiStyle.TEXT);
        this.lessonBody = style.label(" ", UiStyle.TEXT);
        this.lessonPicture = new LessonPicture();
        this.lessonCard = buildLessonCard();
        this.endTitle = style.pixelLabel(" ", 32, UiStyle.TEXT);
        this.endLine = style.label(" ", UiStyle.TEXT_SECONDARY);
        this.endCard = buildEndCard();
        this.camera = new Camera(VIEW_ROWS, VIEW_COLS, TILE_SIZE);
        this.overlayCamera = new OrthographicCamera();
        this.overlayCamera.setToOrtho(true, VIEW_WIDTH, VIEW_HEIGHT);
        this.keys = new KeyboardInput();
        this.loader = new LevelLoader();
        this.movement = new MovementCalculator();
        this.shakeRandom = new Random();
        this.state = GameState.MENU;

        // Left: the map area and its cards. Right: a 1 px line and the HUD.
        Table mapArea = new Table();
        mapArea.add().height(16).row(); // the minimap floats on its own layer, below
        Stack middle = new Stack();
        middle.add(chapterCard);
        Table pauseCentred = new Table(); // a Stack stretches its children; this keeps the card its own size
        pauseCentred.add(pauseCard);
        middle.add(pauseCentred);
        mapArea.add(middle).expand().fill().row();
        // The training and lesson cards share the bottom slot (only one shows at a time),
        // so the lesson sits low and the map stays visible above it.
        Stack bottom = new Stack();
        Table tutorialAtBottom = new Table();
        tutorialAtBottom.bottom().add(tutorialCard);
        Table lessonAtBottom = new Table();
        lessonAtBottom.bottom().add(lessonCard);
        lessonAtBottom.setTouchable(Touchable.disabled);
        bottom.add(tutorialAtBottom);
        bottom.add(lessonAtBottom);
        mapArea.add(bottom).padBottom(8).row();
        mapArea.add(toast).padBottom(32);
        // The corner cards float on their own layers so they never push the rest out of the window.
        Table mapCorner = new Table();
        mapCorner.setTouchable(Touchable.disabled);
        mapCorner.top().left().add(minimapCard).pad(16);
        Table nextStepCorner = new Table();
        nextStepCorner.setTouchable(Touchable.disabled);
        nextStepCorner.bottom().right().add(objectivePanel).padRight(16).padBottom(OBJECTIVE_BOTTOM);
        Stack mapLayers = new Stack();
        mapLayers.add(mapArea);
        mapLayers.add(mapCorner);
        mapLayers.add(nextStepCorner);
        root.add(mapLayers).width(VIEW_WIDTH).expandY().fillY();
        root.add(new Image(style.solid(UiStyle.BORDER))).width(1).fillY();
        root.add(hud).width(HudPanel.WIDTH - 1).fillY();

        // The briefing and end cards float on their own layer so a tall card never
        // pushes the objectives or the HUD out of the window.
        Stack cards = new Stack();
        cards.add(briefingCard);
        cards.add(endCard);
        Table overlay = new Table();
        overlay.setFillParent(true);
        overlay.setTouchable(Touchable.childrenOnly);
        overlay.add(cards).expand().padRight(HudPanel.WIDTH);
        stage.addActor(overlay);
    }

    /** The training prompt: a keycap, the chapter and step, what to do, and a progress bar. */
    private Table buildTutorialCard() {
        Table card = new Table();
        card.setBackground(style.smallCard());
        tutorialPrompt.setWrap(true);
        Table words = new Table();
        words.defaults().left();
        words.add(tutorialStep).row();
        words.add(tutorialPrompt).width(TUTORIAL_TEXT_WIDTH).padTop(8).row();
        words.add(tutorialProgress).width(TUTORIAL_TEXT_WIDTH).padTop(12).row();
        tutorialKeyCell = card.add(tutorialKey).minWidth(56).height(56).padRight(16).center();
        card.add(words).left();
        card.setVisible(false);
        return card;
    }

    /** "CHAPTER 2 OF 4 / RESCUING" in the middle of the map, shown for a moment as a chapter starts. */
    private Table buildChapterCard() {
        Table card = new Table();
        card.setBackground(style.card());
        card.add(chapterNumber).row();
        card.add(chapterName).padTop(12).row();
        card.setTouchable(Touchable.disabled);
        Table centred = new Table(); // keeps the card its own size inside the Stack
        centred.add(card);
        centred.setTouchable(Touchable.disabled);
        centred.getColor().a = 0; // faded in and out as a whole (Scene2D multiplies the alpha down)
        return centred;
    }

    private void showChapter() {
        showCentreCard("CHAPTER " + tutorial.getChapterNumber() + " OF " + tutorial.getChapterCount(),
                tutorial.getChapterName(), CHAPTER_DONE_SECONDS);
    }

    /** The card in the middle of the map, for exactly as long as the freeze it explains. */
    private void showCentreCard(String top, String bottom, double seconds) {
        chapterNumber.setText(top);
        chapterName.setText(bottom);
        chapterCard.clearActions();
        chapterCard.getColor().a = 0;
        float hold = (float) Math.max(0, seconds - 0.4);
        chapterCard.addAction(Actions.sequence(Actions.fadeIn(0.15f), Actions.delay(hold), Actions.fadeOut(0.25f)));
    }

    private Table buildPauseCard() {
        Table card = new Table();
        card.setBackground(style.card());
        pauseMessage.setWrap(true);
        pauseMessage.setAlignment(Align.center);
        card.add(pauseTitle).row();
        card.add(pauseMessage).width(360).padTop(8).row();
        card.add(pauseMenu).padTop(8).row();
        card.add(pauseHint).padTop(8).row();
        card.setVisible(false);
        showPauseOptions();
        return card;
    }

    private void showPauseOptions() {
        pauseTitle.setText("PAUSED");
        pauseMessage.setText("");
        pauseHint.setText("Arrow keys and Enter  ·  Esc to resume");
        pauseMenu.clearOptions();
        pauseMenu.addOption("RESUME", this::togglePause);
        pauseMenu.addOption("RESTART LEVEL", () -> confirm("RESTART LEVEL?", "YES, RESTART",
                () -> game.startLevel(level.getNumber())));
        pauseMenu.addOption("HOW TO PLAY", () -> game.showHowToPlay(game::resumeGame));
        pauseMenu.addOption("OPTIONS", () -> game.showOptions(game::resumeGame));
        pauseMenu.addOption("MAIN MENU", () -> confirm("LEAVE THE LEVEL?", "YES, LEAVE", () -> {
            state = GameState.MENU;
            game.showMenu();
        }));
        pauseMenu.setBackAction(this::togglePause);
    }

    /** Asks before throwing a level away; NO is first, so Enter is safe. */
    private void confirm(String title, String yes, Runnable action) {
        pauseTitle.setText(title);
        pauseMessage.setText("This level's progress is lost.");
        pauseHint.setText("Arrow keys and Enter  ·  Esc to go back");
        pauseMenu.clearOptions();
        pauseMenu.addOption("NO, GO BACK", this::showPauseOptions);
        pauseMenu.addOption(yes, action);
        pauseMenu.setBackAction(this::showPauseOptions);
    }

    /** The briefing before a level; the clock waits until Enter is pressed. */
    private Table buildBriefingCard() {
        Table card = new Table();
        card.setBackground(style.card());
        card.defaults().left().width(BRIEFING_WIDTH);
        briefingInfo.setWrap(true);
        briefingNew.setWrap(true);
        card.add(briefingTitle).row();
        card.add(briefingGoal).padTop(16).row();
        card.add(briefingInfo).padTop(4).row();
        card.add(style.pixelLabel("NEW HERE", 8, UiStyle.SELECTED)).padTop(16).row();
        card.add(briefingNew).padTop(8).row();
        card.add(style.pixelLabel("STARS", 8, UiStyle.TEXT_SECONDARY)).padTop(16).row();
        for (int i = 0; i < briefingStars.length; i++) {
            briefingStars[i] = style.label(" ", UiStyle.TEXT);
            Table line = new Table();
            line.left(); // the row is full width: keep the star and its goal at the left
            line.add(icon(new StarIcon(), 18)).size(18).padRight(8);
            line.add(briefingStars[i]).left();
            card.add(line).padTop(4).row();
        }
        Table start = new Table();
        start.left();
        start.add(style.keycap("Enter")).padRight(8);
        start.add(style.label("to start", UiStyle.TEXT_SECONDARY));
        card.add(start).padTop(24).row();
        Table centred = new Table(); // keeps the card its own size inside the Stack
        centred.add(card);
        centred.setVisible(false);
        return centred;
    }

    private Table buildEndCard() {
        Table card = new Table();
        card.setBackground(style.card());
        card.add(endTitle).row();
        card.add(endLine).padTop(12).row();
        Table centred = new Table();
        centred.add(card);
        centred.setVisible(false);
        return centred;
    }

    private void showBriefing() {
        briefingTitle.setText(level.getTitle());
        briefingGoal.setText("Rescue " + level.getTarget() + " of the " + level.getSurvivorCount()
                + " survivors, then leave by the EXIT.");
        briefingInfo.setText("Every survivor has a timer: the seconds under them count down from the start, "
                + "and at 0 they don't make it. The Medic's Treat (1, E) gives them more time. An aftershock "
                + "hits every " + (int) level.getAftershockSeconds() + " s.");
        briefingNew.setText(level.getWhatsNew());
        String[] goals = MissionReport.goalsFor(level);
        for (int i = 0; i < briefingStars.length; i++) {
            briefingStars[i].setText(goals[i]);
        }
        briefingCard.setVisible(true);
        objectivePanel.setAllowed(false); // the briefing says the same, and they would overlap
        state = GameState.BRIEFING;
    }

    /** Loads a level and starts playing. Throws IllegalArgumentException for a broken level. */
    public void startLevel(int levelNumber) {
        level = LevelData.forLevel(levelNumber);
        board = loader.load(level, new Random()); // unseeded: survivors land in different spots each time
        turns = new TurnManager(board, new HazardManager(level), level);
        minimapCard.setBoard(board);
        findExit();
        tutorial = level.isTutorial() ? new Tutorial() : null;
        if (tutorial != null) {
            tutorial.begin(turns); // calm until the timed part
        }
        tutorialCard.setVisible(tutorial != null);
        hud.setTraining(tutorial != null);
        chapterCard.clearActions();
        chapterCard.getColor().a = 0;
        panSeconds = -1;
        bumped = null;
        bumpedTile = null;
        furnitureNamed.clear();
        cardCover = 0;
        camera.setBottomCover(0);
        doneSecondsLeft = 0;
        if (tutorial != null) {
            shownStep = tutorial.getStepNumber();
            shownChapter = tutorial.getChapterNumber();
            showChapter();
        }
        keys.clear();
        walkKeys.clear();
        shakeSecondsLeft = 0;
        pauseCard.setVisible(false);
        endCard.setVisible(false);
        briefingCard.setVisible(false);
        objectivePanel.setAllowed(true);
        idleSeconds = 0;
        radioSecondsLeft = 0;
        fireDemoDone = false;
        lastProgressMark = objectives.getProgressMark(board);
        movement.computeSight(board, active());
        camera.follow(active().getRow(), active().getCol());
        refreshPanels();

        sounds.loopMusic("gameplay");
        state = GameState.PLAYING;
        if (tutorial == null) {
            showBriefing(); // training has no briefing: it explains itself step by step
        }
    }

    /** Every level has an exit; LevelLoader checks. */
    private void findExit() {
        for (int row = 0; row < board.getRows(); row++) {
            for (int col = 0; col < board.getCols(); col++) {
                if (board.getTile(row, col).isExit()) {
                    exitRow = row;
                    exitCol = col;
                    return;
                }
            }
        }
    }

    /** True if the tile is on screen and its centre is behind the card. */
    private boolean isUnder(Actor card, int row, int col) {
        if (!card.isVisible() || !camera.isInView(row, col)) {
            return false;
        }
        // Scene2D measures from the bottom-left (y up); the map is drawn from the top-left (y down).
        Vector2 corner = card.localToStageCoordinates(new Vector2(0, 0));
        float left = corner.x;
        float right = corner.x + card.getWidth();
        float bottom = stage.getHeight() - corner.y;
        float top = bottom - card.getHeight();
        float tileCenterX = camera.toScreenX(col) + TILE_SIZE / 2f;
        float tileCenterY = camera.toScreenY(row) + TILE_SIZE / 2f;
        return tileCenterX > left && tileCenterX < right && tileCenterY > top && tileCenterY < bottom;
    }

    /** True if the rescuer, the exit or the training marker is behind the card. */
    private boolean isCovering(Actor card) {
        Rescuer rescuer = active();
        int[] marker = tutorial == null ? null : trainingMarker();
        return isUnder(card, rescuer.getRow(), rescuer.getCol()) || isUnder(card, exitRow, exitCol)
                || (marker != null && isUnder(card, marker[0], marker[1]));
    }

    /** True while someone needs taking to the exit, or once enough are saved to leave. */
    private boolean isGuidingToExit() {
        return active().isCarrying() || active().isLeading() || turns.isTargetReached();
    }

    /** The stage sees keys before KeyboardInput but has no keyboard widgets, so they pass through. */
    @Override
    protected InputProcessor createInput() {
        InputProcessor pauseKeys = pauseMenu.keyboard();
        InputAdapter whilePaused = new InputAdapter() { // the pause menu only gets keys while paused
            @Override
            public boolean keyDown(int keycode) {
                return state == GameState.PAUSED && pauseKeys.keyDown(keycode);
            }
        };
        return new InputMultiplexer(whilePaused, stage, keys);
    }

    /** Forgets held keys, which would otherwise stay stuck, and pauses. */
    public void windowLostFocus() {
        keys.clear();
        walkKeys.clear();
        if (state == GameState.PLAYING) {
            togglePause();
        }
    }

    @Override
    public void render(float delta) {
        if (board == null) {
            return;
        }
        update(Math.min(delta, MAX_FRAME_SECONDS));
        if (state == GameState.LEVEL_COMPLETE || state == GameState.GAME_OVER || state == GameState.MENU) {
            return; // we just switched to another screen
        }
        ScreenUtils.clear(Color.BLACK);
        drawWorld();
        drawOverlay();
        drawStage(delta);
        drawIcons();
    }

    private void update(float seconds) {
        if (keys.wasPressed(Input.Keys.ESCAPE)) {
            togglePause();
        }
        if (state == GameState.PAUSED) {
            keys.endFrame();
            return;
        }
        if (state == GameState.LESSON) {
            updateLesson(seconds);
            keys.endFrame();
            return;
        }
        if (state == GameState.BRIEFING) {
            if (keys.wasPressed(Input.Keys.ENTER) || keys.wasPressed(Input.Keys.NUMPAD_ENTER)
                    || keys.wasPressed(Input.Keys.SPACE)) {
                briefingCard.setVisible(false);
                objectivePanel.setAllowed(true);
                sounds.play("click");
                state = GameState.PLAYING;
            }
            keys.endFrame();
            return;
        }
        if (state == GameState.ENDING) {
            endSecondsLeft -= seconds;
            active().settleSlide(seconds); // the last step onto the EXIT finishes sliding
            if (endSecondsLeft <= 0) {
                showResults();
            }
            keys.endFrame();
            return;
        }
        if (state != GameState.PLAYING) {
            keys.endFrame();
            return;
        }

        if (panSeconds >= 0) {
            updatePan(seconds); // training: the camera is showing a door; the game waits
            refreshPanels();
            keys.endFrame();
            return;
        }

        if (doneSecondsLeft > 0) {
            // Training: a finished step freezes everything for a moment.
            doneSecondsLeft = Math.max(0, doneSecondsLeft - seconds);
            shakeSecondsLeft = Math.max(0, shakeSecondsLeft - seconds); // the rock still lands meanwhile
            active().settleSlide(seconds); // the step in progress finishes during the freeze, not after it
            refreshPanels();
            keys.endFrame();
            return;
        }

        handleActionKeys();
        handleMovement(seconds);
        board.getTeam().tick(seconds);
        turns.update(seconds); // also sends in the next role if the one on the map was downed
        if (tutorial == null || tutorial.isDummyCounting()) {
            board.updateTiles(seconds); // includes the training dummy's practice timer
        }
        for (HealEffect heal : heals) {
            heal.age += seconds;
        }
        heals.removeIf(heal -> heal.age >= HEAL_EFFECT_SECONDS);
        for (double[] spray : sprays) {
            spray[2] += seconds;
        }
        sprays.removeIf(spray -> spray[2] >= SPRAY_SECONDS);
        handleEvents(turns.takeEvents());
        radioSecondsLeft = Math.max(0, radioSecondsLeft - seconds);
        if (tutorial != null && tutorial.retryIfLost(board)) {
            sounds.play("denied");
            toast.show("They ran out of time. The timed part starts again: be quicker!");
        }
        movement.computeSight(board, active()); // the map may have changed, so look again
        shakeSecondsLeft = Math.max(0, shakeSecondsLeft - seconds);

        updateCardCover(seconds);
        camera.follow(active().getDrawRow(), active().getDrawCol());
        refreshPanels();
        updateIdleHint(seconds);
        updateTrainingNudge(seconds);
        keys.endFrame();

        if (turns.isMissionOver()) {
            finishLevel();
        }
    }

    /**
     * Outside training: after IDLE_HINT_SECONDS without progress, the radio says what
     * to do next. Not while carrying or leading someone: the EXIT marker shows the way.
     */
    private void updateIdleHint(float seconds) {
        if (tutorial != null) {
            return;
        }
        int mark = objectives.getProgressMark(board);
        if (mark != lastProgressMark || active().isCarrying() || active().isLeading()) {
            lastProgressMark = mark;
            idleSeconds = 0;
            return;
        }
        idleSeconds += seconds;
        if (idleSeconds >= IDLE_HINT_SECONDS) {
            idleSeconds = 0;
            sounds.play("radio");
            toast.show("Radio: " + objectives.getNextStep(board, turns));
        }
    }

    /**
     * Training: after NUDGE_SECONDS standing still on the same step, the camera
     * glides to the target (if it's far) and the step's text flashes.
     */
    private void updateTrainingNudge(float seconds) {
        flashSecondsLeft = Math.max(0, flashSecondsLeft - seconds);
        if (tutorial == null) {
            return;
        }
        Rescuer rescuer = active();
        String prompt = tutorial.getPrompt();
        if (!prompt.equals(nudgePrompt) || rescuer.getRow() != nudgeRow || rescuer.getCol() != nudgeCol) {
            nudgePrompt = prompt;
            nudgeRow = rescuer.getRow();
            nudgeCol = rescuer.getCol();
            nudgeSeconds = 0;
            return;
        }
        nudgeSeconds += seconds;
        if (nudgeSeconds < NUDGE_SECONDS) {
            return;
        }
        nudgeSeconds = 0;
        int[] target = tutorial.getMarker(board);
        if (target == null && (rescuer.isCarrying() || rescuer.isLeading())) {
            target = new int[] {exitRow, exitCol};
        }
        boolean far = target != null
                && Math.abs(target[0] - nudgeRow) + Math.abs(target[1] - nudgeCol) >= NUDGE_PAN_DISTANCE;
        if (far && panSeconds < 0) {
            startPan(target);
        }
        flashSecondsLeft = NUDGE_FLASH_SECONDS;
        sounds.play("radio");
    }

    /**
     * Training: tells the camera how much of the map the prompt card covers, so the
     * rescuer stays above it. Eased, so the view glides when the card changes height.
     */
    private void updateCardCover(float seconds) {
        float target = 0;
        if (tutorialCard.isVisible() && tutorialCard.getHeight() > 0) {
            // Scene2D measures up from the bottom; the card's top edge is how much it covers.
            float top = tutorialCard.localToStageCoordinates(new Vector2(0, tutorialCard.getHeight())).y;
            target = (top + 8) * VIEW_HEIGHT / stage.getHeight(); // 8 px gap above the card
        }
        cardCover += (target - cardCover) * Math.min(1f, seconds * 6);
        camera.setBottomCover(cardCover);
    }

    /** True if the tile and the tiles around it are on screen. */
    private boolean isWellInView(int row, int col) {
        return camera.isInView(row - 1, col - 1) && camera.isInView(row + 1, col + 1);
    }

    private void startPan(int[] door) {
        stopWalking();
        panRow = door[0];
        panCol = door[1];
        panSeconds = 0;
    }

    /** Training: glide to the tile, hold, glide back; the game waits meanwhile. */
    private void updatePan(float seconds) {
        panSeconds += seconds;
        active().settleSlide(seconds);
        doneSecondsLeft = Math.max(0, doneSecondsLeft - seconds);
        double total = 2 * PAN_GLIDE_SECONDS + PAN_HOLD_SECONDS;
        double toDoor;
        if (panSeconds < PAN_GLIDE_SECONDS) {
            toDoor = smooth(panSeconds / PAN_GLIDE_SECONDS);
        } else if (panSeconds < PAN_GLIDE_SECONDS + PAN_HOLD_SECONDS) {
            toDoor = 1;
        } else {
            toDoor = smooth(Math.max(0, (total - panSeconds) / PAN_GLIDE_SECONDS));
        }
        double row = active().getDrawRow() + (panRow - active().getDrawRow()) * toDoor;
        double col = active().getDrawCol() + (panCol - active().getDrawCol()) * toDoor;
        camera.follow(row, col);
        if (panSeconds >= total) {
            panSeconds = -1;
        }
    }

    /** Smoothstep: 0 to 1 with a gentle start and stop. */
    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private void refreshPanels() {
        hud.refresh(board, active(), turns, level, objectives.getObjectives(board, turns, level));
        // In training the tutorial card says what to do, so the objectives show no "next step".
        String next = tutorial == null ? objectives.getNextStep(board, turns) : null;
        objectivePanel.refresh(next);
        objectivePanel.getColor().a = isCovering(objectivePanel) ? COVERING_ALPHA : 1f;
        minimapCard.setOpacity(isCovering(minimapCard) ? COVERING_ALPHA : 1f);
        if (tutorial != null) {
            refreshTraining();
        }
    }

    /** The training card, and what follows a finished step: the freeze, a door, a card or a camera look. */
    private void refreshTraining() {
        tutorial.update(board, turns);
        if (tutorial.getStepNumber() != shownStep) {
            boolean newChapter = tutorial.getChapterNumber() != shownChapter;
            boolean forward = tutorial.getStepNumber() > shownStep; // false when the timed part starts again
            shownStep = tutorial.getStepNumber();
            shownChapter = tutorial.getChapterNumber();
            if (forward) {
                if (newChapter) {
                    doneSecondsLeft = CHAPTER_DONE_SECONDS;
                } else {
                    doneSecondsLeft = tutorial.hasLesson() ? DONE_BEFORE_CARD_SECONDS : DONE_SECONDS;
                }
                doneText = tutorial.getDoneText(shownStep - 1);
                stopWalking(); // stand on a whole tile while frozen
                sounds.play(newChapter ? "success" : "click");
                lookAtNext = true;
                if (newChapter) {
                    showChapter();
                } else {
                    // A frozen screen with no sign of why reads as lag: say it in the middle.
                    showCentreCard("DONE!", doneText.replaceFirst("^DONE! ?", ""), doneSecondsLeft);
                }
            }
        }
        // After the freeze: the camera shows an opened door, or the next card comes up, or the next line shows.
        boolean quaking = shakeSecondsLeft > 0 && shakePixels > WARNING_SHAKE_PIXELS; // not the warning rumble
        boolean settling = doneSecondsLeft > 0 || quaking || chapterCard.hasActions();
        int[] door = settling ? null : tutorial.takeDoorToShow();
        if (door != null && panSeconds < 0) {
            startPan(door);
            lookAtNext = false;
        }
        if (!settling && tutorial.hasLesson() && panSeconds < 0 && state == GameState.PLAYING) {
            Lesson next = tutorial.takeLesson();
            if (next.getFocus() != null) {
                lookAtNext = false; // the card's camera already went there
            }
            showLesson(next);
        }
        if (lookAtNext && !settling && panSeconds < 0 && state == GameState.PLAYING && !tutorial.hasLesson()) {
            // No door or card showed the way: if the next target is off screen, the camera goes there.
            lookAtNext = false;
            int[] next = tutorial.getMarker(board);
            if (next != null && !isWellInView(next[0], next[1])) {
                startPan(next);
            }
        }
        String clock = tutorial.isClockRunning() ? "    THE CLOCK IS RUNNING" : "";
        tutorialStep.setText(tutorial.getChapterName() + "   STEP " + tutorial.getStepNumber() + " / "
                + tutorial.getStepCount() + clock);
        tutorialStep.setColor(tutorial.isClockRunning() ? UiStyle.WARNING : UiStyle.TEXT_SECONDARY);
        boolean justDone = isShowingDone();
        tutorialPrompt.setText(justDone ? doneText : tutorial.getPrompt());
        boolean flashOn = flashSecondsLeft > 0 && (int) (flashSecondsLeft * 5) % 2 == 0; // the nudge
        tutorialPrompt.setColor(justDone ? EXIT_GUIDE : flashOn ? OBJECTIVE_ARROW : UiStyle.TEXT);
        tutorialProgress.setValue((tutorial.getStepNumber() - 1) / (float) tutorial.getStepCount());
        tutorialProgress.setColor(UiStyle.SUCCESS);
        // No keycap when walking into something is next.
        String key = justDone ? null : tutorial.getKeyHint();
        boolean showKey = key != null;
        if (showKey && !key.contentEquals(tutorialKey.getText())) {
            tutorialKey.setText(key);
        }
        tutorialKey.setVisible(showKey);
        tutorialKeyCell.minWidth(showKey ? 56 : 0).padRight(showKey ? 16 : 0);
        hud.refreshTraining(tutorial);
    }

    /**
     * Call before a freeze: the step in progress hurries onto its tile and a queued
     * press is dropped, so nothing walks on its own once play resumes.
     */
    private void stopWalking() {
        active().finishSlide();
        walkKeys.clear();
    }

    private boolean isShowingDone() {
        return doneSecondsLeft > 0;
    }

    /** Real time in seconds, for pulses that should keep moving while the game is frozen. */
    private static double wallSeconds() {
        return System.currentTimeMillis() / 1000.0;
    }

    // ----- Training cards -----

    private Table buildLessonCard() {
        Table card = new Table();
        card.setBackground(style.card());
        lessonBody.setWrap(true);
        Table words = new Table();
        words.defaults().left();
        words.add(lessonTitle).row();
        words.add(lessonBody).width(LESSON_TEXT_WIDTH).padTop(8).row();
        Table go = new Table();
        go.add(style.keycap("Enter")).padRight(8);
        go.add(style.label("to continue", UiStyle.TEXT_SECONDARY));
        words.add(go).padTop(16).row();
        card.add(icon(lessonPicture, LESSON_PICTURE)).size(LESSON_PICTURE).top().padRight(24);
        card.add(words).top();
        card.setVisible(false);
        return card;
    }

    /** Freezes the training and shows a card; updateLesson glides the camera to its focus. */
    private void showLesson(Lesson next) {
        lesson = next;
        lessonSeconds = 0;
        stopWalking();
        state = GameState.LESSON;
        keys.clear();
        lessonTitle.setText(next.getTitle());
        lessonBody.setText(next.getBody());
        lessonPicture.show(next.getPicture());
        lessonCard.setVisible(true);
        tutorialCard.setVisible(false);
        toast.hideNow();
        sounds.play("radio");
    }

    /** While the card is up only the camera moves; Enter or Space carries on. */
    private void updateLesson(float seconds) {
        lessonSeconds += seconds;
        active().settleSlide(seconds);
        if (lesson.getPicture() == Lesson.Picture.FIRE && !fireDemoDone && lessonSeconds >= FIRE_DEMO_SECONDS) {
            fireDemoDone = true;                  // the camera has arrived: now it spreads
            if (tutorial.spreadFireDemo(board) != null) {
                sounds.play("fire_spread");
                movement.computeSight(board, active());
            }
        }
        int[] focus = lesson.getFocus();
        if (focus != null) {
            double toFocus = smooth(Math.min(1, lessonSeconds / PAN_GLIDE_SECONDS));
            double row = active().getDrawRow() + (focus[0] - active().getDrawRow()) * toFocus;
            double col = active().getDrawCol() + (focus[1] - active().getDrawCol()) * toFocus;
            camera.follow(row, col);
        }
        boolean go = keys.wasPressed(Input.Keys.ENTER) || keys.wasPressed(Input.Keys.NUMPAD_ENTER)
                || keys.wasPressed(Input.Keys.SPACE);
        if (go && lessonSeconds >= LESSON_MIN_SECONDS) {
            closeLesson();
        }
    }

    /** Back to playing; the camera still glides back from the card's focus, and the game waits for it. */
    private void closeLesson() {
        int[] focus = lesson.getFocus();
        lessonCard.setVisible(false);
        tutorialCard.setVisible(true);
        state = GameState.PLAYING;
        keys.clear();
        sounds.play("click");
        if (focus != null) {
            panRow = focus[0];
            panCol = focus[1];
            panSeconds = PAN_GLIDE_SECONDS + PAN_HOLD_SECONDS; // only the glide back is left
        }
        lesson = null;
    }

    /** The picture on the card: the role, the kind of survivor, fire or cracked floor. */
    private static final class LessonPicture implements rescuegrid.model.Drawable {

        private rescuegrid.model.Drawable picture;
        private rescuegrid.model.Drawable[] team; // the roles card: all three side by side

        void show(Lesson.Picture kind) {
            team = null;
            switch (kind) {
                case ROLES:
                    team = new rescuegrid.model.Drawable[] {new Medic(0, 0), new Engineer(0, 0), new DogHandler(0, 0)};
                    picture = null;
                    break;
                case MINOR:
                    picture = new MinorSurvivor(0, 0, Survivor.DEFAULT_CONDITION);
                    break;
                case TRAPPED:
                    SeriousSurvivor trapped = new SeriousSurvivor(0, 0, Survivor.DEFAULT_CONDITION);
                    trapped.setTrapped(true);
                    picture = trapped;
                    break;
                case CRITICAL:
                    picture = new CriticalSurvivor(0, 0, Survivor.DEFAULT_CONDITION);
                    break;
                case FIRE:
                    picture = new Fire(0, 0);
                    break;
                case AFTERSHOCK:
                    picture = new CrackedFloor(0, 0);
                    break;
                case ROCK:
                    picture = new Rubble(0, 0);
                    break;
                default:
                    picture = new SeriousSurvivor(0, 0, Survivor.DEFAULT_CONDITION);
                    break;
            }
        }

        @Override
        public void draw(Painter painter, float x, float y, float size, AssetManager assets) {
            if (team != null) {
                float each = size * 0.56f; // the figures are narrower than their square, so they can overlap
                for (int i = 0; i < team.length; i++) {
                    team[i].draw(painter, x - size * 0.03f + i * size * 0.24f, y + (size - each) / 2, each, assets);
                }
            } else if (picture != null) {
                picture.draw(painter, x, y, size, assets);
            }
        }
    }

    private Rescuer active() {
        return board.getActiveRescuer();
    }

    private void handleActionKeys() {
        // wasPressed() uses the press up, so each key is read exactly once, here.
        boolean one = keys.wasPressed(Input.Keys.NUM_1);
        boolean two = keys.wasPressed(Input.Keys.NUM_2);
        boolean three = keys.wasPressed(Input.Keys.NUM_3);
        boolean tab = keys.wasPressed(Input.Keys.TAB);
        boolean backupKey = keys.wasPressed(Input.Keys.Q);
        boolean abilityKey = keys.wasPressed(Input.Keys.E);
        boolean sprayKey = keys.wasPressed(Input.Keys.F);

        if (sprayKey && tutorial != null && !tutorial.canUseExtinguisher()) {
            notYet();
        } else if (sprayKey) {
            spray();
        }

        boolean roleKey = one || two || three || tab;
        if (roleKey && tutorial != null && !tutorial.canChangeRole()) {
            notYet();
        } else if (one) {
            switchRole(0);
        } else if (two) {
            switchRole(1);
        } else if (three) {
            switchRole(2);
        } else if (tab) {
            switchRole(-1);
        }

        if (backupKey && tutorial != null && !tutorial.canCallBackup()) {
            notYet();
        } else if (backupKey) {
            try {
                checkNotChangingGear();
                toast.show(active().callBackup(board)); // TurnManager sends a stretcher team
                sounds.play("radio");
                radioSecondsLeft = RADIO_SECONDS;
                if (tutorial != null) {
                    tutorial.onBackupCalled();
                }
            } catch (InvalidMoveException e) {
                sounds.play("denied");
                toast.show(e.getMessage());
            }
        }

        if (abilityKey && tutorial != null && !tutorial.canUseAbility(active().getSpecialName())) {
            notYet();
        } else if (abilityKey) {
            try {
                checkNotChangingGear();
                double[] secondsBefore = secondsLeftOfEveryone();
                Tile faced = active().getFacedTile(board);
                double practiceBefore = faced == null ? -1 : faced.getPracticeSeconds();
                String result = active().specialAction(board);
                sounds.play(active().getSpecialSound());
                toast.show(result);
                showHealing(secondsBefore, faced, practiceBefore);
                if (tutorial != null) {
                    tutorial.onAbility(active().getSpecialName());
                }
            } catch (InvalidMoveException e) {
                sounds.play("denied");
                toast.show(e.getMessage());
            }
        }
    }

    private double[] secondsLeftOfEveryone() {
        List<Survivor> survivors = board.getSurvivors();
        double[] seconds = new double[survivors.size()];
        for (int i = 0; i < survivors.size(); i++) {
            seconds[i] = turns.getSecondsLeft(survivors.get(i));
        }
        return seconds;
    }

    /** After E: if the Medic treated someone or the training dummy, shows the seconds gained over them. */
    private void showHealing(double[] secondsBefore, Tile faced, double practiceBefore) {
        if (faced != null && faced.getPracticeSeconds() > practiceBefore + 0.5) {
            long gained = Math.round(faced.getPracticeSeconds() - practiceBefore);
            heals.add(new HealEffect(null, faced.getRow(), faced.getCol(), "+" + gained + " s"));
            return;
        }
        Survivor patient = active().getLastHelped(); // only the Medic helps someone directly
        if (patient == null) {
            return;
        }
        String text;
        if (!turns.isSurvivorsWeakening()) {
            text = patient.canCallBackup() ? "Stabilised" : "Treated"; // training's calm part: no timers yet
        } else {
            double gained = turns.getSecondsLeft(patient) - secondsBefore[board.getSurvivors().indexOf(patient)];
            text = gained >= 1 ? "+" + Math.round(gained) + " s" : "Treated";
        }
        heals.add(new HealEffect(patient, patient.getRow(), patient.getCol(), text));
    }

    /** Treat's effect on the map; survivor is null for the training dummy. */
    private static final class HealEffect {
        final Survivor survivor;
        final int row;
        final int col;
        final String text;
        double age;

        HealEffect(Survivor survivor, int row, int col, String text) {
            this.survivor = survivor;
            this.row = row;
            this.col = col;
            this.text = text;
        }
    }

    /** True for a moment after this survivor (or, with null, the tile at row, col) was treated. */
    private boolean isJustTreated(Survivor survivor, int row, int col) {
        for (HealEffect heal : heals) {
            boolean same = survivor != null ? heal.survivor == survivor
                    : heal.survivor == null && heal.row == row && heal.col == col;
            if (same && heal.age < TIMER_FLASH_SECONDS) {
                return true;
            }
        }
        return false;
    }

    private void drawHeals() {
        for (HealEffect heal : heals) {
            if (!camera.isInView(heal.row, heal.col)) {
                continue;
            }
            float t = (float) (heal.age / HEAL_EFFECT_SECONDS);
            float fade = t < 0.7f ? 1f : (1f - t) / 0.3f;
            Color green = new Color(HEAL.r, HEAL.g, HEAL.b, fade);
            float x = camera.toMapX(heal.col);
            float y = camera.toMapY(heal.row);
            for (int i = 0; i < 3; i++) {
                float cx = x + TILE_SIZE * (0.2f + 0.3f * i);
                float cy = y + TILE_SIZE * (0.4f - 0.2f * (i % 2)) - t * TILE_SIZE * (0.9f + 0.2f * i);
                drawCross(green, cx, cy, TILE_SIZE / 5f);
            }
            painter.textOnBox(heal.text, green, HINT_BOX, x + TILE_SIZE / 2f,
                    y - TILE_SIZE * 0.95f - t * TILE_SIZE * 0.5f, 4);
        }
    }

    private void drawCross(Color color, float centerX, float centerY, float size) {
        float thick = size / 3;
        painter.fillRect(color, centerX - size / 2, centerY - thick / 2, size, thick);
        painter.fillRect(color, centerX - thick / 2, centerY - size / 2, thick, size);
    }

    /** The training dummy's practice timer, while it is in sight. */
    private void drawPracticeTimers() {
        int lastRow = Math.min(camera.getFirstRow() + VIEW_ROWS + 1, board.getRows());
        int lastCol = Math.min(camera.getFirstCol() + VIEW_COLS + 1, board.getCols());
        for (int row = camera.getFirstRow(); row < lastRow; row++) {
            for (int col = camera.getFirstCol(); col < lastCol; col++) {
                double seconds = board.getTile(row, col).getPracticeSeconds();
                if (seconds < 0 || !board.isVisible(row, col)) {
                    continue;
                }
                Color color = isJustTreated(null, row, col) ? HEAL
                        : seconds <= TurnManager.FADING_WARNINGS[1] ? UiStyle.ERROR
                        : seconds <= TurnManager.FADING_WARNINGS[0] ? UiStyle.WARNING : UiStyle.TEXT;
                painter.textOnBox((int) Math.ceil(seconds) + " s", color, HINT_BOX,
                        camera.toMapX(col) + TILE_SIZE / 2f, camera.toMapY(row) + TILE_SIZE + 6, 4);
            }
        }
    }

    /** F: the extinguisher puts out fire in a line in front. */
    private void spray() {
        Extinguisher extinguisher = board.getTeam().getExtinguisher();
        if (extinguisher == null) {
            sounds.play("denied");
            toast.show("No extinguisher yet: red ones hang on some walls. Walk into one to take it");
            return;
        }
        try {
            checkNotChangingGear();
            for (int[] spot : extinguisher.spray(board, active())) {
                sprays.add(new double[] {spot[0], spot[1], 0});
            }
            sounds.play("spray");
        } catch (InvalidMoveException e) {
            sounds.play("denied");
            toast.show(e.getMessage());
        }
    }

    private void drawSprays() {
        for (double[] spray : sprays) {
            int row = (int) spray[0];
            int col = (int) spray[1];
            if (!camera.isInView(row, col)) {
                continue;
            }
            int frame = Math.min(3, (int) (spray[2] / SPRAY_SECONDS * 4));
            TextureRegion puff = assets.getFrame("puff", 0, frame, AssetManager.TILE_PIXELS,
                    AssetManager.CHARACTER_PIXELS);
            if (puff != null) {
                float height = TILE_SIZE * AssetManager.CHARACTER_PIXELS / (float) AssetManager.TILE_PIXELS;
                painter.image(puff, camera.toMapX(col), camera.toMapY(row) + TILE_SIZE - height, TILE_SIZE, height);
            }
        }
    }

    /** In training, a key that hasn't been taught yet does nothing but say so. */
    private void notYet() {
        sounds.play("denied");
        toast.show("Not yet: follow the training card");
    }

    private void checkNotChangingGear() throws InvalidMoveException {
        if (board.getTeam().isChangingGear()) {
            throw new InvalidMoveException("Changing gear...");
        }
    }

    /**
     * Hold-to-walk with WASD or the arrow keys; the key pressed last wins. Letting go
     * finishes the slide at once instead of gliding on.
     */
    private void handleMovement(double seconds) {
        walkKeys.read(keys); // a press during a step is kept for the next one
        Direction direction = walkKeys.facing(keys);
        if (direction == null) {
            bumped = null; // let go of the key: walking into them again asks again
            bumpedTile = null;
            if (!walkKeys.hasQueued()) {
                active().finishSlide();
                return;
            }
        }
        if (board.getTeam().isChangingGear()) {
            return; // can't walk while putting on the new role's gear
        }
        Rescuer rescuer = active();
        if (direction != null) {
            rescuer.setFacing(direction); // turn even if the step is blocked
        }
        if (!rescuer.canStep()) {
            return;
        }
        direction = walkKeys.takeStep(keys); // a quick press while the last step was sliding still steps
        rescuer.setFacing(direction);
        Survivor ahead = movement.survivorAhead(board, rescuer, direction);
        if (ahead != null) {
            if (ahead != bumped) {
                walkInto(ahead);
            }
            return;
        }
        if (!movement.canStep(board, rescuer, direction)) {
            Tile faced = rescuer.getFacedTile(board);
            if (faced != null && faced.takeExtinguisher()) {
                board.getTeam().giveExtinguisher();
                sounds.play("pickup");
                toast.show("Fire extinguisher! Face fire and press F: it puts out up to 3 in a line");
                return;
            }
            bumpInto(faced);
            return;
        }
        bumped = null;
        bumpedTile = null;
        rescuer.moveTo(rescuer.getRow() + direction.getRowChange(), rescuer.getCol() + direction.getColChange());
        sounds.play("step");
        afterStep();
    }

    /** Walking into a survivor helps them (they follow, or are picked up), or says what they need first. */
    private void walkInto(Survivor survivor) {
        bumped = survivor;
        survivor.reveal();
        try {
            survivor.reachedBy(active());
            sounds.play("pickup");
        } catch (InvalidMoveException e) {
            sounds.play("denied");
            toast.show(e.getMessage());
        }
    }

    /** The direction key held (or just tapped), or null; with several held, the newest wins. */
    static Direction heldDirection(KeyboardInput keys) {
        return toDirection(keys.newestDown(DIRECTION_KEYS));
    }

    /** The direction key newly pressed since the last frame (the newest one), or null. */
    static Direction pressedDirection(KeyboardInput keys) {
        return toDirection(keys.newestPressed(DIRECTION_KEYS));
    }

    private static final int[] DIRECTION_KEYS = {Input.Keys.W, Input.Keys.UP, Input.Keys.S, Input.Keys.DOWN,
        Input.Keys.A, Input.Keys.LEFT, Input.Keys.D, Input.Keys.RIGHT};

    private static Direction toDirection(int key) {
        switch (key) {
            case Input.Keys.W:
            case Input.Keys.UP:
                return Direction.UP;
            case Input.Keys.S:
            case Input.Keys.DOWN:
                return Direction.DOWN;
            case Input.Keys.A:
            case Input.Keys.LEFT:
                return Direction.LEFT;
            case Input.Keys.D:
            case Input.Keys.RIGHT:
                return Direction.RIGHT;
            default:
                return null;
        }
    }

    /** At the exit: deliver who you bring, or with hands free and the goal reached, leave. */
    private void afterStep() {
        Rescuer rescuer = active();
        int row = rescuer.getRow();
        int col = rescuer.getCol();
        Tile here = board.getTile(row, col);
        if (here.isExit() && (rescuer.isCarrying() || rescuer.isLeading())) {
            rescuer.deliverAll();
            sounds.play("rescued");
            if (turns.isTargetReached() && board.getStillInsideCount() > 0) {
                toast.show("Step off and back on to leave");
            }
            return;
        }
        if (here.isExit()) {
            // On success update() ends the level.
            if (!turns.evacuate()) {
                toast.show("Save " + turns.getStillNeeded() + " more before you leave");
            }
        }
    }

    /** Walking into furniture: a thud, and its name the first time per level, so it's clear it is solid. */
    private void bumpInto(Tile tile) {
        if (tile == null || tile == bumpedTile || tile.getBumpName() == null) {
            return;
        }
        bumpedTile = tile;
        sounds.play("denied");
        if (furnitureNamed.add(tile.getBumpName())) {
            toast.show(tile.getBumpName() + ": furniture blocks the way");
        }
    }

    /** Changes the role on the map (index 0/1/2, or -1 for the next one). */
    private void switchRole(int index) {
        try {
            if (index < 0) {
                board.getTeam().switchToNext();
            } else {
                board.getTeam().switchTo(index);
            }
            sounds.play("switch"); // no message: the dust puff, the bar and the HUD show the change
        } catch (InvalidMoveException e) {
            sounds.play("denied");
            toast.show(e.getMessage());
        }
    }

    private void togglePause() {
        if (state == GameState.PLAYING) {
            state = GameState.PAUSED;
            keys.clear();
            walkKeys.clear();
        } else if (state == GameState.PAUSED) {
            state = GameState.PLAYING;
        }
        if (state == GameState.PAUSED) {
            showPauseOptions();
            pauseMenu.reset();
        }
        pauseCard.setVisible(state == GameState.PAUSED);
    }

    /** Turns what happened in the world tick into sounds, messages and screen shake. */
    private void handleEvents(List<GameEvent> events) {
        for (GameEvent event : events) {
            switch (event.getType()) {
                case RESCUER_HURT:
                    sounds.play("hurt");
                    break;
                case RESCUER_DOWNED:
                    sounds.play("downed");
                    break;
                case ROLE_TAKEOVER:
                    sounds.play("switch");
                    break;
                case FIRE_SPREAD:
                    sounds.play("fire_spread");
                    break;
                case SURVIVOR_LOST:
                    sounds.play("survivor_lost");
                    hud.flashLost();
                    toast.alert(event.getMessage() + ": " + board.getStillInsideCount() + " still alive inside");
                    continue;
                case BACKUP_ARRIVED:
                    sounds.play("rescued");
                    continue; // the stretcher team and "Saved!" show it: no message
                case BACKUP_BLOCKED:
                    sounds.play("denied");
                    toast.alert(event.getMessage());
                    continue;
                case HELP_CALL:
                    sounds.play("help_call");
                    break;
                case AFTERSHOCK_WARNING:
                    sounds.play("aftershock_warning");
                    shake(WARNING_SHAKE_SECONDS, WARNING_SHAKE_PIXELS);
                    break;
                case AFTERSHOCK:
                    sounds.play("aftershock");
                    shake(AFTERSHOCK_SHAKE_SECONDS, AFTERSHOCK_SHAKE_PIXELS);
                    break;
                case SURVIVOR_FADING:
                    sounds.play("time_warning");
                    if (isFadingSurvivorInView()) {
                        continue; // the red outline and seconds already show it: no message
                    }
                    break;
                default:
                    break;
            }
            if (!event.getMessage().isEmpty()) {
                toast.show(event.getMessage());
            }
        }
    }

    /** True if a fading survivor is on screen, so the map already shows it. */
    private boolean isFadingSurvivorInView() {
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isWaiting() && turns.isFading(survivor)
                    && camera.isInView(survivor.getRow(), survivor.getCol())) {
                return true;
            }
        }
        return false;
    }

    private void shake(double seconds, int pixels) {
        shakeSecondsLeft = seconds;
        shakePixels = pixels;
    }

    /** Shows the result over the map for END_PAUSE_SECONDS, then the result screen. */
    private void finishLevel() {
        boolean success = turns.isSuccess();
        state = GameState.ENDING;
        endSecondsLeft = END_PAUSE_SECONDS;
        sounds.stopMusic();
        sounds.play(success ? "success" : "failure");
        String complete = level.isTutorial() ? "TRAINING COMPLETE" : "MISSION COMPLETE";
        endTitle.setText(success ? complete : "MISSION FAILED");
        endTitle.setColor(success ? EXIT_GUIDE : UiStyle.ERROR);
        endLine.setText(MissionReport.describeEnd(board, level));
        endCard.setVisible(true);
        toast.hideNow();
    }

    private void showResults() {
        boolean success = turns.isSuccess();
        state = success ? GameState.LEVEL_COMPLETE : GameState.GAME_OVER;
        game.showResult(success, level, board, turns.getElapsedSeconds());
    }

    /** The map through the camera, shaken during aftershocks. */
    private void drawWorld() {
        float shakeX = 0;
        float shakeY = 0;
        if (shakeSecondsLeft > 0 && state == GameState.PLAYING && panSeconds < 0) { // still while a card is up
            shakeX = shakeRandom.nextInt(2 * shakePixels + 1) - shakePixels;
            shakeY = shakeRandom.nextInt(2 * shakePixels + 1) - shakePixels;
        }
        // The map fills only the left part of the scaled window; the HUD is on the right.
        Viewport fit = stage.getViewport();
        int mapWidth = Math.round(fit.getScreenWidth() * (float) VIEW_WIDTH / GameFrame.WINDOW_WIDTH);
        HdpiUtils.glViewport(fit.getScreenX(), fit.getScreenY(), mapWidth, fit.getScreenHeight());
        painter.begin(camera.getProjection(shakeX, shakeY));
        drawTiles();
        drawCollapseWarning();
        drawFog();
        drawFacedTile();
        drawAbilityReach();
        drawPeople();
        drawBackup();
        drawTimers();
        drawHeals();
        drawSprays();
        drawHelpCalls();
        drawGuide();
        drawRoleKeyPrompt();
        drawSurvivorHint();
        painter.end();
    }

    /** Things on top of the map that never scroll or shake: edge glow, arrows and the pause veil. */
    private void drawOverlay() {
        painter.begin(overlayCamera.combined);
        drawEdgeGlow();
        drawBackupBlockers();
        drawHelpArrows();
        drawGuideArrow();
        if (state == GameState.PAUSED || state == GameState.BRIEFING || state == GameState.ENDING) {
            painter.fillRect(PAUSE_SCRIM, 0, 0, VIEW_WIDTH, VIEW_HEIGHT);
        }
        painter.end();
    }

    /** Only the tiles inside the camera window are drawn (about 190, not the whole map). */
    private void drawTiles() {
        int lastRow = Math.min(camera.getFirstRow() + VIEW_ROWS + 1, board.getRows());
        int lastCol = Math.min(camera.getFirstCol() + VIEW_COLS + 1, board.getCols());
        for (int row = camera.getFirstRow(); row < lastRow; row++) {
            for (int col = camera.getFirstCol(); col < lastCol; col++) {
                board.getTile(row, col).drawOnBoard(painter, camera.toMapX(col), camera.toMapY(row), TILE_SIZE,
                        assets, board);
            }
        }
    }

    /** 0 to 1 and back, WARNING_PULSES_PER_SECOND times a second. */
    private float warningPulse() {
        double cycles = wallSeconds() * WARNING_PULSES_PER_SECOND; // wall time: keeps pulsing on a frozen lesson card
        return (float) (0.5 - 0.5 * Math.cos(cycles * 2 * Math.PI));
    }

    /** Before an aftershock, the tiles that are about to collapse pulse orange. */
    private void drawCollapseWarning() {
        if (!turns.isAftershockComing()) {
            return;
        }
        float pulse = warningPulse();
        Color fill = new Color(UiStyle.WARNING.r, UiStyle.WARNING.g, UiStyle.WARNING.b, 0.15f + 0.30f * pulse);
        Color edge = new Color(UiStyle.WARNING.r, UiStyle.WARNING.g, UiStyle.WARNING.b, 0.5f + 0.5f * pulse);
        int lastRow = Math.min(camera.getFirstRow() + VIEW_ROWS + 1, board.getRows());
        int lastCol = Math.min(camera.getFirstCol() + VIEW_COLS + 1, board.getCols());
        for (int row = camera.getFirstRow(); row < lastRow; row++) {
            for (int col = camera.getFirstCol(); col < lastCol; col++) {
                if (turns.willCollapse(row, col)) {
                    float x = camera.toMapX(col);
                    float y = camera.toMapY(row);
                    painter.fillRect(fill, x, y, TILE_SIZE, TILE_SIZE);
                    painter.outlineRect(edge, x, y, TILE_SIZE, TILE_SIZE, 2);
                }
            }
        }
    }

    /** A ring and "HELP!" over each calling survivor, even in the dark. */
    private void drawHelpCalls() {
        if (helpCallsHidden()) {
            return;
        }
        float ring = (float) ((turns.getElapsedSeconds() * 1.5) % 1.0); // grows from 0 to 1, then restarts
        Color edge = new Color(1, 1, 1, 0.9f * (1 - ring));
        for (Survivor survivor : turns.getCallingSurvivors()) {
            if (!camera.isInView(survivor.getRow(), survivor.getCol())) {
                continue;
            }
            float cx = camera.toMapX(survivor.getCol()) + TILE_SIZE / 2f;
            float cy = camera.toMapY(survivor.getRow()) + TILE_SIZE / 2f;
            float size = TILE_SIZE * (0.4f + 1.2f * ring);
            painter.outlineOval(edge, cx - size / 2, cy - size / 2, size, size, 2);
            painter.text("HELP!", Color.WHITE, cx, cy - TILE_SIZE * 0.8f);
        }
    }

    /** Training: the one thing to look at right now (a door, survivor or rubble), or null. */
    private int[] trainingMarker() {
        if (state == GameState.LESSON) {
            return lesson.getFocus();
        }
        return tutorial == null ? null : tutorial.getMarker(board);
    }

    private String trainingMarkerLabel() {
        return state == GameState.LESSON ? lesson.getLabel() : tutorial.getMarkerLabel();
    }

    /**
     * One thing pulses at a time: in training, this step's target (yellow, with a
     * bobbing arrow); otherwise the exit (green). Training puts the arrow on the exit too.
     */
    private void drawGuide() {
        int[] marker = trainingMarker();
        if (marker != null) {
            drawBeacon(marker[0], marker[1], trainingMarkerLabel(), OBJECTIVE_ARROW, true);
        } else if (isGuidingToExit()) {
            drawBeacon(exitRow, exitCol, "EXIT", EXIT_GUIDE, tutorial != null);
        }
    }

    /** The same guide, as an arrow at the edge of the view when it's off screen. */
    private void drawGuideArrow() {
        int[] marker = trainingMarker();
        if (marker != null) {
            if (!camera.isInView(marker[0], marker[1])) {
                drawEdgeArrow(marker[0], marker[1], trainingMarkerLabel(), OBJECTIVE_ARROW);
            }
        } else if (isGuidingToExit() && !camera.isInView(exitRow, exitCol)) {
            drawEdgeArrow(exitRow, exitCol, "EXIT", EXIT_GUIDE);
        }
    }

    /** Training: while a door is being pointed out, calls for help wait (one thing at a time). */
    private boolean helpCallsHidden() {
        return tutorial != null && tutorial.isShowingDoor();
    }

    /** Next to a survivor, a line under them says what they need. */
    private void drawSurvivorHint() {
        Rescuer rescuer = active();
        for (Survivor survivor : board.getSurvivors()) {
            int distance = Math.abs(survivor.getRow() - rescuer.getRow())
                    + Math.abs(survivor.getCol() - rescuer.getCol());
            String need = survivor.getNeed();
            if (distance == 1 && survivor.isWaiting() && survivor.isRevealed() && need != null) {
                float centerX = camera.toMapX(survivor.getCol()) + TILE_SIZE / 2f;
                float top = camera.toMapY(survivor.getRow()) + TILE_SIZE + 6;
                if (turns.isSurvivorsWeakening() && !survivor.isBackupComing()) {
                    top += TIMER_LINE; // under their timer
                }
                painter.textOnBox(need, Color.WHITE, HINT_BOX, centerX, top, 4);
            }
        }
    }

    private void drawBeacon(int row, int col, String label, Color color) {
        drawBeacon(row, col, label, color, false);
    }

    /** A pulsing outline and a label; with a pointer, a yellow arrow bobs between them. */
    private void drawBeacon(int row, int col, String label, Color color, boolean pointer) {
        if (!camera.isInView(row, col)) {
            return;
        }
        if (pointer) {
            float x = camera.toMapX(col);
            float y = camera.toMapY(row);
            drawObjectiveArrow(x + TILE_SIZE / 2f, y - TILE_SIZE * 0.55f);
            float pulse = (float) (0.5 - 0.5 * Math.cos(wallSeconds() * 2 * Math.PI));
            Color edge = new Color(color.r, color.g, color.b, 0.5f + 0.5f * pulse);
            float grow = 4 * pulse;
            painter.outlineRect(edge, x - grow, y - grow, TILE_SIZE + 2 * grow, TILE_SIZE + 2 * grow, 3);
            // Above the arrow: the key to press here and the word, e.g. [E] RUBBLE.
            String key = actionKeyHere();
            drawKeyPrompt(key, label, color, x + TILE_SIZE / 2f, y - TILE_SIZE * 1.4f);
            return;
        }
        float pulse = (float) (0.5 - 0.5 * Math.cos(wallSeconds() * 2 * Math.PI));
        Color edge = new Color(color.r, color.g, color.b, 0.5f + 0.5f * pulse);
        float x = camera.toMapX(col);
        float y = camera.toMapY(row);
        float grow = 4 * pulse;
        painter.outlineRect(edge, x - grow, y - grow, TILE_SIZE + 2 * grow, TILE_SIZE + 2 * grow, 3);
        painter.text(label, color, x + TILE_SIZE / 2f, y - TILE_SIZE * 1.2f); // above a head and its "!" bubble
    }

    /**
     * Training: the key to press at the yellow target ("E", "Q"), or null. Role keys
     * show over the rescuer's head instead (drawRoleKeyPrompt), and cards show none.
     */
    private String actionKeyHere() {
        if (tutorial == null || state == GameState.LESSON || tutorial.isRoleKeyHint()) {
            return null;
        }
        String key = tutorial.getKeyHint();
        return "WASD".equals(key) ? null : key;
    }

    /**
     * A keycap and a word on one dark strip, e.g. [E] RUBBLE, its bottom at bottomY.
     * With no key, just the word. Twice the size of map signs, so it reads at a glance.
     */
    private void drawKeyPrompt(String key, String word, Color wordColor, float centerX, float bottomY) {
        int scale = 2;
        float pad = 8;
        float keyWidth = key == null ? 0 : painter.textWidth(key, scale) + 2 * pad;
        float gap = key == null ? 0 : 8;
        float wordWidth = painter.textWidth(word, scale);
        float height = 16 + 2 * pad;
        float left = centerX - (keyWidth + gap + wordWidth) / 2;
        float top = bottomY - height;
        painter.fillRect(PROMPT_BACK, left - pad, top - 4, keyWidth + gap + wordWidth + 2 * pad, height + 8);
        if (key != null) {
            painter.fillRect(KEYCAP_EDGE, left, top + 3, keyWidth, height);       // the key's lower edge
            painter.fillRect(KEYCAP_FACE, left, top, keyWidth, height - 2);
            painter.outlineRect(UiStyle.TEXT, left, top, keyWidth, height - 2, 2);
            painter.textScaled(key, UiStyle.TEXT, left + keyWidth / 2, top + pad - 1, scale);
        }
        painter.textScaled(word, wordColor, left + keyWidth + gap + wordWidth / 2, top + pad - 1, scale);
    }

    /**
     * Training: when the next thing is a role key (or walking), a keycap floats over
     * the rescuer's head, e.g. [2] ENGINEER, so the key is where the player is looking.
     */
    private void drawRoleKeyPrompt() {
        if (tutorial == null || state != GameState.PLAYING || isShowingDone() || panSeconds >= 0) {
            return;
        }
        String key = tutorial.getKeyHint();
        String word;
        if ("WASD".equals(key)) {
            word = "WALK";
        } else if (tutorial.isRoleKeyHint()) {
            word = ROLE_NAMES[Integer.parseInt(key) - 1];
        } else {
            return;
        }
        Rescuer rescuer = active();
        float bob = (float) (3 * Math.sin(wallSeconds() * 2 * Math.PI * ARROW_BOB_HZ));
        drawKeyPrompt(key, word, OBJECTIVE_ARROW, camera.toMapX(rescuer.getDrawCol()) + TILE_SIZE / 2f,
                camera.toMapY(rescuer.getDrawRow()) - TILE_SIZE * 0.6f - bob);
    }

    /**
     * A big yellow arrow pointing down, bobbing so the eye finds it without reading.
     * tipY is where the tip rests; it bobs up from there.
     */
    private void drawObjectiveArrow(float centerX, float tipY) {
        float bob = (float) (ARROW_BOB_PIXELS * (0.5 - 0.5 * Math.cos(wallSeconds() * 2 * Math.PI * ARROW_BOB_HZ)));
        float tip = tipY - bob;
        float half = 16;
        float head = 20;
        float stem = 8;
        float stemHeight = 14;
        float o = 3; // dark outline so it reads on any floor
        painter.fillRect(ARROW_OUTLINE, centerX - stem / 2 - o, tip - head - stemHeight - o, stem + 2 * o,
                stemHeight + o);
        painter.fillPolygon(ARROW_OUTLINE, centerX, tip + o * 1.6f, centerX - half - o * 1.6f, tip - head - o * 0.6f,
                centerX + half + o * 1.6f, tip - head - o * 0.6f);
        painter.fillRect(OBJECTIVE_ARROW, centerX - stem / 2, tip - head - stemHeight, stem, stemHeight + 1);
        painter.fillPolygon(OBJECTIVE_ARROW, centerX, tip, centerX - half, tip - head, centerX + half, tip - head);
    }

    /** For calls from off screen: an arrow at the edge of the view pointing towards them. */
    private void drawHelpArrows() {
        if (helpCallsHidden()) {
            return;
        }
        for (Survivor survivor : turns.getCallingSurvivors()) {
            if (!camera.isInView(survivor.getRow(), survivor.getCol())) {
                drawEdgeArrow(survivor.getRow(), survivor.getCol(), "HELP!", Color.WHITE);
            }
        }
    }

    private void drawEdgeArrow(int row, int col, String label, Color color) {
        float centerX = VIEW_WIDTH / 2f;
        float centerY = (VIEW_HEIGHT - camera.getBottomCover()) / 2f; // keep arrows above the training card
        float margin = 40;
        float dx = camera.toScreenX(col) + TILE_SIZE / 2f - centerX;
        float dy = camera.toScreenY(row) + TILE_SIZE / 2f - centerY;
        // Walk out from the middle until we touch the edge of the view (minus a margin).
        float scale = Math.min((centerX - margin) / Math.max(1, Math.abs(dx)),
                (centerY - margin) / Math.max(1, Math.abs(dy)));
        float x = centerX + dx * scale;
        float y = centerY + dy * scale;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        float ux = dx / length;
        float uy = dy / length;
        float tip = 14;
        painter.fillPolygon(color,
                x + ux * tip, y + uy * tip,
                x - ux * tip / 2 - uy * tip * 0.7f, y - uy * tip / 2 + ux * tip * 0.7f,
                x - ux * tip / 2 + uy * tip * 0.7f, y - uy * tip / 2 - ux * tip * 0.7f);
        painter.text(label, color, x - ux * 28, y - uy * 28 - 6);
    }

    /** A faint orange glow at the edges of the map that pulses until the aftershock. */
    private void drawEdgeGlow() {
        if (!turns.isAftershockComing()) {
            return;
        }
        Color glow = new Color(UiStyle.WARNING.r, UiStyle.WARNING.g, UiStyle.WARNING.b, EDGE_GLOW_ALPHA * warningPulse());
        Color clear = new Color(UiStyle.WARNING.r, UiStyle.WARNING.g, UiStyle.WARNING.b, 0);
        float w = EDGE_GLOW_WIDTH;
        painter.gradientRect(0, 0, VIEW_WIDTH, w, glow, glow, clear, clear);                              // top
        painter.gradientRect(0, VIEW_HEIGHT - w, VIEW_WIDTH, w, clear, clear, glow, glow);                // bottom
        painter.gradientRect(0, 0, w, VIEW_HEIGHT, glow, clear, clear, glow);                             // left
        painter.gradientRect(VIEW_WIDTH - w, 0, w, VIEW_HEIGHT, clear, glow, glow, clear);                // right
    }

    /** Black over unexplored tiles, a dark veil over tiles you remember but can't see now. */
    private void drawFog() {
        int lastRow = Math.min(camera.getFirstRow() + VIEW_ROWS + 1, board.getRows());
        int lastCol = Math.min(camera.getFirstCol() + VIEW_COLS + 1, board.getCols());
        for (int row = camera.getFirstRow(); row < lastRow; row++) {
            for (int col = camera.getFirstCol(); col < lastCol; col++) {
                if (board.isVisible(row, col)) {
                    continue;
                }
                Color veil = board.getTile(row, col).isExplored() ? REMEMBERED : UNEXPLORED;
                painter.fillRect(veil, camera.toMapX(col), camera.toMapY(row), TILE_SIZE, TILE_SIZE);
            }
        }
    }

    /**
     * The survivors (only once revealed, plus the one following you) and the
     * rescuer, top row first: people are taller than a tile in the angled view, so
     * someone lower down must overlap the head of someone above them.
     */
    private void drawPeople() {
        List<double[]> order = new ArrayList<>();       // {draw row, index}; index -1 is the rescuer
        List<Runnable> drawings = new ArrayList<>();
        for (Survivor survivor : board.getSurvivors()) {
            if (survivor.isWaiting() && survivor.isRevealed()
                    && camera.isInView(survivor.getRow(), survivor.getCol())) {
                order.add(new double[] {survivor.getRow(), drawings.size()});
                // One marker each: running out of time, the red countdown replaces the "!" bubble.
                boolean bubble = !turns.isFading(survivor);
                drawings.add(() -> survivor.drawOnMap(painter, camera.toMapX(survivor.getCol()),
                        camera.toMapY(survivor.getRow()), TILE_SIZE, assets, false, bubble));
            }
        }
        Rescuer rescuer = active();
        Survivor follower = rescuer.getFollower();
        if (follower != null) {
            double progress = rescuer.stepProgress(); // slides along with the rescuer
            order.add(new double[] {follower.getDrawRow(progress), drawings.size()});
            drawings.add(() -> follower.drawOnMap(painter, camera.toMapX(follower.getDrawCol(progress)),
                    camera.toMapY(follower.getDrawRow(progress)), TILE_SIZE, assets, progress < 1.0));
        }
        if (!rescuer.isDowned()) {
            order.add(new double[] {rescuer.getDrawRow(), drawings.size()});
            drawings.add(this::drawRescuer);
        }
        order.sort((a, b) -> Double.compare(a[0], b[0]));
        for (double[] entry : order) {
            drawings.get((int) entry[1]).run();
        }
    }

    /**
     * Seconds left under every found survivor and the follower; from 30 s they pulse
     * red. Not while backup is coming (the flare shows that) or in training's calm part.
     */
    private void drawTimers() {
        drawPracticeTimers();
        if (!turns.isSurvivorsWeakening()) {
            return;
        }
        float pulse = (float) (0.5 - 0.5 * Math.cos(wallSeconds() * 4 * Math.PI)); // 2 a second
        Color edge = new Color(UiStyle.ERROR.r, UiStyle.ERROR.g, UiStyle.ERROR.b, 0.4f + 0.6f * pulse);
        for (Survivor survivor : board.getSurvivors()) {
            if (!survivor.isWaiting() || !survivor.isRevealed() || survivor.isBackupComing()
                    || !camera.isInView(survivor.getRow(), survivor.getCol())) {
                continue;
            }
            float x = camera.toMapX(survivor.getCol());
            float y = camera.toMapY(survivor.getRow());
            if (turns.isFading(survivor)) {
                painter.outlineRect(edge, x + 2, y + 2, TILE_SIZE - 4, TILE_SIZE - 4, 3);
            }
            drawTimer(survivor, x, y);
        }
        Survivor follower = active().getFollower();
        if (follower != null) {
            double progress = active().stepProgress();
            drawTimer(follower, camera.toMapX(follower.getDrawCol(progress)),
                    camera.toMapY(follower.getDrawRow(progress)));
        }
    }

    /** "45 s" under a survivor, in white, orange (30 s) or red (10 s). */
    private void drawTimer(Survivor survivor, float x, float y) {
        double left = turns.getSecondsLeft(survivor);
        Color color = isJustTreated(survivor, 0, 0) ? HEAL
                : left <= TurnManager.FADING_WARNINGS[1] ? UiStyle.ERROR
                : left <= TurnManager.FADING_WARNINGS[0] ? UiStyle.WARNING : UiStyle.TEXT;
        painter.textOnBox((int) Math.ceil(left) + " s", color, HINT_BOX, x + TILE_SIZE / 2f, y + TILE_SIZE + 6, 4);
    }

    /**
     * Faint paw prints on the tiles the dog's scent reaches, only while Scent is ready.
     * Unexplored tiles get none, so the prints never give the map away.
     */
    private void drawAbilityReach() {
        if (state != GameState.PLAYING) {
            return;
        }
        boolean[][] reach = active().getAbilityReach(board);
        if (reach == null || !active().canUseSpecial()) {
            return;
        }
        Color paw = PAW_READY;
        int lastRow = Math.min(camera.getFirstRow() + VIEW_ROWS + 1, board.getRows());
        int lastCol = Math.min(camera.getFirstCol() + VIEW_COLS + 1, board.getCols());
        for (int row = camera.getFirstRow(); row < lastRow; row++) {
            for (int col = camera.getFirstCol(); col < lastCol; col++) {
                Tile tile = board.getTile(row, col);
                if (reach[row][col] && tile.isExplored() && tile.isWalkable()
                        && !(row == active().getRow() && col == active().getCol())) {
                    drawPaw(paw, camera.toMapX(col), camera.toMapY(row), (row + col) % 2 == 0);
                }
            }
        }
    }

    /** One paw print: a pad and four toes, a little left or right of the tile's middle. */
    private void drawPaw(Color color, float x, float y, boolean left) {
        float s = TILE_SIZE / 16f; // one sprite pixel
        float cx = x + TILE_SIZE / 2f + (left ? -2 : 2) * s;
        float cy = y + TILE_SIZE / 2f + (left ? -1 : 1) * s;
        painter.fillOval(color, cx - 2 * s, cy, 4 * s, 3 * s);
        painter.fillOval(color, cx - 3 * s, cy - 2 * s, 1.5f * s, 1.5f * s);
        painter.fillOval(color, cx - 1.5f * s, cy - 3 * s, 1.5f * s, 1.5f * s);
        painter.fillOval(color, cx, cy - 3 * s, 1.5f * s, 1.5f * s);
        painter.fillOval(color, cx + 1.5f * s, cy - 2 * s, 1.5f * s, 1.5f * s);
    }

    /** A dashed outline on the tile the active rescuer faces: that's where E acts. */
    private void drawFacedTile() {
        Tile faced = active().getFacedTile(board);
        if (faced == null || state != GameState.PLAYING) {
            return;
        }
        painter.dashedRect(FACED_TILE, camera.toMapX(faced.getCol()) + 3, camera.toMapY(faced.getRow()) + 3,
                TILE_SIZE - 6, TILE_SIZE - 6, 2, 6);
    }

    /** Backup on its way: a flare and countdown by each red survivor, and the stretcher teams. */
    private void drawBackup() {
        int flareFrame = (int) ((System.currentTimeMillis() / FLARE_FRAME_MILLIS) % 2);
        TextureRegion flare = assets.getFrame("flare", 0, flareFrame, AssetManager.TILE_PIXELS,
                AssetManager.TILE_PIXELS);
        for (Survivor survivor : board.getSurvivors()) {
            if (!survivor.isWaiting() || !survivor.isBackupComing() || !survivor.isRevealed()
                    || !camera.isInView(survivor.getRow(), survivor.getCol())) {
                continue;
            }
            float x = camera.toMapX(survivor.getCol());
            float y = camera.toMapY(survivor.getRow());
            if (flare != null) {
                painter.image(flare, x + TILE_SIZE * 0.55f, y - TILE_SIZE * 0.1f, TILE_SIZE * 0.6f,
                        TILE_SIZE * 0.6f);
            }
            StretcherTeam team = turns.getStretcherTeamFor(survivor);
            double seconds = team == null ? CriticalSurvivor.BACKUP_SECONDS : team.getSecondsToArrive();
            if (seconds < 0) {
                painter.textOnBox("BLOCKED", UiStyle.WARNING, FLARE_BOX, x + TILE_SIZE * 0.85f,
                        y + TILE_SIZE * 0.5f, 4);
            } else {
                painter.textOnBox((int) Math.ceil(seconds) + " s", UiStyle.TEXT, FLARE_BOX,
                        x + TILE_SIZE * 0.85f, y + TILE_SIZE * 0.5f, 4);
            }
        }
        for (StretcherTeam team : turns.getStretcherTeams()) {
            BackupTeam.draw(team, painter, camera, assets, board, TILE_SIZE);
        }
    }

    /** Rubble or fire keeping a stretcher team out: it pulses orange, or an arrow points to it. */
    private void drawBackupBlockers() {
        for (StretcherTeam team : turns.getStretcherTeams()) {
            int[] blocker = team.getBlocker();
            if (blocker == null) {
                continue;
            }
            if (camera.isInView(blocker[0], blocker[1])) {
                drawBeacon(blocker[0], blocker[1], "BACKUP BLOCKED", UiStyle.WARNING);
            } else {
                drawEdgeArrow(blocker[0], blocker[1], "BACKUP", UiStyle.WARNING);
            }
        }
    }

    /** The rescuer, with the gear-change puff and bar, and the radio bubble after calling backup. */
    private void drawRescuer() {
        Rescuer rescuer = active();
        float x = camera.toMapX(rescuer.getDrawCol());
        float y = camera.toMapY(rescuer.getDrawRow());
        rescuer.drawOnMap(painter, x, y, TILE_SIZE, assets);
        float height = TILE_SIZE * AssetManager.CHARACTER_PIXELS / (float) AssetManager.TILE_PIXELS;
        if (board.getTeam().isChangingGear()) {
            int frame = Math.min(3, (int) (board.getTeam().getGearChangeProgress() * 4));
            TextureRegion puff = assets.getFrame("puff", 0, frame, AssetManager.TILE_PIXELS,
                    AssetManager.CHARACTER_PIXELS);
            if (puff != null) {
                painter.image(puff, x, y + TILE_SIZE - height, TILE_SIZE, height);
            }
        }
        if (radioSecondsLeft > 0) {
            int frame = 2 + (int) ((System.currentTimeMillis() / BUBBLE_FRAME_MILLIS) % 2);
            TextureRegion bubble = assets.getFrame("emote", 0, frame, AssetManager.TILE_PIXELS,
                    AssetManager.TILE_PIXELS);
            if (bubble != null) {
                painter.image(bubble, x + TILE_SIZE * 0.45f, y - TILE_SIZE * 1.05f, TILE_SIZE * 0.75f,
                        TILE_SIZE * 0.75f);
            }
        }
        if (board.getTeam().isChangingGear()) {
            float width = TILE_SIZE - 12;
            float progress = (float) board.getTeam().getGearChangeProgress();
            float barY = y - TILE_SIZE / 2f - 10;
            painter.fillRect(GEAR_BAR_BACK, x + 6, barY, width, 6);
            painter.fillRect(UiStyle.TEXT, x + 6, barY, width * progress, 6);
        }
    }
}
