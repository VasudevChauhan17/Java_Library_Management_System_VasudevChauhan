/** Thrown when a user attempts to reserve a book they already have on hold. */
public class AlreadyReservedException extends Exception {
    public AlreadyReservedException(String message) {
        super(message);
    }
}
