package rescuegrid.model;

/** What the game is doing right now. The world only moves while PLAYING. */
public enum GameState {
    MENU,
    BRIEFING,   // the clock doesn't run until Enter
    PLAYING,
    ENDING,     // brief "MISSION COMPLETE" over the map before the result screen
    PAUSED,
    LESSON,     // training only: frozen while a card is shown
    LEVEL_COMPLETE,
    GAME_OVER
}
