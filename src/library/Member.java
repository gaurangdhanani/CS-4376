package library;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** A library member. Tracks its own loans and reservations. */
public class Member {
    public static final int MAX_LOANS = 5; // FR11

    private final int memberId;
    private final String name;
    private final List<Checkout> checkouts = new ArrayList<>();
    private final List<Reservation> reservations = new ArrayList<>();

    public Member(int memberId, String name) {
        this.memberId = memberId;
        this.name = name;
    }

    public boolean canBorrow() { return activeLoanCount() < MAX_LOANS; }

    /** No duplicate active reservation and no current loan of this item. */
    public boolean canReserve(Item item) {
        boolean alreadyReserved = reservations.stream().anyMatch(r -> r.getItem() == item
                && (r.getStatus() == ReservationStatus.PENDING || r.getStatus() == ReservationStatus.READY));
        boolean alreadyBorrowing = checkouts.stream().anyMatch(c -> c.isActive() && c.getCopy().getItem() == item);
        return !alreadyReserved && !alreadyBorrowing;
    }

    public boolean hasOverdue(LocalDate today) { return checkouts.stream().anyMatch(c -> c.isOverdue(today)); }

    public void addCheckout(Checkout c) { checkouts.add(c); }
    public void removeCheckout(Checkout c) { checkouts.remove(c); }
    public void addReservation(Reservation r) { reservations.add(r); }
    public void removeReservation(Reservation r) { reservations.remove(r); }

    public long activeLoanCount() { return checkouts.stream().filter(Checkout::isActive).count(); }

    public int getMemberId() { return memberId; }
    public String getName() { return name; }
    public List<Checkout> getCheckouts() { return checkouts; }
    public List<Reservation> getReservations() { return reservations; }

    @Override
    public String toString() { return "Member#" + memberId + " " + name; }
}
