package library;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LibraryTest {
    private Library lib;
    private Member alice, bob;
    private Item uml, patterns;

    @BeforeEach
    void setUp() {
        lib = new Library();
        alice = new Member(1, "Alice");
        bob = new Member(2, "Bob");
        lib.addMember(alice);
        lib.addMember(bob);
        uml = new Item(10, "Applying UML and Patterns", "Craig Larman", "Software Engineering");
        uml.addCopy(101);
        patterns = new Item(20, "Design Patterns", "Gamma et al.", "Software Engineering");
        for (int id = 201; id <= 206; id++) patterns.addCopy(id);
        lib.addItem(uml);
        lib.addItem(patterns);
    }

    // ---------- UC1 ----------
    @Test
    void searchMatchesTitleAuthorCategoryIgnoringCase() {
        assertEquals(List.of(uml), lib.searchCatalog(SearchType.TITLE, "UML"));
        assertEquals(List.of(uml), lib.searchCatalog(SearchType.AUTHOR, "larman"));
        assertEquals(2, lib.searchCatalog(SearchType.CATEGORY, "software").size());
        assertTrue(lib.searchCatalog(SearchType.TITLE, "dune").isEmpty());
    }

    @Test
    void searchRejectsBlankTerm() {
        assertThrows(LibraryException.class, () -> lib.searchCatalog(SearchType.TITLE, " "));
    }

    // ---------- UC2 ----------
    @Test
    void checkoutAssignsDueDateAndMarksCopy() {
        Checkout c = lib.checkOutItem(1, 101);
        assertEquals(LocalDate.now().plusDays(Checkout.LOAN_DAYS), c.getDueDate());
        assertEquals(CopyStatus.CHECKED_OUT, c.getCopy().getStatus());
        assertEquals(1, alice.activeLoanCount());
        assertFalse(uml.hasAvailableCopy());
    }

    @Test
    void copyCannotBeCheckedOutTwice() {
        lib.checkOutItem(1, 101);
        assertThrows(LibraryException.class, () -> lib.checkOutItem(2, 101));
        assertEquals(0, bob.activeLoanCount());
    }

    @Test
    void sixthLoanIsRejected() {
        for (int id = 201; id <= 205; id++) lib.checkOutItem(1, id);
        assertThrows(LibraryException.class, () -> lib.checkOutItem(1, 206));
        assertTrue(lib.findCopy(206).isAvailable());
    }

    @Test
    void unknownMemberOrCopyIsRejected() {
        assertThrows(LibraryException.class, () -> lib.checkOutItem(99, 101));
        assertThrows(LibraryException.class, () -> lib.checkOutItem(1, 999));
    }

    // ---------- UC4 ----------
    @Test
    void reserveUnavailableItemQueuesInOrder() {
        lib.checkOutItem(1, 101);
        Member cara = new Member(3, "Cara");
        lib.addMember(cara);
        Reservation r1 = lib.reserveItem(2, 10);
        Reservation r2 = lib.reserveItem(3, 10);
        assertEquals(ReservationStatus.PENDING, r1.getStatus());
        assertEquals(1, uml.positionOf(r1));
        assertEquals(2, uml.positionOf(r2));
        assertSame(r1, uml.getNextReservation());
    }

    @Test
    void reserveRejectsAvailableDuplicateOrBorrowedItem() {
        assertThrows(LibraryException.class, () -> lib.reserveItem(2, 10)); // copy available
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        assertThrows(LibraryException.class, () -> lib.reserveItem(2, 10)); // duplicate
        assertThrows(LibraryException.class, () -> lib.reserveItem(1, 10)); // already borrowing
        assertEquals(1, uml.getQueue().size());
    }

    // ---------- UC5 ----------
    @Test
    void cancelPendingRemovesFromQueue() {
        lib.checkOutItem(1, 101);
        Reservation r = lib.reserveItem(2, 10);
        lib.cancelReservation(2, r.getReservationId());
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
        assertTrue(bob.getReservations().isEmpty());
        assertThrows(LibraryException.class, () -> lib.cancelReservation(2, r.getReservationId()));
    }

    @Test
    void memberCannotCancelSomeoneElsesReservation() {
        lib.checkOutItem(1, 101);
        Reservation r = lib.reserveItem(2, 10);
        assertThrows(LibraryException.class, () -> lib.cancelReservation(1, r.getReservationId()));
        assertEquals(ReservationStatus.PENDING, r.getStatus());
    }

    @Test
    void cancelReadyWithEmptyQueueMakesCopyAvailable() {
        Checkout c = lib.checkOutItem(1, 101);
        Reservation r = lib.reserveItem(2, 10);
        c.close();
        r.markReady(c.getCopy()); // simulates UC3 return
        lib.cancelReservation(2, r.getReservationId());
        assertEquals(CopyStatus.AVAILABLE, c.getCopy().getStatus());
    }

    @Test
    void heldCopyCanOnlyBeCheckedOutByItsHolder() {
        Checkout c = lib.checkOutItem(1, 101);
        Reservation r = lib.reserveItem(2, 10);
        c.close();
        r.markReady(c.getCopy());
        assertThrows(LibraryException.class, () -> lib.checkOutItem(1, 101));
        lib.checkOutItem(2, 101);
        assertEquals(ReservationStatus.FULFILLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
    }
}
