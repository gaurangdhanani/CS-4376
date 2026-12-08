package library;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Plain-Java unit tests: no JUnit or other download needed.
 * Each test gets fresh data from setUp(). Run main() to execute them all.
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

    // ---------- UC1 ----------
    void searchMatchesTitleAuthorCategoryIgnoringCase() {
        assertEquals(List.of(uml), lib.searchCatalog("title", "UML"));
        assertEquals(List.of(uml), lib.searchCatalog("Author", "larman"));
        assertEquals(2, lib.searchCatalog("category", "software").size());
        assertTrue(lib.searchCatalog("title", "dune").isEmpty());
    }

    void searchRejectsBlankTermOrUnknownType() {
        assertThrows(() -> lib.searchCatalog("title", " "));
        assertThrows(() -> lib.searchCatalog("isbn", "123"));
    }

    // ---------- UC2 ----------
    void checkoutReturnsDueDateAndMarksCopy() {
        LocalDate due = lib.checkOutItem(1, 101);
        assertEquals(LocalDate.now().plusDays(Checkout.LOAN_DAYS), due);
        assertEquals(CopyStatus.CHECKED_OUT, lib.findCopy(101).getStatus());
        assertEquals(1, alice.getCheckouts().size());
        assertTrue(alice.getCheckouts().get(0).getBorrower() == alice);
        assertFalse(uml.hasAvailableCopy());
    }

    void copyCannotBeCheckedOutTwice() {
        lib.checkOutItem(1, 101);
        assertThrows(() -> lib.checkOutItem(2, 101));
        assertTrue(bob.getCheckouts().isEmpty());
    }

    void sixthLoanIsRejected() {
        for (int id = 201; id <= 205; id++) lib.checkOutItem(1, id);
        assertThrows(() -> lib.checkOutItem(1, 206));
        assertTrue(lib.findCopy(206).isAvailable());
    }

    void unknownMemberOrCopyIsRejected() {
        assertThrows(() -> lib.checkOutItem(99, 101));
        assertThrows(() -> lib.checkOutItem(1, 999));
    }

    // ---------- UC4 ----------
    void reserveUnavailableItemReturnsQueuePosition() {
        lib.checkOutItem(1, 101);
        assertEquals(1, lib.reserveItem(2, 10));
        assertEquals(2, lib.reserveItem(3, 10));
        Reservation r1 = onlyReservation(bob);
        assertEquals(ReservationStatus.PENDING, r1.getStatus());
        assertTrue(uml.getNextReservation() == r1);
    }

    void reserveRejectsAvailableDuplicateOrBorrowedItem() {
        assertThrows(() -> lib.reserveItem(2, 10)); // copy available
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        assertThrows(() -> lib.reserveItem(2, 10)); // duplicate
        assertThrows(() -> lib.reserveItem(1, 10)); // already borrowing
        assertEquals(1, uml.getQueue().size());
    }

    // ---------- UC5 ----------
    void cancelPendingRemovesFromQueue() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        lib.cancelReservation(2, r.getReservationId());
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
        assertTrue(bob.getReservations().isEmpty());
        assertThrows(() -> lib.cancelReservation(2, r.getReservationId()));
    }

    void memberCannotCancelSomeoneElsesReservation() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        assertThrows(() -> lib.cancelReservation(1, r.getReservationId()));
        assertEquals(ReservationStatus.PENDING, r.getStatus());
    }

    void cancelReadyWithEmptyQueueMakesCopyAvailable() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        lib.returnItem(101);
        assertEquals(CopyStatus.ON_HOLD, lib.findCopy(101).getStatus());
        lib.cancelReservation(2, onlyReservation(bob).getReservationId());
        assertEquals(CopyStatus.AVAILABLE, lib.findCopy(101).getStatus());
    }

    void cancelReadyPassesHoldToNextInQueue() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        lib.reserveItem(3, 10);
        lib.returnItem(101);
        lib.cancelReservation(2, onlyReservation(bob).getReservationId());
        assertEquals(ReservationStatus.READY, onlyReservation(cara).getStatus());
        assertEquals(CopyStatus.ON_HOLD, lib.findCopy(101).getStatus());
    }

    void heldCopyCanOnlyBeCheckedOutByItsHolder() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        lib.returnItem(101);
        assertThrows(() -> lib.checkOutItem(3, 101));
        lib.checkOutItem(2, 101);
        assertEquals(ReservationStatus.FULFILLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
    }

    // ---------- return (supports UC5) ----------
    void returnWithNoQueueMakesCopyAvailable() {
        lib.checkOutItem(1, 101);
        lib.returnItem(101);
        assertTrue(lib.findCopy(101).isAvailable());
        assertTrue(alice.getCheckouts().isEmpty());
        assertThrows(() -> lib.returnItem(101));
    }

    void lateLoanReportsDaysLate() {
        Checkout c = new Checkout(alice, lib.findCopy(101), LocalDate.now().minusDays(Checkout.LOAN_DAYS + 3));
        assertTrue(c.isOverdue());
        assertEquals(3, c.daysLate());
    }

    // ---------- tiny test runner ----------
    interface Case { void run(LibraryTest t); }

    private static int passed = 0, failed = 0;

    private static void test(String name, Case c) {
        LibraryTest t = new LibraryTest();
        t.setUp();
        try {
            c.run(t);
            passed++;
            System.out.println("PASS " + name);
        } catch (AssertionError | RuntimeException e) {
            failed++;
            System.out.println("FAIL " + name + ": " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        test("UC1 search by title, author, category", LibraryTest::searchMatchesTitleAuthorCategoryIgnoringCase);
        test("UC1 blank term or unknown type rejected", LibraryTest::searchRejectsBlankTermOrUnknownType);
        test("UC2 checkout returns due date", LibraryTest::checkoutReturnsDueDateAndMarksCopy);
        test("UC2 copy cannot be checked out twice", LibraryTest::copyCannotBeCheckedOutTwice);
        test("UC2 sixth loan rejected", LibraryTest::sixthLoanIsRejected);
        test("UC2 unknown member or copy rejected", LibraryTest::unknownMemberOrCopyIsRejected);
        test("UC4 reserve returns queue position", LibraryTest::reserveUnavailableItemReturnsQueuePosition);
        test("UC4 invalid reservations rejected", LibraryTest::reserveRejectsAvailableDuplicateOrBorrowedItem);
        test("UC5 cancel pending removes from queue", LibraryTest::cancelPendingRemovesFromQueue);
        test("UC5 cannot cancel another member's", LibraryTest::memberCannotCancelSomeoneElsesReservation);
        test("UC5 cancel ready, empty queue -> available", LibraryTest::cancelReadyWithEmptyQueueMakesCopyAvailable);
        test("UC5 cancel ready passes hold to next", LibraryTest::cancelReadyPassesHoldToNextInQueue);
        test("UC2 held copy only for its holder", LibraryTest::heldCopyCanOnlyBeCheckedOutByItsHolder);
        test("Return with no queue -> available", LibraryTest::returnWithNoQueueMakesCopyAvailable);
        test("Late loan reports days late", LibraryTest::lateLoanReportsDaysLate);
        System.out.println("\n" + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }

    // ---------- assertions ----------
    private static void assertTrue(boolean b) { if (!b) throw new AssertionError("expected true"); }

    private static void assertFalse(boolean b) { if (b) throw new AssertionError("expected false"); }

    private static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("expected " + expected + " but was " + actual);
    }

    /** Passes only if the action throws a LibraryException. */
    private static void assertThrows(Runnable action) {
        try {
            action.run();
        } catch (LibraryException e) {
            return;
        }
        throw new AssertionError("expected LibraryException but nothing was thrown");
    }
}
