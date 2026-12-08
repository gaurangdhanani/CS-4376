package library;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Plain-Java unit tests: no JUnit or other download needed.
 * Each test prints what it did and what the system answered, grouped by use case.
 * A broken check prints "!! FAILED" and the run exits with code 1.
 */
public class LibraryTest {
    private Library lib;
    private Member alice, bob, cara;
    private Item uml, patterns;

    void setUp() {
        lib = new Library();
        alice = new Member(1, "Alice");
        bob = new Member(2, "Bob");
        cara = new Member(3, "Cara");
        lib.addMember(alice);
        lib.addMember(bob);
        lib.addMember(cara);
        uml = new Item(10, "Applying UML and Patterns", "Craig Larman", "Software Engineering");
        uml.addCopy(101);
        patterns = new Item(20, "Design Patterns", "Gamma et al.", "Software Engineering");
        for (int id = 201; id <= 206; id++) patterns.addCopy(id);
        lib.addItem(uml);
        lib.addItem(patterns);
    }

    private Reservation onlyReservation(Member m) { return m.getReservations().get(0); }

    private static String titles(List<Item> items) {
        return items.isEmpty() ? "(no matches)" : items.stream().map(i -> "\"" + i.getTitle() + "\"").toList().toString();
    }

    // ---------- UC1 ----------
    void searchMatchesTitleAuthorCategoryIgnoringCase() {
        List<Item> byTitle = lib.searchCatalog("title", "UML");
        out("searchCatalog(\"title\", \"UML\")          -> " + titles(byTitle));
        List<Item> byAuthor = lib.searchCatalog("Author", "larman");
        out("searchCatalog(\"Author\", \"larman\")      -> " + titles(byAuthor));
        List<Item> byCategory = lib.searchCatalog("category", "software");
        out("searchCatalog(\"category\", \"software\")  -> " + titles(byCategory));
        List<Item> none = lib.searchCatalog("title", "dune");
        out("searchCatalog(\"title\", \"dune\")         -> " + titles(none));
        assertEquals(List.of(uml), byTitle);
        assertEquals(List.of(uml), byAuthor);
        assertEquals(2, byCategory.size());
        assertTrue(none.isEmpty());
    }

    void searchRejectsBlankTermOrUnknownType() {
        expectRejected("searchCatalog(\"title\", \" \")", () -> lib.searchCatalog("title", " "));
        expectRejected("searchCatalog(\"isbn\", \"123\")", () -> lib.searchCatalog("isbn", "123"));
    }

    // ---------- UC2 ----------
    void checkoutReturnsDueDateAndMarksCopy() {
        LocalDate due = lib.checkOutItem(1, 101);
        out("Alice checks out copy 101 -> due " + due + ", " + lib.findCopy(101)
                + ", Alice has " + alice.getCheckouts().size() + " loan(s)");
        assertEquals(LocalDate.now().plusDays(Checkout.LOAN_DAYS), due);
        assertEquals(CopyStatus.CHECKED_OUT, lib.findCopy(101).getStatus());
        assertEquals(1, alice.getCheckouts().size());
        assertTrue(alice.getCheckouts().get(0).getBorrower() == alice);
        assertFalse(uml.hasAvailableCopy());
    }

    void copyCannotBeCheckedOutTwice() {
        lib.checkOutItem(1, 101);
        out("Alice checks out copy 101");
        expectRejected("Bob checks out copy 101", () -> lib.checkOutItem(2, 101));
        assertTrue(bob.getCheckouts().isEmpty());
    }

    void sixthLoanIsRejected() {
        for (int id = 201; id <= 205; id++) lib.checkOutItem(1, id);
        out("Alice checks out copies 201-205 -> " + alice.getCheckouts().size() + " active loans");
        expectRejected("Alice checks out copy 206", () -> lib.checkOutItem(1, 206));
        assertTrue(lib.findCopy(206).isAvailable());
    }

    void unknownMemberOrCopyIsRejected() {
        expectRejected("member 99 checks out copy 101", () -> lib.checkOutItem(99, 101));
        expectRejected("Alice checks out copy 999", () -> lib.checkOutItem(1, 999));
    }

    void heldCopyCanOnlyBeCheckedOutByItsHolder() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        lib.returnItem(101);
        out("Alice returns copy 101 -> " + lib.findCopy(101) + ", " + r);
        expectRejected("Cara checks out copy 101", () -> lib.checkOutItem(3, 101));
        LocalDate due = lib.checkOutItem(2, 101);
        out("Bob checks out copy 101 -> due " + due + ", " + r);
        assertEquals(ReservationStatus.FULFILLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
    }

    // ---------- UC4 ----------
    void reserveUnavailableItemReturnsQueuePosition() {
        lib.checkOutItem(1, 101);
        out("Alice checks out the only copy of \"" + uml.getTitle() + "\"");
        int bobPos = lib.reserveItem(2, 10);
        out("Bob reserves it  -> queue position " + bobPos);
        int caraPos = lib.reserveItem(3, 10);
        out("Cara reserves it -> queue position " + caraPos);
        Reservation r1 = onlyReservation(bob);
        out("next in queue: " + uml.getNextReservation());
        assertEquals(1, bobPos);
        assertEquals(2, caraPos);
        assertEquals(ReservationStatus.PENDING, r1.getStatus());
        assertTrue(uml.getNextReservation() == r1);
    }

    void reserveRejectsAvailableDuplicateOrBorrowedItem() {
        expectRejected("Bob reserves an item with a free copy", () -> lib.reserveItem(2, 10));
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        out("Alice borrows copy 101; Bob reserves -> queue size " + uml.getQueue().size());
        expectRejected("Bob reserves the same item again", () -> lib.reserveItem(2, 10));
        expectRejected("Alice reserves the item she is borrowing", () -> lib.reserveItem(1, 10));
        assertEquals(1, uml.getQueue().size());
    }

    // ---------- UC5 ----------
    void cancelPendingRemovesFromQueue() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        out("before cancel: " + r + ", queue size " + uml.getQueue().size());
        lib.cancelReservation(2, r.getReservationId());
        out("after cancel:  " + r + ", queue size " + uml.getQueue().size());
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
        assertTrue(bob.getReservations().isEmpty());
        expectRejected("Bob cancels it again", () -> lib.cancelReservation(2, r.getReservationId()));
    }

    void memberCannotCancelSomeoneElsesReservation() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        expectRejected("Alice cancels Bob's reservation", () -> lib.cancelReservation(1, r.getReservationId()));
        out("Bob's reservation is still " + r.getStatus());
        assertEquals(ReservationStatus.PENDING, r.getStatus());
    }

    void cancelReadyWithEmptyQueueMakesCopyAvailable() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        lib.returnItem(101);
        out("Alice returns copy 101 -> " + lib.findCopy(101) + ", " + onlyReservation(bob));
        assertEquals(CopyStatus.ON_HOLD, lib.findCopy(101).getStatus());
        lib.cancelReservation(2, onlyReservation(bob).getReservationId());
        out("Bob cancels, nobody else waiting -> " + lib.findCopy(101));
        assertEquals(CopyStatus.AVAILABLE, lib.findCopy(101).getStatus());
    }

    void cancelReadyPassesHoldToNextInQueue() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        lib.reserveItem(3, 10);
        lib.returnItem(101);
        out("Alice returns copy 101 -> held for Bob, Cara waiting");
        lib.cancelReservation(2, onlyReservation(bob).getReservationId());
        out("Bob cancels -> " + onlyReservation(cara) + ", " + lib.findCopy(101));
        assertEquals(ReservationStatus.READY, onlyReservation(cara).getStatus());
        assertEquals(CopyStatus.ON_HOLD, lib.findCopy(101).getStatus());
    }

    // ---------- Return (supports UC5) ----------
    void returnWithNoQueueMakesCopyAvailable() {
        lib.checkOutItem(1, 101);
        lib.returnItem(101);
        out("Alice returns copy 101 -> " + lib.findCopy(101) + ", Alice has " + alice.getCheckouts().size() + " loan(s)");
        assertTrue(lib.findCopy(101).isAvailable());
        assertTrue(alice.getCheckouts().isEmpty());
        expectRejected("copy 101 is returned again", () -> lib.returnItem(101));
    }

    void lateLoanReportsDaysLate() {
        Checkout c = new Checkout(alice, lib.findCopy(101), LocalDate.now().minusDays(Checkout.LOAN_DAYS + 3));
        out("loan due " + c.getDueDate() + " -> overdue=" + c.isOverdue() + ", days late=" + c.daysLate());
        assertTrue(c.isOverdue());
        assertEquals(3, c.daysLate());
    }

    // ---------- tiny test runner ----------
    interface Case { void run(LibraryTest t); }

    private static int failed = 0, total = 0;

    private static void section(String name) { System.out.println("\n=== " + name + " ==="); }

    private static void test(String name, Case c) {
        LibraryTest t = new LibraryTest();
        t.setUp();
        total++;
        System.out.println("\n- " + name);
        try {
            c.run(t);
        } catch (AssertionError | RuntimeException e) {
            failed++;
            System.out.println("  !! FAILED: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        section("UC1 Search Library Catalog");
        test("search by title, author and category", LibraryTest::searchMatchesTitleAuthorCategoryIgnoringCase);
        test("blank term or unknown search type", LibraryTest::searchRejectsBlankTermOrUnknownType);

        section("UC2 Check Out Item");
        test("check out an available copy", LibraryTest::checkoutReturnsDueDateAndMarksCopy);
        test("same copy cannot be checked out twice", LibraryTest::copyCannotBeCheckedOutTwice);
        test("five-loan limit", LibraryTest::sixthLoanIsRejected);
        test("unknown member or copy", LibraryTest::unknownMemberOrCopyIsRejected);
        test("copy on hold goes only to its holder", LibraryTest::heldCopyCanOnlyBeCheckedOutByItsHolder);

        section("UC4 Reserve Item");
        test("reserve an unavailable item", LibraryTest::reserveUnavailableItemReturnsQueuePosition);
        test("invalid reservations", LibraryTest::reserveRejectsAvailableDuplicateOrBorrowedItem);

        section("UC5 Cancel Reservation");
        test("cancel a pending reservation", LibraryTest::cancelPendingRemovesFromQueue);
        test("cannot cancel another member's reservation", LibraryTest::memberCannotCancelSomeoneElsesReservation);
        test("cancel a ready hold with nobody waiting", LibraryTest::cancelReadyWithEmptyQueueMakesCopyAvailable);
        test("cancel a ready hold with someone waiting", LibraryTest::cancelReadyPassesHoldToNextInQueue);

        section("Return Item (supports UC5)");
        test("return with nobody waiting", LibraryTest::returnWithNoQueueMakesCopyAvailable);
        test("late return", LibraryTest::lateLoanReportsDaysLate);

        System.out.println("\n" + (total - failed) + " of " + total + " tests behaved as expected.");
        if (failed > 0) System.exit(1);
    }

    // ---------- output and assertions ----------
    private static void out(String line) { System.out.println("  " + line); }

    /** Prints the rejection message; fails if the action is not rejected with a LibraryException. */
    private static void expectRejected(String action, Runnable body) {
        try {
            body.run();
        } catch (LibraryException e) {
            out(action + " -> rejected: " + e.getMessage());
            return;
        }
        throw new AssertionError(action + " was expected to be rejected but succeeded");
    }

    private static void assertTrue(boolean b) { if (!b) throw new AssertionError("expected true"); }

    private static void assertFalse(boolean b) { if (b) throw new AssertionError("expected false"); }

    private static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("expected " + expected + " but was " + actual);
    }
}
