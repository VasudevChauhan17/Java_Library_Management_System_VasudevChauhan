/** Snapshot of catalogue and circulation counts for admin reporting. */
public class LibraryStatistics {
    private final int totalTitles;
    private final int totalCopies;
    private final int availableCopies;
    private final int activeIssues;
    private final int overdueIssues;
    private final int activeReservations;
    private final int totalUsers;
    private final int adminUsers;
    private final int memberUsers;

    public LibraryStatistics(int totalTitles, int totalCopies, int availableCopies,
                             int activeIssues, int overdueIssues, int activeReservations,
                             int totalUsers, int adminUsers, int memberUsers) {
        this.totalTitles = totalTitles;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.activeIssues = activeIssues;
        this.overdueIssues = overdueIssues;
        this.activeReservations = activeReservations;
        this.totalUsers = totalUsers;
        this.adminUsers = adminUsers;
        this.memberUsers = memberUsers;
    }

    @Override
    public String toString() {
        return "===== Library Statistics =====\n"
                + "Catalogue titles: " + totalTitles + "\n"
                + "Total copies: " + totalCopies + "\n"
                + "Available copies: " + availableCopies + "\n"
                + "Currently issued: " + activeIssues + "\n"
                + "Overdue loans: " + overdueIssues + "\n"
                + "Active reservations: " + activeReservations + "\n"
                + "Registered users: " + totalUsers
                + " (Admins: " + adminUsers + ", Members: " + memberUsers + ")";
    }
}
