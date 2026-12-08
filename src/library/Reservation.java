package library;

import java.time.LocalDateTime;

/** A member's place in an Item's queue. */
public class Reservation {
    private final int reservationId;
    private final LocalDateTime dateTime;
    private final Member member;
    private final Item item;
    private ReservationStatus status = ReservationStatus.PENDING;
    // Not drawn in the DCD: the copy set aside when this reservation becomes READY, so cancel can release it.
    private Copy heldCopy;

    public Reservation(int reservationId, Member member, Item item) {
        this.reservationId = reservationId;
        this.dateTime = LocalDateTime.now();
        this.member = member;
        this.item = item;
    }

    /** A returned/released copy is now held for this member. */
    public void markReady(Copy copy) {
        status = ReservationStatus.READY;
        heldCopy = copy;
        copy.markOnHold();
    }

    /** The member checked out the held copy. */
    public void markFulfilled() {
        status = ReservationStatus.FULFILLED;
        heldCopy = null;
    }

    public void cancel() { status = ReservationStatus.CANCELLED; }

    public int getReservationId() { return reservationId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public Member getMember() { return member; }
    public Item getItem() { return item; }
    public ReservationStatus getStatus() { return status; }
    public Copy getHeldCopy() { return heldCopy; }

    @Override
    public String toString() {
        return "Reservation#" + reservationId + " " + member.getName() + " -> \"" + item.getTitle() + "\" [" + status + "]";
    }
}
