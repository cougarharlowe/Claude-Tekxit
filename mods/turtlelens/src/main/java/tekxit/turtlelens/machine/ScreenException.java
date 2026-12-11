package tekxit.turtlelens.machine;

/** A plain-words reason a screen action could not be done; shown to the Lua program as its error. */
public class ScreenException extends Exception {
    public ScreenException(String message) {
        super(message);
    }
}
