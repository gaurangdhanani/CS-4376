# CS 4376 – Library Management System (Partial Implementation)

Final project for **CS 4376 Object-Oriented Design**. The team designed a Library Management System in UML (requirements, use cases, domain model, system sequence diagrams, operation contracts, interaction diagrams, design class diagram) and then implemented part of that design in Java.

The Java code implements four use cases from the design:
UC1 Search Catalog, UC2 Check Out Item, UC4 Reserve Item and UC5 Cancel Reservation.
UC3 Return Item is also implemented, because a copy can only go on hold through a return, and UC5 needs held copies.
There is no GUI or database. The focus is mapping the UML design to code.

**Team:** Blake McNamara, Gaurang Dhanani, Aamer Goual Belhamidi, Eshann Saxena, Haris Shah

## Repository layout

| Path | What it is | README |
|---|---|---|
| `src/library/` | The Java source: domain classes, the `Library` controller and the `Main` demo | [src/README.md](src/README.md) |
| `test/library/` | JUnit 5 tests, one group per use case (15 tests) | [test/README.md](test/README.md) |
| `uml_code/PROJ SSDS/` | PlantUML sources for the use case diagram, the SSDs (UC1–UC8) and three interaction diagrams | [uml_code/README.md](uml_code/README.md) |
| `CS_4376_Library_Management_FINAL_VERSION.pdf` | The final presentation: requirements, use cases, domain model, SSDs, contracts, DCD, GRASP and the demo plan | – |
| `.vscode/settings.json` | Tells VS Code where the sources, the test sources and the JUnit jar are | – |
| `out/` | Class files from the command-line build (not committed) | – |
| `bin/` | Class files from VS Code's build (not committed) | – |
| `lib/` | The JUnit jar, downloaded once per computer (not committed) | – |

## Requirements

- JDK 17 or newer. The code uses switch expressions and `Stream.toList()`, and JUnit 6 needs Java 17. It was tested with OpenJDK 25.
- For the tests only: the JUnit console launcher jar in `lib/`. See [Run the tests](#run-the-tests).

No build tool (Maven, Gradle) is needed.

## Run the demo

From the `project` folder:

```bash
javac -d out src/library/*.java
```

```bash
java -cp out library.Main
```

`Main` walks through the demo from the slides: search, checkout, reserve, cancel, and cancelling a ready hold so the copy passes to the next member. It prints `[ok]` for each rule it checks and ends with `All checks passed.` If a check fails it prints `[FAIL]` and exits with code 1. The end of the output looks like this:

```
=== UC5 Cancel READY reservation (held copy reassigned) ===
  NOTICE to Bob (Member B): "Applying UML and Patterns" is ready for pickup.
  ...
  [ok] Dan checked out the held copy; reservation fulfilled

All checks passed.
```

Lines that start with `NOTICE` stand in for the notification service. Lines that start with `WARNING` are the overdue warning shown at checkout.

## Run the tests

The easiest way is from IntelliJ IDEA or VS Code. Step-by-step instructions for both are in [test/README.md](test/README.md).

From the command line, download the JUnit console launcher once:

```bash
mkdir -p lib && curl -L -o lib/junit-platform-console-standalone-6.1.3.jar https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/6.1.3/junit-platform-console-standalone-6.1.3.jar
```

Then compile and run:

```bash
javac -d out -cp lib/junit-platform-console-standalone-6.1.3.jar src/library/*.java test/library/LibraryTest.java
```

```bash
java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp out --select-class library.LibraryTest
```

The run ends with `15 tests successful` and `0 tests failed`.

## Scope

| Use case | Actor | Status |
|---|---|---|
| UC1 Search Library Catalog | Library Member | Implemented: `Library.searchCatalog` |
| UC2 Check Out Item | Library Member | Implemented: `Library.checkOutItem` |
| UC3 Return Item | Library Member | Implemented: `Library.returnItem` (needed by UC5) |
| UC4 Reserve Item | Library Member | Implemented: `Library.reserveItem` |
| UC5 Cancel Reservation | Library Member | Implemented: `Library.cancelReservation` |
| UC6 Renew Item | Library Member | Designed only (SSD). `Checkout` keeps a `renewalCount` field for it |
| UC7 View Borrowing Activity | Library Member | Designed only (SSD). `Member.getCheckouts()` and `getReservations()` hold the data |
| UC8 Manage Catalog | Librarian | Designed only (SSD). Data is set up in code with `addItem`, `addCopy` and `addMember` |

## Business rules in the code

| Rule | Source | Where |
|---|---|---|
| A member can have at most 5 active loans | FR11 | `Member.MAX_LOANS`, `Member.canBorrow()` |
| A loan lasts 14 days | Assumption (the report leaves it open) | `Checkout.LOAN_DAYS`, `Checkout.calcDueDate()` |
| A copy is never checked out twice | NFR5 | `Copy.isAvailable()` checked in `checkOutItem` |
| An item can be reserved only when none of its copies is available | `reserveItem` contract | `Item.hasAvailableCopy()` checked in `reserveItem` |
| A member cannot reserve an item twice, or an item they are borrowing | `reserveItem` contract | `Member.canReserve(item)` |
| Reservations are served first come, first served | Report, "Reservation fairness" | `Item`'s queue, `Item.getNextReservation()` |
| A copy on hold can be checked out only by a member whose reservation for that item is READY | `checkOutItem` contract | `checkOutItem` and `readyReservationOf` |
| A member with an overdue loan gets a warning at checkout, but is not blocked | Report, "Overdue and renewal rules" | `Member.hasOverdue()` |
| A late return sends an overdue notice | Returns (FR4–6), `returnItem` contract | `notifyOverdue` in `returnItem` |
| A returned copy goes on hold for the next PENDING reservation, or else becomes available | Returns (FR4–6), `returnItem` contract | `returnItem` |
| Cancelling a READY reservation passes the held copy to the next member, or makes it available | FR7.1, `cancelReservation` contract | `cancelReservation` |
| Search is case-insensitive and matches part of the title, author or category | Catalog (FR9, 12–13) | `searchCatalog` |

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

Class-by-class details are in [src/README.md](src/README.md). Where the code differs from the diagrams is listed in [uml_code/README.md](uml_code/README.md#differences-between-the-diagrams-and-the-code).

## Assumptions

- Loan period is 14 days (the report leaves it open).
- Copies of the same item are interchangeable. A member with a READY reservation can check out any ON_HOLD copy of that item, and cancelling a READY reservation releases one ON_HOLD copy.
- `notifyOverdue` and `notifyReady` print to the console in place of a notification service.
- `returnItem` is implemented because a copy can only be put on hold through a return. `renewItem` (UC6) is not implemented.

## Limitations

- All data lives in memory and is lost when the program ends. There is no database or file storage.
- There is no login. NFR2 (authentication) is out of scope for the partial implementation.
- NFR1 (search under 3 seconds) and NFR3 (99.9% uptime) are targets in the report, not measured.
- Reservation IDs come from a static counter, so they keep counting up across `Library` objects in the same run.
- Only one kind of item exists. The report proposes polymorphism for books, DVDs and audiobooks (NFR6), but it is not built.
