package library;

import java.time.LocalDate;
import java.util.List;

/** Demo from the slides: UC1 search, UC2 checkout, UC4 reserve, UC5 cancel. Exits non-zero if a check fails. */
public class Main {
    public static void main(String[] args) {
        Library lib = new Library();
        Member alice = new Member(1001, "Alice (Member A)");
        Member bob = new Member(1002, "Bob (Member B)");
        Member cara = new Member(1003, "Cara");
        Member dan = new Member(1004, "Dan");
        lib.addMember(alice);
        lib.addMember(bob);
        lib.addMember(cara);
        lib.addMember(dan);

        Item ood = new Item(1, "Applying UML and Patterns", "Craig Larman", "Software Engineering");
        ood.addCopy(501);
        Item gof = new Item(2, "Design Patterns", "Gamma et al.", "Software Engineering");
        gof.addCopy(601);
        gof.addCopy(602);
        Item dune = new Item(3, "Dune", "Frank Herbert", "Fiction");
        dune.addCopy(701);
        Item clean = new Item(4, "Clean Code", "Robert Martin", "Software Engineering");
        clean.addCopy(801);
        clean.addCopy(802);
        clean.addCopy(803);
        lib.addItem(ood);
        lib.addItem(gof);
        lib.addItem(dune);
        lib.addItem(clean);

        // UC1
        section("UC1 Search Library Catalog");
        List<Item> found = lib.searchCatalog("title", "uml");
        found.forEach(i -> System.out.println("  " + i + " copies=" + i.getCopies()));
        check(found.size() == 1 && found.get(0) == ood, "title search finds one item");
        check(lib.searchCatalog("author", "herbert").size() == 1, "author search");
        check(lib.searchCatalog("category", "software").size() == 3, "category search");
        check(lib.searchCatalog("title", "nothing").isEmpty(), "no match returns empty list");

        // UC2
        section("UC2 Check Out Item");
        LocalDate due = lib.checkOutItem(alice.getMemberId(), 501);
        System.out.println("  " + alice.getName() + " borrowed copy 501, due " + due);
        check(lib.findCopy(501).getStatus() == CopyStatus.CHECKED_OUT, "copy is CHECKED_OUT");
        check(due.equals(LocalDate.now().plusDays(Checkout.LOAN_DAYS)), "due date assigned");
        check(!ood.hasAvailableCopy(), "no copies of the item left");
        expectFail(() -> lib.checkOutItem(bob.getMemberId(), 501), "double checkout rejected (NFR5)");
        for (int copyId : new int[] {601, 602, 701, 801, 802}) lib.checkOutItem(cara.getMemberId(), copyId);
        expectFail(() -> lib.checkOutItem(cara.getMemberId(), 803), "sixth loan rejected (FR11)");

        // UC4
        section("UC4 Reserve Item");
        int pos = lib.reserveItem(bob.getMemberId(), ood.getItemId());
        Reservation r = bob.getReservations().get(0);
        System.out.println("  " + r + ", queue position " + pos);
        check(r.getStatus() == ReservationStatus.PENDING && pos == 1, "pending, position 1");
        expectFail(() -> lib.reserveItem(bob.getMemberId(), ood.getItemId()), "duplicate reservation rejected");
        expectFail(() -> lib.reserveItem(alice.getMemberId(), ood.getItemId()), "member with the loan cannot reserve");
        expectFail(() -> lib.reserveItem(bob.getMemberId(), clean.getItemId()), "available item cannot be reserved");
        System.out.println("  " + ood);

        // UC5
        section("UC5 Cancel Reservation");
        lib.cancelReservation(bob.getMemberId(), r.getReservationId());
        System.out.println("  " + r + ", queue now " + ood.getQueue().size());
        check(r.getStatus() == ReservationStatus.CANCELLED, "status CANCELLED");
        check(ood.getQueue().isEmpty() && bob.getReservations().isEmpty(), "removed from queue and member");
        expectFail(() -> lib.cancelReservation(bob.getMemberId(), r.getReservationId()), "cancel twice rejected");

        // UC5 alternate path: cancelling a READY hold passes the copy to the next member in queue.
        section("UC5 Cancel READY reservation (held copy reassigned)");
        lib.reserveItem(bob.getMemberId(), ood.getItemId());
        lib.reserveItem(dan.getMemberId(), ood.getItemId());
        Reservation rb = bob.getReservations().get(0);
        Reservation rd = dan.getReservations().get(0);
        lib.returnItem(501); // UC3: Alice returns; copy goes on hold for Bob
        System.out.println("  before: " + rb + ", " + rd + ", " + lib.findCopy(501));
        check(rb.getStatus() == ReservationStatus.READY && lib.findCopy(501).getStatus() == CopyStatus.ON_HOLD,
                "return put the copy on hold for Bob");
        check(alice.getCheckouts().isEmpty(), "Alice's loan is closed");
        lib.cancelReservation(bob.getMemberId(), rb.getReservationId());
        System.out.println("  after:  " + rd + ", " + lib.findCopy(501));
        check(rd.getStatus() == ReservationStatus.READY && ood.positionOf(rd) == 1, "Dan now holds the copy at position 1");
        expectFail(() -> lib.checkOutItem(alice.getMemberId(), 501), "held copy refused to someone else");
        lib.checkOutItem(dan.getMemberId(), 501);
        check(rd.getStatus() == ReservationStatus.FULFILLED && lib.findCopy(501).getStatus() == CopyStatus.CHECKED_OUT,
                "Dan checked out the held copy; reservation fulfilled");

        System.out.println("\nAll checks passed.");
    }

    private static void section(String name) { System.out.println("\n=== " + name + " ==="); }

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "  [ok] " : "  [FAIL] ") + what);
        if (!ok) System.exit(1);
    }

    private static void expectFail(Runnable op, String what) {
        try {
            op.run();
            check(false, what);
        } catch (LibraryException e) {
            check(true, what + " -> \"" + e.getMessage() + "\"");
        }
    }
}
