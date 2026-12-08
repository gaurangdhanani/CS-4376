package library;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * GRASP Controller: receives the system operations from the SSDs and
 * delegates to the domain objects that own the data.
 */
public class Library {
    private final Map<Integer, Member> members = new TreeMap<>();
    private final Map<Integer, Item> items = new TreeMap<>();
    private int nextReservationId = 1;

    public void addMember(Member m) { members.put(m.getMemberId(), m); }
    public void addItem(Item i) { items.put(i.getItemId(), i); }

    // ---------- UC1: Search Library Catalog ----------
    /** Contract: matching items returned; no state changes. */
    public List<Item> searchCatalog(SearchType type, String term) {
        if (term == null || term.isBlank()) throw new LibraryException("Search term is required.");
        String t = term.toLowerCase();
        List<Item> result = new ArrayList<>();
        for (Item i : items.values()) {
            String field = switch (type) {
                case TITLE -> i.getTitle();
                case AUTHOR -> i.getCreator();
                case CATEGORY -> i.getCategory();
            };
            if (field.toLowerCase().contains(t)) result.add(i);
        }
        return result;
    }

    // ---------- UC2: Check Out Item ----------
    /**
     * Pre: valid member; copy available or held for this member; fewer than 5 loans.
     * Post: Checkout created, due date assigned, copy CHECKED_OUT, hold fulfilled if applicable.
     */
    public Checkout checkOutItem(int memberId, int copyId) {
        Member m = findMember(memberId);
        Copy copy = findCopy(copyId);

        if (!m.canBorrow())
            throw new LibraryException(m.getName() + " already has " + Member.MAX_LOANS + " active loans.");

        Reservation hold = null;
        if (!copy.isAvailable()) {
            hold = holdFor(m, copy);
            if (hold == null) throw new LibraryException(copy + " is not available to " + m.getName() + ".");
        }
        if (m.hasOverdue(LocalDate.now()))
            System.out.println("  WARNING: " + m.getName() + " has an overdue loan.");

        if (hold != null) {
            hold.markFulfilled();
            copy.getItem().removeReservation(hold);
        }
        Checkout c = new Checkout(copy, LocalDate.now()); // constructor calls calcDueDate()
        copy.markCheckedOut();
        m.addCheckout(c);
        return c;
    }

    // ---------- UC4: Reserve Item ----------
    /**
     * Pre: no available copy; no duplicate reservation or current loan of the item.
     * Post: PENDING reservation created and queued; returns it (queue position via Item.positionOf).
     */
    public Reservation reserveItem(int memberId, int itemId) {
        Member m = findMember(memberId);
        Item item = findItem(itemId);

        if (item.hasAvailableCopy())
            throw new LibraryException("\"" + item.getTitle() + "\" has an available copy; check it out instead.");
        if (!m.canReserve(item))
            throw new LibraryException(m.getName() + " already reserves or borrows \"" + item.getTitle() + "\".");

        Reservation r = new Reservation(nextReservationId++, m, item);
        item.addReservation(r);
        m.addReservation(r);
        return r;
    }

    // ---------- UC5: Cancel Reservation ----------
    /**
     * Pre: member owns a PENDING or READY reservation.
     * Post: reservation CANCELLED and removed; a held copy goes to the next in queue or becomes AVAILABLE.
     */
    public void cancelReservation(int memberId, int reservationId) {
        Member m = findMember(memberId);
        Reservation r = m.getReservations().stream()
                .filter(x -> x.getReservationId() == reservationId)
                .findFirst()
                .orElseThrow(() -> new LibraryException(m.getName() + " has no reservation #" + reservationId + "."));
        if (r.getStatus() != ReservationStatus.PENDING && r.getStatus() != ReservationStatus.READY)
            throw new LibraryException("Reservation #" + reservationId + " is " + r.getStatus() + "; cannot cancel.");

        Copy held = r.getHeldCopy();
        Item item = r.getItem();
        r.cancel();
        item.removeReservation(r);
        m.removeReservation(r);

        if (held != null) {
            Reservation next = item.getNextReservation();
            if (next != null) next.markReady(held);
            else held.markAvailable();
        }
    }

    // ---------- helpers ----------
    private Reservation holdFor(Member m, Copy copy) {
        return copy.getItem().getQueue().stream()
                .filter(r -> r.getStatus() == ReservationStatus.READY && r.getHeldCopy() == copy && r.getMember() == m)
                .findFirst().orElse(null);
    }

    public Member findMember(int memberId) {
        Member m = members.get(memberId);
        if (m == null) throw new LibraryException("No member with ID " + memberId + ".");
        return m;
    }

    public Item findItem(int itemId) {
        Item i = items.get(itemId);
        if (i == null) throw new LibraryException("No item with ID " + itemId + ".");
        return i;
    }

    public Copy findCopy(int copyId) {
        for (Item i : items.values())
            for (Copy c : i.getCopies())
                if (c.getCopyId() == copyId) return c;
        throw new LibraryException("No copy with ID " + copyId + ".");
    }
}
