import java.util.List;
import java.util.Scanner;

/**
 * Entry point for the Library Book Tracker CLI.
 */
public class Main {
    private static Scanner scanner = new Scanner(System.in);
    private static FileStorage fileStorage = new FileStorage();
    private static AuthService authService = new AuthService(fileStorage);
    private static Library library = new Library(fileStorage);

    public static void main(String[] args) {
        System.out.println("===== Library Book Tracker =====");
        if (authService.getAllUsers().isEmpty()) {
            System.out.println("First run: no accounts found. Choose Register (option 2) to create one.");
        }

        boolean running = true;
        while (running) {
            if (!authService.isLoggedIn()) {
                running = showEntryMenu();
            } else {
                showLoggedInMenu();
            }
        }

        System.out.println("Goodbye!");
        scanner.close();
    }

    /**
     * Shows the entry screen (Login / Register / Exit).
     * Returns false if the user chose to exit the program.
     */
    private static boolean showEntryMenu() {
        System.out.println("\n1. Login\n2. Register\n3. Exit");
        System.out.print("Enter choice: ");

        int choice;
        try {
            choice = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return true;
        }

        switch (choice) {
            case 1:
                handleLogin();
                return true;
            case 2:
                handleRegister();
                return true;
            case 3:
                return false;
            default:
                System.out.println("Invalid choice, try again.");
                return true;
        }
    }

    private static void showLoggedInMenu() {
        System.out.println("\n===== Welcome, " + authService.getCurrentUser().getUsername()
                + " (" + authService.getCurrentUser().getRole() + ") =====");
        System.out.println("1. Add Book [ADMIN only]\n2. View Available Books"
                + "\n3. View All Books\n4. Search Books\n5. Issue Book"
                + "\n6. Return Book\n7. View My Issued Books"
                + "\n8. View Overdue Books"
                + "\n9. View All Issued Books [ADMIN only]"
                + "\n10. Update Book Quantity [ADMIN only]"
                + "\n11. Remove Book [ADMIN only]\n12. View My Profile"
                + "\n13. View All Users [ADMIN only]"
                + "\n14. Undo Last Deleted Book [ADMIN only]"
                + "\n15. Renew Loan"
                + "\n16. Edit Book Details [ADMIN only]"
                + "\n17. Reserve Book"
                + "\n18. View My Reservations"
                + "\n19. Cancel Reservation"
                + "\n20. Library Statistics [ADMIN only]"
                + "\n21. Change Password"
                + "\n22. Logout\n23. Exit");
        System.out.print("Enter choice: ");

        int choice;
        try {
            choice = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid number.");
            return;
        }

        switch (choice) {
            case 1:
                handleAddBook();
                break;
            case 2:
                displayBooks(library.getAvailableBooks(), "No books are currently available.");
                break;
            case 3:
                displayBooks(library.getAllBooks(), "The catalogue is empty.");
                break;
            case 4:
                handleSearchBooks();
                break;
            case 5:
                handleIssueBook();
                break;
            case 6:
                handleReturnBook();
                break;
            case 7:
                displayIssues(library.getMyActiveIssues(authService.getCurrentUser().getUsername()),
                        "You have no books currently issued.");
                break;
            case 8:
                handleViewOverdueBooks();
                break;
            case 9:
                handleViewAllIssuedBooks();
                break;
            case 10:
                handleUpdateQuantity();
                break;
            case 11:
                handleRemoveBook();
                break;
            case 12:
                System.out.println(authService.getCurrentUser());
                break;
            case 13:
                handleViewAllUsers();
                break;
            case 14:
                handleUndoDelete();
                break;
            case 15:
                handleRenewLoan();
                break;
            case 16:
                handleEditBookDetails();
                break;
            case 17:
                handleReserveBook();
                break;
            case 18:
                handleViewMyReservations();
                break;
            case 19:
                handleCancelReservation();
                break;
            case 20:
                handleLibraryStatistics();
                break;
            case 21:
                handleChangePassword();
                break;
            case 22:
                authService.logout();
                System.out.println("Logged out successfully.");
                break;
            case 23:
                System.out.println("Goodbye!");
                scanner.close();
                System.exit(0);
                break;
            default:
                System.out.println("Invalid choice, try again.");
        }
    }

    private static void handleAddBook() {
        if (!requireAdmin()) {
            return;
        }

        System.out.print("Book title: ");
        String title = scanner.nextLine();
        System.out.print("Book author: ");
        String author = scanner.nextLine();
        System.out.print("Number of copies: ");

        int quantity;
        try {
            quantity = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid whole-number quantity.");
            return;
        }

        try {
            Book book = library.addBook(title, author, quantity);
            System.out.println("Book added successfully: " + book);
        } catch (InvalidBookDataException e) {
            System.out.println("Could not add book: " + e.getMessage());
        }
    }

    private static void handleSearchBooks() {
        System.out.print("Search by title or author: ");
        String query = scanner.nextLine();
        displayBooks(library.searchBooks(query), "No matching books found.");
    }

    private static void handleRemoveBook() {
        if (!requireAdmin()) {
            return;
        }

        System.out.print("Book ID to remove: ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            library.removeBook(id);
            System.out.println("Book removed successfully.");
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid book ID.");
        } catch (BookNotFoundException | BookNotAvailableException e) {
            System.out.println("Could not remove book: " + e.getMessage());
        }
    }

    private static void handleIssueBook() {
        System.out.print("Book ID to issue: ");
        try {
            int bookId = Integer.parseInt(scanner.nextLine().trim());
            IssueRecord issue = library.issueBook(bookId, authService.getCurrentUser().getUsername());
            System.out.println("Book issued successfully. Issue ID: " + issue.getId()
                    + " | Due date: " + issue.getDueDate());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid book ID.");
        } catch (BookNotFoundException | BookNotAvailableException e) {
            System.out.println("Could not issue book: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("Could not issue book: " + e.getMessage());
        }
    }

    private static void handleReturnBook() {
        System.out.print("Issue ID to return: ");
        try {
            int issueId = Integer.parseInt(scanner.nextLine().trim());
            library.returnBook(issueId, authService.getCurrentUser().getUsername(), authService.isAdmin());
            System.out.println("Book returned successfully.");
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid issue ID.");
        } catch (IssueNotFoundException | UnauthorizedReturnException e) {
            System.out.println("Could not return book: " + e.getMessage());
        } catch (IllegalStateException e) {
            System.out.println("Could not return book: " + e.getMessage());
        }
    }

    private static void handleViewOverdueBooks() {
        List<IssueRecord> overdue;
        if (authService.isAdmin()) {
            overdue = library.getOverdueIssues();
            displayIssues(overdue, "No overdue books in the library.");
        } else {
            overdue = library.getMyOverdueIssues(authService.getCurrentUser().getUsername());
            displayIssues(overdue, "You have no overdue books.");
        }
    }

    private static void handleViewAllIssuedBooks() {
        if (!requireAdmin()) {
            return;
        }
        displayIssues(library.getAllActiveIssues(), "No books are currently issued.");
    }

    private static void handleUpdateQuantity() {
        if (!requireAdmin()) {
            return;
        }

        System.out.print("Book ID: ");
        try {
            int bookId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("New total quantity: ");
            int quantity = Integer.parseInt(scanner.nextLine().trim());
            library.updateQuantity(bookId, quantity);
            System.out.println("Book quantity updated successfully.");
        } catch (NumberFormatException e) {
            System.out.println("Please enter valid whole-number values.");
        } catch (BookNotFoundException | IllegalArgumentException e) {
            System.out.println("Could not update quantity: " + e.getMessage());
        }
    }

    private static void handleUndoDelete() {
        if (!requireAdmin()) {
            return;
        }
        if (library.undoDelete()) {
            System.out.println("Last deleted book restored successfully.");
        } else {
            System.out.println("No deleted book available to restore.");
        }
    }

    private static void handleViewAllUsers() {
        if (!requireAdmin()) {
            return;
        }
        for (User user : authService.getAllUsers()) {
            System.out.println(user);
        }
    }

    private static void handleRenewLoan() {
        System.out.print("Issue ID to renew: ");
        try {
            int issueId = Integer.parseInt(scanner.nextLine().trim());
            IssueRecord renewed = library.renewIssue(issueId,
                    authService.getCurrentUser().getUsername(), authService.isAdmin());
            System.out.println("Loan renewed successfully. New due date: " + renewed.getDueDate());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid issue ID.");
        } catch (IssueNotFoundException | RenewalNotAllowedException e) {
            System.out.println("Could not renew loan: " + e.getMessage());
        }
    }

    private static void handleEditBookDetails() {
        if (!requireAdmin()) {
            return;
        }

        System.out.print("Book ID: ");
        try {
            int bookId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("New title: ");
            String title = scanner.nextLine();
            System.out.print("New author: ");
            String author = scanner.nextLine();
            Book book = library.updateBookDetails(bookId, title, author);
            System.out.println("Book updated successfully: " + book);
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid book ID.");
        } catch (BookNotFoundException | IllegalArgumentException e) {
            System.out.println("Could not update book: " + e.getMessage());
        }
    }

    private static void handleReserveBook() {
        System.out.print("Book ID to reserve: ");
        try {
            int bookId = Integer.parseInt(scanner.nextLine().trim());
            Reservation reservation = library.reserveBook(bookId, authService.getCurrentUser().getUsername());
            System.out.println("Book reserved successfully. Reservation ID: " + reservation.getId());
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid book ID.");
        } catch (BookNotFoundException | BookNotAvailableException | AlreadyReservedException e) {
            System.out.println("Could not reserve book: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("Could not reserve book: " + e.getMessage());
        }
    }

    private static void handleViewMyReservations() {
        List<Reservation> myReservations = library.getMyReservations(authService.getCurrentUser().getUsername());
        if (myReservations.isEmpty()) {
            System.out.println("You have no active reservations.");
            return;
        }
        for (Reservation reservation : myReservations) {
            System.out.println(reservation);
        }
    }

    private static void handleCancelReservation() {
        System.out.print("Reservation ID to cancel: ");
        try {
            int reservationId = Integer.parseInt(scanner.nextLine().trim());
            library.cancelReservation(reservationId, authService.getCurrentUser().getUsername(), authService.isAdmin());
            System.out.println("Reservation cancelled successfully.");
        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid reservation ID.");
        } catch (ReservationNotFoundException e) {
            System.out.println("Could not cancel reservation: " + e.getMessage());
        }
    }

    private static void handleLibraryStatistics() {
        if (!requireAdmin()) {
            return;
        }
        System.out.println(library.getStatistics(authService.getAllUsers()));
    }

    private static void handleChangePassword() {
        System.out.print("Current password: ");
        String currentPassword = scanner.nextLine();
        System.out.print("New password: ");
        String newPassword = scanner.nextLine();

        try {
            authService.changePassword(currentPassword, newPassword);
            System.out.println("Password changed successfully.");
        } catch (InvalidCredentialsException e) {
            System.out.println("Password change failed: " + e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Password change failed: " + e.getMessage());
        }
    }

    private static boolean requireAdmin() {
        if (!authService.isAdmin()) {
            System.out.println("Access denied: admin only.");
            return false;
        }
        return true;
    }

    private static void displayBooks(List<Book> books, String emptyMessage) {
        if (books.isEmpty()) {
            System.out.println(emptyMessage);
            return;
        }
        for (Book book : books) {
            System.out.println(book);
        }
    }

    private static void displayIssues(List<IssueRecord> issues, String emptyMessage) {
        if (issues.isEmpty()) {
            System.out.println(emptyMessage);
            return;
        }
        for (IssueRecord issue : issues) {
            System.out.println(issue);
        }
    }

    private static void handleRegister() {
        System.out.print("Choose a username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Choose a password: ");
        String password = scanner.nextLine();
        System.out.print("Role (ADMIN/MEMBER): ");
        String role = scanner.nextLine().trim().toUpperCase();

        if (!role.equals("ADMIN") && !role.equals("MEMBER")) {
            System.out.println("Invalid role. Defaulting to MEMBER.");
            role = "MEMBER";
        }

        try {
            authService.register(username, password, role);
            System.out.println("Registration successful! You can now log in.");
        } catch (UserAlreadyExistsException e) {
            System.out.println("Registration failed: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    private static void handleLogin() {
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine();

        try {
            authService.login(username, password);
            System.out.println("Login successful!");
        } catch (InvalidCredentialsException e) {
            System.out.println("Login failed: " + e.getMessage());
        }
    }
}
