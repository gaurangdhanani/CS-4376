package library;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LibraryTest {
    private Library lib;
    private Member alice, bob, cara;
    private Item uml, patterns;

    @BeforeEach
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
    @Test
    void searchMatchesTitleAuthorCategoryIgnoringCase() {
        assertEquals(List.of(uml), lib.searchCatalog("title", "UML"));
        assertEquals(List.of(uml), lib.searchCatalog("Author", "larman"));
        assertEquals(2, lib.searchCatalog("category", "software").size());
        assertTrue(lib.searchCatalog("title", "dune").isEmpty());
    }

    @Test
    void searchRejectsBlankTermOrUnknownType() {
        assertThrows(LibraryException.class, () -> lib.searchCatalog("title", " "));
        assertThrows(LibraryException.class, () -> lib.searchCatalog("isbn", "123"));
    }

    // ---------- UC2 ----------
    @Test
    void checkoutReturnsDueDateAndMarksCopy() {
        LocalDate due = lib.checkOutItem(1, 101);
        assertEquals(LocalDate.now().plusDays(Checkout.LOAN_DAYS), due);
        assertEquals(CopyStatus.CHECKED_OUT, lib.findCopy(101).getStatus());
        assertEquals(1, alice.getCheckouts().size());
        assertSame(alice, alice.getCheckouts().get(0).getBorrower());
        assertFalse(uml.hasAvailableCopy());
    }

    @Test
    void copyCannotBeCheckedOutTwice() {
        lib.checkOutItem(1, 101);
        assertThrows(LibraryException.class, () -> lib.checkOutItem(2, 101));
        assertTrue(bob.getCheckouts().isEmpty());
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
    void reserveUnavailableItemReturnsQueuePosition() {
        lib.checkOutItem(1, 101);
        assertEquals(1, lib.reserveItem(2, 10));
        assertEquals(2, lib.reserveItem(3, 10));
        Reservation r1 = onlyReservation(bob);
        assertEquals(ReservationStatus.PENDING, r1.getStatus());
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
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        lib.cancelReservation(2, r.getReservationId());
        assertEquals(ReservationStatus.CANCELLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
        assertTrue(bob.getReservations().isEmpty());
        assertThrows(LibraryException.class, () -> lib.cancelReservation(2, r.getReservationId()));
    }

    @Test
    void memberCannotCancelSomeoneElsesReservation() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        assertThrows(LibraryException.class, () -> lib.cancelReservation(1, r.getReservationId()));
        assertEquals(ReservationStatus.PENDING, r.getStatus());
    }

    @Test
    void cancelReadyWithEmptyQueueMakesCopyAvailable() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        lib.returnItem(101);
        assertEquals(CopyStatus.ON_HOLD, lib.findCopy(101).getStatus());
        lib.cancelReservation(2, onlyReservation(bob).getReservationId());
        assertEquals(CopyStatus.AVAILABLE, lib.findCopy(101).getStatus());
    }

    @Test
    void cancelReadyPassesHoldToNextInQueue() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        lib.reserveItem(3, 10);
        lib.returnItem(101);
        lib.cancelReservation(2, onlyReservation(bob).getReservationId());
        assertEquals(ReservationStatus.READY, onlyReservation(cara).getStatus());
        assertEquals(CopyStatus.ON_HOLD, lib.findCopy(101).getStatus());
    }

    @Test
    void heldCopyCanOnlyBeCheckedOutByItsHolder() {
        lib.checkOutItem(1, 101);
        lib.reserveItem(2, 10);
        Reservation r = onlyReservation(bob);
        lib.returnItem(101);
        assertThrows(LibraryException.class, () -> lib.checkOutItem(3, 101));
        lib.checkOutItem(2, 101);
        assertEquals(ReservationStatus.FULFILLED, r.getStatus());
        assertTrue(uml.getQueue().isEmpty());
    }

    // ---------- return (supports UC5) ----------
    @Test
    void returnWithNoQueueMakesCopyAvailable() {
        lib.checkOutItem(1, 101);
        lib.returnItem(101);
        assertTrue(lib.findCopy(101).isAvailable());
        assertTrue(alice.getCheckouts().isEmpty());
        assertThrows(LibraryException.class, () -> lib.returnItem(101));
    }

    @Test
    void lateLoanReportsDaysLate() {
        Checkout c = new Checkout(alice, lib.findCopy(101), LocalDate.now().minusDays(Checkout.LOAN_DAYS + 3));
        assertTrue(c.isOverdue());
        assertEquals(3, c.daysLate());
    }
}
