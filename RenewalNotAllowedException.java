/** Thrown when a loan cannot be renewed. */
public class RenewalNotAllowedException extends Exception {
    public RenewalNotAllowedException(String message) {
        super(message);
    }
}
