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

Plain-Java tests (no JUnit, nothing to download) are in `test/library/LibraryTest.java`:

```bash
javac -d out src/library/*.java test/library/*.java
```

```bash
java -cp out library.LibraryTest
```

See [test/README.md](test/README.md).

## Design-to-code mapping

| Design element | Code |
|---|---|
| UC1 searchCatalog | `Library.searchCatalog(String type, String term) : List<Item>` with type `title`, `author` or `category` |
| UC2 checkOutItem | `Library.checkOutItem(memberId, copyId) : LocalDate` (due date) → `Member.canBorrow()`, `Copy.isAvailable()`, opt held copy → `Reservation.markFulfilled()`, `new Checkout(m, cp)` → `calcDueDate()`, `Copy.markCheckedOut()`, `Member.addCheckout(c)` |
| UC4 reserveItem | `Library.reserveItem(memberId, itemId) : int` (queue position) → `Item.hasAvailableCopy()`, `Member.canReserve(it)`, `new Reservation(m, it)`, `Item.addReservation(r)`, `Member.addReservation(r)`, `Item.positionOf(r)` |
| UC5 cancelReservation | `Library.cancelReservation(memberId, reservationId)` → `Reservation.cancel()`; a READY hold goes to `Item.getNextReservation().markReady()` or `Copy.markAvailable()` |
| Return (supports UC5) | `Library.returnItem(copyId)` → `findActiveCheckout`, `Checkout.getBorrower()/getCopy()/close()/daysLate()`, `notifyOverdue`, `Member.removeCheckout(c)`, `findItemOf(cp)`, `getNextReservation()` → `markOnHold()`/`markReady()`/`notifyReady` or `markAvailable()` |
| «controller» | `Library` |
| Information Expert | `Copy` (status), `Checkout` (dates, borrower), `Item` (copies, queue), `Member` (loans) |
| Creator / composition | `Item.addCopy` creates its `Copy` objects |

## Assumptions

- Loan period is 14 days (the report leaves it open).
- Copies of the same item are interchangeable. A member with a READY reservation can check out any ON_HOLD copy of that item, and cancelling a READY reservation releases one ON_HOLD copy.
- `notifyOverdue` and `notifyReady` print to the console in place of a notification service.
- `returnItem` is implemented because a copy can only be put on hold through a return. `renewItem` (UC6) is not implemented.
