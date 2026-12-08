package library;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A loan of one Copy to one Member. Information Expert for loan dates. */
public class Checkout {
    // The report leaves the loan period open; 14 days is our assumption.
    public static final int LOAN_DAYS = 14;

    private final Member borrower;
    private final Copy copy;
    private final LocalDate checkoutDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private int renewalCount = 0;

    public Checkout(Member m, Copy cp) { this(m, cp, LocalDate.now()); }

    /** Lets tests start a loan in the past to exercise the overdue path. */
    Checkout(Member m, Copy cp, LocalDate checkoutDate) {
        this.borrower = m;
        this.copy = cp;
        this.checkoutDate = checkoutDate;
        calcDueDate();
    }

    private void calcDueDate() { dueDate = checkoutDate.plusDays(LOAN_DAYS); }

    public boolean isActive() { return returnDate == null; }

    public boolean isOverdue() { return isActive() && LocalDate.now().isAfter(dueDate); }

    /** Days past the due date, measured at the return date (or today if still out). */
    public int daysLate() {
        LocalDate end = isActive() ? LocalDate.now() : returnDate;
        return (int) Math.max(0, ChronoUnit.DAYS.between(dueDate, end));
    }

    public void close() { returnDate = LocalDate.now(); }

    public Member getBorrower() { return borrower; }
    public Copy getCopy() { return copy; }
    public LocalDate getCheckoutDate() { return checkoutDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public int getRenewalCount() { return renewalCount; }

    @Override
    public String toString() { return "Checkout of " + copy + " by " + borrower.getName() + " due " + dueDate; }
}
