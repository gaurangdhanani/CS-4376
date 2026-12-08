package library;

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

    public boolean canBorrow() { return checkouts.size() < MAX_LOANS; }

    /** No active reservation for the item and no current loan of one of its copies. */
    public boolean canReserve(Item it) {
        boolean alreadyReserved = reservations.stream().anyMatch(r -> r.getItem() == it
                && (r.getStatus() == ReservationStatus.PENDING || r.getStatus() == ReservationStatus.READY));
        boolean alreadyBorrowing = checkouts.stream().anyMatch(c -> it.hasCopy(c.getCopy()));
        return !alreadyReserved && !alreadyBorrowing;
    }

    public boolean hasOverdue() { return checkouts.stream().anyMatch(Checkout::isOverdue); }

    public void addCheckout(Checkout c) { checkouts.add(c); }
    public void removeCheckout(Checkout c) { checkouts.remove(c); }
    public void addReservation(Reservation r) { reservations.add(r); }
    public void removeReservation(Reservation r) { reservations.remove(r); }

    public int getMemberId() { return memberId; }
    public String getName() { return name; }
    /** Active loans only: returnItem removes a closed Checkout. */
    public List<Checkout> getCheckouts() { return checkouts; }
    public List<Reservation> getReservations() { return reservations; }

    @Override
    public String toString() { return "Member#" + memberId + " " + name; }
}
