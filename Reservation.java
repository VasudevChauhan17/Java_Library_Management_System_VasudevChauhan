import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Records a member's waitlist hold on an unavailable book. */
public class Reservation {
    private final int id;
    private final int bookId;
    private final String username;
    private final LocalDate reservationDate;

    public Reservation(int id, int bookId, String username, LocalDate reservationDate) {
        this.id = id;
        this.bookId = bookId;
        this.username = username;
        this.reservationDate = reservationDate;
    }

    public int getId() {
        return id;
    }

    public int getBookId() {
        return bookId;
    }

    public String getUsername() {
        return username;
    }

    public LocalDate getReservationDate() {
        return reservationDate;
    }

    /** Format: id,bookId,username,reservationDate */
    public String toFileLine() {
        return id + "," + bookId + "," + username + "," + reservationDate;
    }

    public static Reservation fromFileLine(String line) {
        String[] parts = line.split(",", -1);
        if (parts.length != 4) {
            return null;
        }

        try {
            int id = Integer.parseInt(parts[0].trim());
            int bookId = Integer.parseInt(parts[1].trim());
            String username = parts[2].trim();
            LocalDate reservationDate = LocalDate.parse(parts[3].trim());
            if (id <= 0 || bookId <= 0 || username.isEmpty()) {
                return null;
            }
            return new Reservation(id, bookId, username, reservationDate);
        } catch (NumberFormatException | DateTimeParseException e) {
            return null;
        }
    }

    @Override
    public String toString() {
        return "Reservation ID: " + id + " | Book ID: " + bookId
                + " | Member: " + username + " | Reserved on: " + reservationDate;
    }
}
