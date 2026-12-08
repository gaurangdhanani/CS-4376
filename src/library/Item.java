package library;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/** A catalog entry. Owns its copies (composition) and its ordered reservation queue. */
public class Item {
    private final int itemId;
    private final String title;
    private final String creator;
    private final String category;
    private final List<Copy> copies = new ArrayList<>();
    private final LinkedList<Reservation> queue = new LinkedList<>();

    public Item(int itemId, String title, String creator, String category) {
        this.itemId = itemId;
        this.title = title;
        this.creator = creator;
        this.category = category;
    }

    /** Composition: an Item creates and owns its copies. */
    public Copy addCopy(int copyId) {
        Copy c = new Copy(copyId);
        copies.add(c);
        return c;
    }

    public boolean hasAvailableCopy() { return copies.stream().anyMatch(Copy::isAvailable); }

    public void addReservation(Reservation r) { queue.addLast(r); }

    public void removeReservation(Reservation r) { queue.remove(r); }

    /** First reservation still waiting for a copy (PENDING), or null. */
    public Reservation getNextReservation() {
        return queue.stream().filter(r -> r.getStatus() == ReservationStatus.PENDING).findFirst().orElse(null);
    }

    /** 1-based queue position, or -1 if not queued. */
    public int positionOf(Reservation r) {
        int i = queue.indexOf(r);
        return i < 0 ? -1 : i + 1;
    }

    public boolean hasCopy(Copy c) { return copies.contains(c); }

    public long availableCount() { return copies.stream().filter(Copy::isAvailable).count(); }

    public int getItemId() { return itemId; }
    public String getTitle() { return title; }
    public String getCreator() { return creator; }
    public String getCategory() { return category; }
    public List<Copy> getCopies() { return copies; }
    public List<Reservation> getQueue() { return queue; }

    @Override
    public String toString() {
        return "Item#" + itemId + " \"" + title + "\" by " + creator + " (" + category + ") "
                + availableCount() + "/" + copies.size() + " available, queue=" + queue.size();
    }
}
