package library;

import java.time.LocalDateTime;

/** A member's place in an Item's queue. */
public class Reservation {
    private static int nextId = 1;

    private final int reservationId;
    private final LocalDateTime dateTime;
    private final Member member;
    private final Item item;
    private ReservationStatus status = ReservationStatus.PENDING;

    public Reservation(Member m, Item it) {
        this.reservationId = nextId++;
        this.dateTime = LocalDateTime.now();
        this.member = m;
        this.item = it;
    }

    public void markReady()     { status = ReservationStatus.READY; }
    public void markFulfilled() { status = ReservationStatus.FULFILLED; }
    public void cancel()        { status = ReservationStatus.CANCELLED; }

    public int getReservationId() { return reservationId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public Member getMember() { return member; }
    public Item getItem() { return item; }
    public ReservationStatus getStatus() { return status; }

    @Override
    public String toString() {
        return "Reservation#" + reservationId + " " + member.getName() + " -> \"" + item.getTitle() + "\" [" + status + "]";
    }
}
