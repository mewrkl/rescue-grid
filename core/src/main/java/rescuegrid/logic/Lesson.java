package rescuegrid.logic;

/**
 * One "stop and read" card in the training: the game freezes, the camera goes
 * to the thing being explained, and the player presses Enter to carry on.
 * Tutorial decides when each lesson is due; GamePanel shows it.
 */
public class Lesson {

    public enum Picture { ROLES, MINOR, TRAPPED, CRITICAL, FIRE, AFTERSHOCK, ROCK, HIDDEN }

    private final String title;
    private final String body;
    private final Picture picture;
    private final int[] focus;
    private final String label;     // the word over the focus while the card is up

    public Lesson(String title, String body, Picture picture, int[] focus, String label) {
        this.title = title;
        this.body = body;
        this.picture = picture;
        this.focus = focus;
        this.label = label;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public Picture getPicture() {
        return picture;
    }

    /** {row, col} for the camera to show, or null to stay on the rescuer. */
    public int[] getFocus() {
        return focus;
    }

    public String getLabel() {
        return label;
    }
}
