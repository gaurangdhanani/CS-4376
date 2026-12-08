package library;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * «controller» Library: receives the system operations from the SSDs and
 * delegates to the domain objects that own the data (GRASP Controller).
 */
public class Library {
    private final Map<Integer, Member> members = new TreeMap<>();
    private final Map<Integer, Item> items = new TreeMap<>();

    public void addMember(Member m) { members.put(m.getMemberId(), m); }
    public void addItem(Item i) { items.put(i.getItemId(), i); }

    // ---------- UC1: Search Library Catalog ----------
    /** type is "title", "author" or "category". Contract: matching items returned; no state changes. */
    public List<Item> searchCatalog(String type, String term) {
        if (term == null || term.isBlank()) throw new LibraryException("Search term is required.");
        String t = term.toLowerCase();
        List<Item> result = new ArrayList<>();
        for (Item i : items.values()) {
            String field = switch (type == null ? "" : type.toLowerCase()) {
                case "title" -> i.getTitle();
                case "author" -> i.getCreator();
                case "category" -> i.getCategory();
                default -> throw new LibraryException("Search type must be title, author or category.");
            };
            if (field.toLowerCase().contains(t)) result.add(i);
        }
        return result;
    }

    // ---------- UC2: Check Out Item ----------
    /**
     * Pre: valid member; copy available or on hold for this member; fewer than 5 loans.
     * Post: Checkout created, due date assigned, copy CHECKED_OUT, hold fulfilled if applicable.
     * @return the due date
     */
    public LocalDate checkOutItem(int memberId, int copyId) {
        Member m = findMember(memberId);
        Copy cp = findCopy(copyId);
        Item it = findItemOf(cp);

        if (!m.canBorrow())
            throw new LibraryException(m.getName() + " already has " + Member.MAX_LOANS + " active loans.");

        boolean avail = cp.isAvailable();
        Reservation r = null;
        if (!avail) {
            // opt [copy is On Hold for this member]: copies of one item are interchangeable,
            // so any ON_HOLD copy can go to any member with a READY reservation for the item.
            if (cp.getStatus() == CopyStatus.ON_HOLD) r = readyReservationOf(m, it);
            if (r == null) throw new LibraryException(cp + " is not available to " + m.getName() + ".");
        }
        if (m.hasOverdue()) System.out.println("  WARNING: " + m.getName() + " has an overdue loan.");

        if (r != null) {
            r.markFulfilled();
            it.removeReservation(r);
            m.removeReservation(r);
        }
        Checkout c = new Checkout(m, cp); // constructor calls calcDueDate()
        cp.markCheckedOut();
        m.addCheckout(c);
        return c.getDueDate();
    }

    // ---------- UC3: Return Item (needed to put a copy on hold for UC5) ----------
    /**
     * Pre: copy has an active checkout.
     * Post: return recorded; copy ON_HOLD for next reservation or AVAILABLE; overdue / ready notification.
     */
    public void returnItem(int copyId) {
        Checkout c = findActiveCheckout(copyId);
        Member m = c.getBorrower();
        Copy cp = c.getCopy();
        c.close();
        int days = c.daysLate();
        if (days > 0) notifyOverdue(m, days);
        m.removeCheckout(c);

        Item it = findItemOf(cp);
        Reservation r = it.getNextReservation();
        if (r != null) {
            cp.markOnHold();
            r.markReady();
            notifyReady(r);
        } else {
            cp.markAvailable();
        }
    }

    // ---------- UC4: Reserve Item ----------
    /**
     * Pre: no available copy; no duplicate reservation or current loan of the item.
     * Post: PENDING reservation created and queued.
     * @return the member's queue position
     */
    public int reserveItem(int memberId, int itemId) {
        Member m = findMember(memberId);
        Item it = findItem(itemId);

        boolean avail = it.hasAvailableCopy();
        if (avail) throw new LibraryException("\"" + it.getTitle() + "\" has an available copy; check it out instead.");
        boolean ok = m.canReserve(it);
        if (!ok) throw new LibraryException(m.getName() + " already reserves or borrows \"" + it.getTitle() + "\".");

        Reservation r = new Reservation(m, it);
        it.addReservation(r);
        m.addReservation(r);
        return it.positionOf(r);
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

        boolean wasReady = r.getStatus() == ReservationStatus.READY;
        Item it = r.getItem();
        r.cancel();
        it.removeReservation(r);
        m.removeReservation(r);

        if (wasReady) {
            Copy held = it.getCopies().stream().filter(c -> c.getStatus() == CopyStatus.ON_HOLD).findFirst().orElseThrow();
            Reservation next = it.getNextReservation();
            if (next != null) {
                next.markReady();
                notifyReady(next);
            } else {
                held.markAvailable();
            }
        }
    }

    // ---------- private helpers (DCD: notifyOverdue, notifyReady) ----------
    // shortcut: notifications print to the console; swap in a Notification Service if one is built.
    private void notifyOverdue(Member m, int days) {
        System.out.println("  NOTICE to " + m.getName() + ": item returned " + days + " day(s) late.");
    }

    private void notifyReady(Reservation r) {
        System.out.println("  NOTICE to " + r.getMember().getName() + ": \"" + r.getItem().getTitle() + "\" is ready for pickup.");
    }

    private Checkout findActiveCheckout(int copyId) {
        for (Member m : members.values())
            for (Checkout c : m.getCheckouts())
                if (c.isActive() && c.getCopy().getCopyId() == copyId) return c;
        throw new LibraryException("Copy " + copyId + " has no active checkout.");
    }

    private Item findItemOf(Copy cp) {
        return items.values().stream().filter(i -> i.hasCopy(cp)).findFirst()
                .orElseThrow(() -> new LibraryException(cp + " belongs to no item."));
    }

    private Reservation readyReservationOf(Member m, Item it) {
        return it.getQueue().stream()
                .filter(r -> r.getMember() == m && r.getStatus() == ReservationStatus.READY)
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
