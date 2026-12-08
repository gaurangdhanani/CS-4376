package library;

import java.util.List;

/** Demo from slide 14: UC1 search, UC2 checkout, UC4 reserve, UC5 cancel. Exits non-zero if a check fails. */
public class Main {
    public static void main(String[] args) {
        Library lib = new Library();
        Member alice = new Member(1001, "Alice (Member A)");
        Member bob = new Member(1002, "Bob (Member B)");
        Member cara = new Member(1003, "Cara");
        lib.addMember(alice);
        lib.addMember(bob);
        lib.addMember(cara);

        Item ood = new Item(1, "Applying UML and Patterns", "Craig Larman", "Software Engineering");
        ood.addCopy(501);
        Item gof = new Item(2, "Design Patterns", "Gamma et al.", "Software Engineering");
        gof.addCopy(601);
        gof.addCopy(602);
        Item dune = new Item(3, "Dune", "Frank Herbert", "Fiction");
        dune.addCopy(701);
        lib.addItem(ood);
        lib.addItem(gof);
        lib.addItem(dune);

        // UC1
        section("UC1 Search Library Catalog");
        List<Item> found = lib.searchCatalog(SearchType.TITLE, "uml");
        found.forEach(i -> System.out.println("  " + i + " copies=" + i.getCopies()));
        check(found.size() == 1 && found.get(0) == ood, "title search finds one item");
        check(lib.searchCatalog(SearchType.AUTHOR, "herbert").size() == 1, "author search");
        check(lib.searchCatalog(SearchType.CATEGORY, "software").size() == 2, "category search");
        check(lib.searchCatalog(SearchType.TITLE, "nothing").isEmpty(), "no match returns empty list");

        // UC2
        section("UC2 Check Out Item");
        Checkout c = lib.checkOutItem(alice.getMemberId(), 501);
        System.out.println("  " + alice.getName() + " borrowed: " + c);
        check(c.getCopy().getStatus() == CopyStatus.CHECKED_OUT, "copy is CHECKED_OUT");
        check(c.getDueDate().equals(c.getCheckoutDate().plusDays(Checkout.LOAN_DAYS)), "due date assigned");
        check(!ood.hasAvailableCopy(), "no copies of the item left");
        expectFail(() -> lib.checkOutItem(bob.getMemberId(), 501), "double checkout rejected (NFR5)");
        lib.checkOutItem(cara.getMemberId(), 601);
        lib.checkOutItem(cara.getMemberId(), 602);
        lib.checkOutItem(cara.getMemberId(), 701);
        Item extra = new Item(4, "Clean Code", "Robert Martin", "Software Engineering");
        extra.addCopy(801);
        extra.addCopy(802);
        extra.addCopy(803);
        lib.addItem(extra);
        lib.checkOutItem(cara.getMemberId(), 801);
        lib.checkOutItem(cara.getMemberId(), 802);
        expectFail(() -> lib.checkOutItem(cara.getMemberId(), 803), "sixth loan rejected (FR11)");

        // UC4
        section("UC4 Reserve Item");
        Reservation r = lib.reserveItem(bob.getMemberId(), ood.getItemId());
        System.out.println("  " + r + ", queue position " + ood.positionOf(r));
        check(r.getStatus() == ReservationStatus.PENDING && ood.positionOf(r) == 1, "pending, position 1");
        expectFail(() -> lib.reserveItem(bob.getMemberId(), ood.getItemId()), "duplicate reservation rejected");
        expectFail(() -> lib.reserveItem(alice.getMemberId(), ood.getItemId()), "member with the loan cannot reserve");
        expectFail(() -> lib.reserveItem(bob.getMemberId(), extra.getItemId()), "available item cannot be reserved");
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
        Member dan = new Member(1004, "Dan");
        lib.addMember(dan);
        Reservation rb = lib.reserveItem(bob.getMemberId(), ood.getItemId());
        Reservation rd = lib.reserveItem(dan.getMemberId(), ood.getItemId());
        Copy copy501 = lib.findCopy(501);
        c.close();             // Alice returns the book and the copy
        rb.markReady(copy501); // goes on hold for Bob: stands in for UC3 Return, which is outside this partial implementation
        System.out.println("  before: " + rb + " holding " + copy501 + "; " + rd);
        lib.cancelReservation(bob.getMemberId(), rb.getReservationId());
        System.out.println("  after:  " + rd + " holding " + rd.getHeldCopy());
        check(rd.getStatus() == ReservationStatus.READY && rd.getHeldCopy() == copy501, "next member now holds the copy");
        check(ood.positionOf(rd) == 1, "Dan moved to position 1");
        Checkout dc = lib.checkOutItem(dan.getMemberId(), 501);
        check(rd.getStatus() == ReservationStatus.FULFILLED && dc.getCopy().getStatus() == CopyStatus.CHECKED_OUT,
                "held copy checked out by its holder; reservation fulfilled");
        check(!c.isActive() && alice.activeLoanCount() == 0, "Alice's returned loan is closed");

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
