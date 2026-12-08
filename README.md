# CS 4376 – Library Management System (Partial Implementation)

Java implementation of four use cases from our design:
UC1 Search Catalog, UC2 Check Out Item, UC4 Reserve Item, UC5 Cancel Reservation.
No GUI or database: the focus is mapping the UML design to code.

## Run

```bash
javac -d out src/library/*.java
java -cp out library.Main
```

`Main` runs the demo from the slides and prints `[ok]` for each checked rule.

## Tests

JUnit 5 tests are in `test/library/LibraryTest.java`. To run them in IntelliJ or VS Code, mark `src` as the source root and `test` as the test root, add JUnit 5, then run `LibraryTest`.

## Design-to-code mapping

| Design element | Code |
|---|---|
| UC1 searchCatalog | `Library.searchCatalog(SearchType, String)` |
| UC2 checkOutItem | `Library.checkOutItem(memberId, copyId)` → `Member.canBorrow()`, `Copy.isAvailable()`, `Reservation.markFulfilled()` (held copy), `new Checkout` → `calcDueDate()`, `Copy.markCheckedOut()`, `Member.addCheckout(c)` |
| UC4 reserveItem | `Library.reserveItem(memberId, itemId)` → `Item.hasAvailableCopy()`, `Member.canReserve(item)`, `Item.addReservation(r)`, `Item.positionOf(r)` |
| UC5 cancelReservation | `Library.cancelReservation(memberId, reservationId)` → `Reservation.cancel()`, held copy → `Item.getNextReservation().markReady(copy)` or `Copy.markAvailable()` |
| Controller (GRASP) | `Library` |
| Information Expert | `Copy` (status), `Checkout` (dates), `Item` (copies, queue), `Member` (loans) |
| Creator | `Item.addCopy` creates `Copy` (composition) |

## Assumptions

- Loan period is 14 days (the report leaves it open).
- `Reservation` keeps a `heldCopy` reference, so cancelling a READY hold knows which copy to release. It is not drawn in the class diagram.
- Return (UC3) and renew (UC6) are out of scope; the demo simulates a return with `Checkout.close()` and `Reservation.markReady(copy)`.
