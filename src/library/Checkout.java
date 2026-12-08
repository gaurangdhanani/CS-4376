package library;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** A loan of one Copy to one Member. Information Expert for loan dates. */
public class Checkout {
    // The report leaves the loan period open; 14 days is our assumption.
    public static final int LOAN_DAYS = 14;

    private final Copy copy;
    private final LocalDate checkoutDate;
    private LocalDate dueDate;
    private LocalDate returnDate;
    private int renewalCount;

    public Checkout(Copy copy, LocalDate checkoutDate) {
        this.copy = copy;
        this.checkoutDate = checkoutDate;
        this.dueDate = calcDueDate();
    }

    public LocalDate calcDueDate() { return checkoutDate.plusDays(LOAN_DAYS); }

    /** Records the return date; the loan is no longer active. */
    public void close() { returnDate = LocalDate.now(); }

    public boolean isActive() { return returnDate == null; }

    public boolean isOverdue(LocalDate today) { return isActive() && today.isAfter(dueDate); }

    public long daysLate(LocalDate today) {
        return isOverdue(today) ? ChronoUnit.DAYS.between(dueDate, today) : 0;
    }

    public Copy getCopy() { return copy; }
    public LocalDate getCheckoutDate() { return checkoutDate; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public int getRenewalCount() { return renewalCount; }

    @Override
    public String toString() {
        return "Checkout of \"" + copy.getItem().getTitle() + "\" " + copy + " due " + dueDate;
    }
}
