package library;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 tests for the implemented use cases, one @Nested group per use case.
 * Each test prints what it did and what the system answered, so the run doubles as a demo.
 */
@DisplayName("Library Management System")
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

    // ---------- helpers ----------
    private static void out(String line) { System.out.println("  " + line); }

    /** Asserts the action is rejected and prints the library's message. */
    private static void expectRejected(String action, Runnable body) {
        LibraryException e = assertThrows(LibraryException.class, body::run);
        out(action + " -> rejected: " + e.getMessage());
    }

    private static String titles(List<Item> items) {
        return items.isEmpty() ? "(no matches)" : items.stream().map(i -> "\"" + i.getTitle() + "\"").toList().toString();
    }

    private Reservation onlyReservation(Member m) { return m.getReservations().get(0); }

    // ==================================================================
    @Nested
    @DisplayName("UC1 Search Library Catalog")
    class SearchCatalog {

        @Test
        @DisplayName("search by title, author and category")
        void searchByTitleAuthorCategory() {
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

        @Test
        @DisplayName("blank term or unknown search type is rejected")
        void invalidSearch() {
            expectRejected("searchCatalog(\"title\", \" \")", () -> lib.searchCatalog("title", " "));
            expectRejected("searchCatalog(\"isbn\", \"123\")", () -> lib.searchCatalog("isbn", "123"));
        }
    }

    // ==================================================================
    @Nested
    @DisplayName("UC2 Check Out Item")
    class CheckOutItem {

        @Test
        @DisplayName("check out an available copy")
        void checkOutAvailableCopy() {
            LocalDate due = lib.checkOutItem(1, 101);
            out("Alice checks out copy 101 -> due " + due + ", " + lib.findCopy(101)
                    + ", Alice has " + alice.getCheckouts().size() + " loan(s)");

            assertEquals(LocalDate.now().plusDays(Checkout.LOAN_DAYS), due);
            assertEquals(CopyStatus.CHECKED_OUT, lib.findCopy(101).getStatus());
            assertEquals(1, alice.getCheckouts().size());
            assertSame(alice, alice.getCheckouts().get(0).getBorrower());
            assertFalse(uml.hasAvailableCopy());
        }

        @Test
        @DisplayName("same copy cannot be checked out twice")
        void noDoubleCheckout() {
            lib.checkOutItem(1, 101);
            out("Alice checks out copy 101");
            expectRejected("Bob checks out copy 101", () -> lib.checkOutItem(2, 101));
            assertTrue(bob.getCheckouts().isEmpty());
        }

        @Test
        @DisplayName("five-loan limit")
        void fiveLoanLimit() {
            for (int id = 201; id <= 205; id++) lib.checkOutItem(1, id);
            out("Alice checks out copies 201-205 -> " + alice.getCheckouts().size() + " active loans");
            expectRejected("Alice checks out copy 206", () -> lib.checkOutItem(1, 206));
            assertTrue(lib.findCopy(206).isAvailable());
        }

        @Test
        @DisplayName("unknown member or copy is rejected")
        void unknownMemberOrCopy() {
            expectRejected("member 99 checks out copy 101", () -> lib.checkOutItem(99, 101));
            expectRejected("Alice checks out copy 999", () -> lib.checkOutItem(1, 999));
        }

        @Test
        @DisplayName("copy on hold goes only to its holder")
        void heldCopyOnlyForHolder() {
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
    }

    // ==================================================================
    @Nested
    @DisplayName("UC4 Reserve Item")
    class ReserveItem {

        @Test
        @DisplayName("reserve an unavailable item and get a queue position")
        void reserveUnavailableItem() {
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
            assertSame(r1, uml.getNextReservation());
        }

        @Test
        @DisplayName("available, duplicate or already-borrowed item cannot be reserved")
        void invalidReservations() {
            expectRejected("Bob reserves an item with a free copy", () -> lib.reserveItem(2, 10));
            lib.checkOutItem(1, 101);
            lib.reserveItem(2, 10);
            out("Alice borrows copy 101; Bob reserves -> queue size " + uml.getQueue().size());
            expectRejected("Bob reserves the same item again", () -> lib.reserveItem(2, 10));
            expectRejected("Alice reserves the item she is borrowing", () -> lib.reserveItem(1, 10));
            assertEquals(1, uml.getQueue().size());
        }
    }

    // ==================================================================
    @Nested
    @DisplayName("UC5 Cancel Reservation")
    class CancelReservation {

        @Test
        @DisplayName("cancel a pending reservation")
        void cancelPending() {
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

        @Test
        @DisplayName("cannot cancel another member's reservation")
        void cannotCancelOthers() {
            lib.checkOutItem(1, 101);
            lib.reserveItem(2, 10);
            Reservation r = onlyReservation(bob);
            expectRejected("Alice cancels Bob's reservation", () -> lib.cancelReservation(1, r.getReservationId()));
            out("Bob's reservation is still " + r.getStatus());
            assertEquals(ReservationStatus.PENDING, r.getStatus());
        }

        @Test
        @DisplayName("cancel a ready hold with nobody waiting -> copy available")
        void cancelReadyNobodyWaiting() {
            lib.checkOutItem(1, 101);
            lib.reserveItem(2, 10);
            lib.returnItem(101);
            out("Alice returns copy 101 -> " + lib.findCopy(101) + ", " + onlyReservation(bob));
            assertEquals(CopyStatus.ON_HOLD, lib.findCopy(101).getStatus());

            lib.cancelReservation(2, onlyReservation(bob).getReservationId());
            out("Bob cancels, nobody else waiting -> " + lib.findCopy(101));
            assertEquals(CopyStatus.AVAILABLE, lib.findCopy(101).getStatus());
        }

        @Test
        @DisplayName("cancel a ready hold with someone waiting -> hold passes on")
        void cancelReadySomeoneWaiting() {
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
    }

    // ==================================================================
    @Nested
    @DisplayName("Return Item (supports UC5)")
    class ReturnItem {

        @Test
        @DisplayName("return with nobody waiting -> copy available")
        void returnNobodyWaiting() {
            lib.checkOutItem(1, 101);
            lib.returnItem(101);
            out("Alice returns copy 101 -> " + lib.findCopy(101) + ", Alice has " + alice.getCheckouts().size() + " loan(s)");

            assertTrue(lib.findCopy(101).isAvailable());
            assertTrue(alice.getCheckouts().isEmpty());
            expectRejected("copy 101 is returned again", () -> lib.returnItem(101));
        }

        @Test
        @DisplayName("late loan reports days late")
        void lateLoan() {
            Checkout c = new Checkout(alice, lib.findCopy(101), LocalDate.now().minusDays(Checkout.LOAN_DAYS + 3));
            out("loan due " + c.getDueDate() + " -> overdue=" + c.isOverdue() + ", days late=" + c.daysLate());
            assertTrue(c.isOverdue());
            assertEquals(3, c.daysLate());
        }
    }
}
