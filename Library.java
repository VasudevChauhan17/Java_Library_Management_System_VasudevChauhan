import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

/**
 * Owns catalogue operations and persists every book-state change.
 */
public class Library {
    private final FileStorage fileStorage;
    private final List<Book> books;
    private final List<IssueRecord> issues;
    private final List<Reservation> reservations;
    private Book lastDeletedBook = null;
    private static final int LOAN_PERIOD_DAYS = 14;

    public Library(FileStorage fileStorage) {
        this.fileStorage = fileStorage;
        this.books = fileStorage.loadBooks();
        this.issues = fileStorage.loadIssues();
        this.reservations = fileStorage.loadReservations();
    }

    public Book addBook(String title, String author, int quantity) throws InvalidBookDataException {
        validateBookData(title, author, quantity);
        Book book = new Book(nextBookId(), title.trim(), author.trim(), quantity, quantity);
        books.add(book);
        fileStorage.saveBooks(books);
        return book;
    }

    public List<Book> getAvailableBooks() {
        List<Book> availableBooks = new ArrayList<>();
        for (Book book : books) {
            if (book.isAvailable()) {
                availableBooks.add(book);
            }
        }
        return availableBooks;
    }

    public List<Book> getAllBooks() {
        return new ArrayList<>(books);
    }

    public List<Book> searchBooks(String query) {
        List<Book> matches = new ArrayList<>();
        if (query == null || query.trim().isEmpty()) {
            return matches;
        }

        String normalizedQuery = query.trim().toLowerCase();
        for (Book book : books) {
            if (book.getTitle().toLowerCase().contains(normalizedQuery)
                    || book.getAuthor().toLowerCase().contains(normalizedQuery)) {
                matches.add(book);
            }
        }
        return matches;
    }

    public void removeBook(int id) throws BookNotFoundException, BookNotAvailableException {
        Book book = findBookById(id);
        if (book.getIssuedCopies() > 0) {
            throw new BookNotAvailableException("Cannot remove a book while copies are issued.");
        }
        lastDeletedBook = book;
        books.remove(book);
        fileStorage.saveBooks(books);
    }

    public IssueRecord issueBook(int bookId, String borrowerUsername)
            throws BookNotFoundException, BookNotAvailableException {
        if (borrowerUsername == null || borrowerUsername.trim().isEmpty()) {
            throw new IllegalArgumentException("Borrower username is required.");
        }

        Book book = findBookById(bookId);
        book.issueCopy();
        LocalDate issueDate = LocalDate.now();
        IssueRecord issue = new IssueRecord(nextIssueId(), bookId, borrowerUsername.trim(),
                issueDate, issueDate.plusDays(LOAN_PERIOD_DAYS), null);
        issues.add(issue);
        fileStorage.saveBooks(books);
        fileStorage.saveIssues(issues);
        return issue;
    }

    public void returnBook(int issueId, String username, boolean isAdmin)
            throws IssueNotFoundException, UnauthorizedReturnException {
        IssueRecord issue = findIssueById(issueId);
        if (issue.isReturned()) {
            throw new IllegalStateException("This book has already been returned.");
        }
        if (!isAdmin && !issue.getBorrowerUsername().equalsIgnoreCase(username)) {
            throw new UnauthorizedReturnException("You can return only books issued to your account.");
        }

        Book book;
        try {
            book = findBookById(issue.getBookId());
        } catch (BookNotFoundException e) {
            throw new IllegalStateException("The book for this issue record no longer exists.");
        }
        book.returnCopy();
        issue.markReturned(LocalDate.now());
        fileStorage.saveBooks(books);
        fileStorage.saveIssues(issues);
        notifyWaitingMembers(book.getId());
    }

    public IssueRecord renewIssue(int issueId, String username, boolean isAdmin)
            throws IssueNotFoundException, RenewalNotAllowedException {
        IssueRecord issue = findIssueById(issueId);
        if (!isAdmin && !issue.getBorrowerUsername().equalsIgnoreCase(username)) {
            throw new RenewalNotAllowedException("You can renew only books issued to your account.");
        }
        issue.renew(LOAN_PERIOD_DAYS);
        fileStorage.saveIssues(issues);
        return issue;
    }

    public Book updateBookDetails(int bookId, String title, String author) throws BookNotFoundException {
        Book book = findBookById(bookId);
        book.updateDetails(title, author);
        fileStorage.saveBooks(books);
        return book;
    }

    public Reservation reserveBook(int bookId, String username)
            throws BookNotFoundException, BookNotAvailableException, AlreadyReservedException {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Username is required to reserve a book.");
        }

        Book book = findBookById(bookId);
        if (book.isAvailable()) {
            throw new BookNotAvailableException("This book is available — issue it directly instead of reserving.");
        }
        if (hasActiveIssueForBook(bookId, username)) {
            throw new AlreadyReservedException("You already have an active loan for this book.");
        }
        if (hasActiveReservationForBook(bookId, username)) {
            throw new AlreadyReservedException("You already have an active reservation for this book.");
        }

        Reservation reservation = new Reservation(nextReservationId(), bookId, username.trim(), LocalDate.now());
        reservations.add(reservation);
        fileStorage.saveReservations(reservations);
        return reservation;
    }

    public void cancelReservation(int reservationId, String username, boolean isAdmin)
            throws ReservationNotFoundException {
        Reservation reservation = findReservationById(reservationId);
        if (!isAdmin && !reservation.getUsername().equalsIgnoreCase(username)) {
            throw new ReservationNotFoundException("You can cancel only your own reservations.");
        }
        reservations.remove(reservation);
        fileStorage.saveReservations(reservations);
    }

    public List<Reservation> getMyReservations(String username) {
        List<Reservation> myReservations = new ArrayList<>();
        for (Reservation reservation : reservations) {
            if (reservation.getUsername().equalsIgnoreCase(username)) {
                myReservations.add(reservation);
            }
        }
        return myReservations;
    }

    public List<Reservation> getReservationsForBook(int bookId) {
        List<Reservation> bookReservations = new ArrayList<>();
        for (Reservation reservation : reservations) {
            if (reservation.getBookId() == bookId) {
                bookReservations.add(reservation);
            }
        }
        return bookReservations;
    }

    public LibraryStatistics getStatistics(List<User> users) {
        int totalCopies = 0;
        int availableCopies = 0;
        for (Book book : books) {
            totalCopies += book.getTotalCopies();
            availableCopies += book.getAvailableCopies();
        }

        int activeIssues = 0;
        int overdueIssues = 0;
        for (IssueRecord issue : issues) {
            if (!issue.isReturned()) {
                activeIssues++;
                if (issue.isOverdue()) {
                    overdueIssues++;
                }
            }
        }

        int adminUsers = 0;
        int memberUsers = 0;
        for (User user : users) {
            if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                adminUsers++;
            } else {
                memberUsers++;
            }
        }

        return new LibraryStatistics(books.size(), totalCopies, availableCopies,
                activeIssues, overdueIssues, reservations.size(),
                users.size(), adminUsers, memberUsers);
    }

    public List<IssueRecord> getMyActiveIssues(String username) {
        List<IssueRecord> myIssues = new ArrayList<>();
        for (IssueRecord issue : issues) {
            if (!issue.isReturned() && issue.getBorrowerUsername().equalsIgnoreCase(username)) {
                myIssues.add(issue);
            }
        }
        return myIssues;
    }

    public List<IssueRecord> getAllActiveIssues() {
        List<IssueRecord> activeIssues = new ArrayList<>();
        for (IssueRecord issue : issues) {
            if (!issue.isReturned()) {
                activeIssues.add(issue);
            }
        }
        return activeIssues;
    }

    public List<IssueRecord> getOverdueIssues() {
        List<IssueRecord> overdueIssues = new ArrayList<>();
        for (IssueRecord issue : issues) {
            if (issue.isOverdue()) {
                overdueIssues.add(issue);
            }
        }
        return overdueIssues;
    }

    public List<IssueRecord> getMyOverdueIssues(String username) {
        List<IssueRecord> overdueIssues = new ArrayList<>();
        for (IssueRecord issue : issues) {
            if (issue.isOverdue() && issue.getBorrowerUsername().equalsIgnoreCase(username)) {
                overdueIssues.add(issue);
            }
        }
        return overdueIssues;
    }

    public void updateQuantity(int bookId, int newQuantity) throws BookNotFoundException {
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative.");
        }
        Book book = findBookById(bookId);
        book.setTotalCopies(newQuantity);
        fileStorage.saveBooks(books);
    }

    private Book findBookById(int id) throws BookNotFoundException {
        for (Book book : books) {
            if (book.getId() == id) {
                return book;
            }
        }
        throw new BookNotFoundException("No book found with ID " + id + ".");
    }

    private int nextBookId() {
        int highestId = 0;
        for (Book book : books) {
            if (book.getId() > highestId) {
                highestId = book.getId();
            }
        }
        return highestId + 1;
    }

    private IssueRecord findIssueById(int issueId) throws IssueNotFoundException {
        for (IssueRecord issue : issues) {
            if (issue.getId() == issueId) {
                return issue;
            }
        }
        throw new IssueNotFoundException("No issue record found with ID " + issueId + ".");
    }

    private int nextIssueId() {
        int highestId = 0;
        for (IssueRecord issue : issues) {
            if (issue.getId() > highestId) {
                highestId = issue.getId();
            }
        }
        return highestId + 1;
    }

    private void validateBookData(String title, String author, int quantity) throws InvalidBookDataException {
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidBookDataException("Title cannot be empty.");
        }
        if (author == null || author.trim().isEmpty()) {
            throw new InvalidBookDataException("Author cannot be empty.");
        }
        if (title.contains(",") || author.contains(",")) {
            throw new InvalidBookDataException("Title and author cannot contain commas.");
        }
        if (quantity < 1) {
            throw new InvalidBookDataException("Quantity must be at least 1.");
        }
    }

    public boolean undoDelete(){
        if (lastDeletedBook == null){
            return false;
        }
        books.add(lastDeletedBook);
        fileStorage.saveBooks(books);
        lastDeletedBook = null;
        return true;
    }

    private void notifyWaitingMembers(int bookId) {
        List<Reservation> waiting = getReservationsForBook(bookId);
        if (waiting.isEmpty()) {
            return;
        }
        System.out.println("Notice: the following member(s) have reserved this book:");
        for (Reservation reservation : waiting) {
            System.out.println("  - " + reservation.getUsername()
                    + " (Reservation ID: " + reservation.getId() + ")");
        }
    }

    private boolean hasActiveIssueForBook(int bookId, String username) {
        for (IssueRecord issue : issues) {
            if (!issue.isReturned() && issue.getBookId() == bookId
                    && issue.getBorrowerUsername().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasActiveReservationForBook(int bookId, String username) {
        for (Reservation reservation : reservations) {
            if (reservation.getBookId() == bookId
                    && reservation.getUsername().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    private Reservation findReservationById(int reservationId) throws ReservationNotFoundException {
        for (Reservation reservation : reservations) {
            if (reservation.getId() == reservationId) {
                return reservation;
            }
        }
        throw new ReservationNotFoundException("No reservation found with ID " + reservationId + ".");
    }

    private int nextReservationId() {
        int highestId = 0;
        for (Reservation reservation : reservations) {
            if (reservation.getId() > highestId) {
                highestId = reservation.getId();
            }
        }
        return highestId + 1;
    }
}
