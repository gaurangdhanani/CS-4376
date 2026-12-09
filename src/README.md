# Source code (`src/library`)

All classes are in one package, `library`. The design follows GRASP: `Library` is the controller that receives each system operation, and it delegates the work to the domain objects that own the data.

Build and run instructions are in the [main README](../README.md#run-the-demo).

## Classes

| Class | Role | Key responsibilities |
|---|---|---|
| `Library` | «controller» | Stores members and items. Runs the system operations `searchCatalog`, `checkOutItem`, `returnItem`, `reserveItem` and `cancelReservation`. Finds members, items, copies and active loans by ID. |
| `Item` | Catalog entry, Information Expert for its copies and queue | Title, creator (author), category. Creates and owns its `Copy` objects (composition). Keeps the reservation queue in order and reports queue positions. |
| `Copy` | One physical copy, Information Expert for its own status | Knows if it is `AVAILABLE`, `CHECKED_OUT` or `ON_HOLD`, and changes its own status. |
| `Member` | Library member | Keeps its active loans and its reservations. Decides if it can borrow (`canBorrow`) or reserve an item (`canReserve`), and if any loan is overdue. |
| `Checkout` | One loan of one copy to one member, Information Expert for loan dates | Checkout date, due date, return date, days late, renewal count. |
| `Reservation` | A member's place in an item's queue | Gets a unique ID and a timestamp when created. Moves through `PENDING → READY → FULFILLED`, or to `CANCELLED`. |
| `CopyStatus` | Enum | `AVAILABLE`, `CHECKED_OUT`, `ON_HOLD` |
| `ReservationStatus` | Enum | `PENDING`, `READY`, `FULFILLED`, `CANCELLED` |
| `LibraryException` | Unchecked exception | Thrown when an operation's precondition fails. The message says why, for example `Alice already has 5 active loans.` |
| `Main` | Demo | Builds sample data and runs the slide demo, checking each rule. |

## System operations (`Library`)

Each operation checks its preconditions in the order listed. The first one that fails throws a `LibraryException` with the message shown, and nothing changes.

### `searchCatalog(String type, String term) : List<Item>` (UC1)

Returns every item whose title, author or category contains `term`. Both `type` and `term` are case-insensitive. Returns an empty list when nothing matches. Changes nothing.

| Failure | Message |
|---|---|
| `term` is null or blank | `Search term is required.` |
| `type` is not `title`, `author` or `category` | `Search type must be title, author or category.` |

### `checkOutItem(int memberId, int copyId) : LocalDate` (UC2)

Creates a `Checkout`, sets the copy to `CHECKED_OUT`, adds the loan to the member and returns the due date (today + 14 days). If the copy was on hold for this member, their reservation becomes `FULFILLED` and leaves the queue. If the member has an overdue loan, it prints a `WARNING` line but still allows the checkout.

| Failure | Message |
|---|---|
| Unknown member | `No member with ID <id>.` |
| Unknown copy | `No copy with ID <id>.` |
| Member already has 5 active loans | `<name> already has 5 active loans.` |
| Copy is checked out, or on hold for someone else | `Copy#<id> [<status>] is not available to <name>.` |

### `returnItem(int copyId)` (UC3, supports UC5)

Closes the active loan for the copy and removes it from the member. If the loan is late, it prints an overdue `NOTICE`. If the item has a `PENDING` reservation, the copy goes `ON_HOLD`, the first such reservation becomes `READY` and a ready-for-pickup `NOTICE` is printed. Otherwise the copy becomes `AVAILABLE`.

| Failure | Message |
|---|---|
| The copy is not checked out (or does not exist) | `Copy <id> has no active checkout.` |

### `reserveItem(int memberId, int itemId) : int` (UC4)

Creates a `PENDING` reservation, adds it to the end of the item's queue and to the member, and returns the member's queue position (1 = first).

| Failure | Message |
|---|---|
| Unknown member | `No member with ID <id>.` |
| Unknown item | `No item with ID <id>.` |
| A copy of the item is available | `"<title>" has an available copy; check it out instead.` |
| Member already has a PENDING or READY reservation for the item, or is borrowing a copy of it | `<name> already reserves or borrows "<title>".` |

### `cancelReservation(int memberId, int reservationId)` (UC5)

Sets the reservation to `CANCELLED` and removes it from the item's queue and from the member. If it was `READY` (a copy was on hold for this member), the copy goes to the next `PENDING` reservation, which becomes `READY` and gets a `NOTICE`. If nobody is waiting, the copy becomes `AVAILABLE`.

| Failure | Message |
|---|---|
| Unknown member | `No member with ID <id>.` |
| The member has no reservation with that ID (including someone else's reservation) | `<name> has no reservation #<id>.` |
| The reservation is not PENDING or READY | `Reservation #<id> is <status>; cannot cancel.` |

### Lookup helpers

`findMember(id)`, `findItem(id)` and `findCopy(id)` are public and throw `LibraryException` for an unknown ID. `addMember` and `addItem` load data. The private helpers `findActiveCheckout`, `findItemOf`, `readyReservationOf`, `notifyOverdue` and `notifyReady` match the methods in the design class diagram.

## Status changes

Copy (`CopyStatus`):

| From | To | When |
|---|---|---|
| `AVAILABLE` | `CHECKED_OUT` | `checkOutItem` |
| `CHECKED_OUT` | `AVAILABLE` | `returnItem`, nobody waiting |
| `CHECKED_OUT` | `ON_HOLD` | `returnItem`, someone waiting |
| `ON_HOLD` | `CHECKED_OUT` | `checkOutItem` by a member with a READY reservation for the item |
| `ON_HOLD` | `AVAILABLE` | `cancelReservation` of a READY hold, nobody else waiting |
| `ON_HOLD` | `ON_HOLD` | `cancelReservation` of a READY hold, the next member gets it |

Reservation (`ReservationStatus`):

| From | To | When |
|---|---|---|
| (new) | `PENDING` | `reserveItem` |
| `PENDING` | `READY` | A copy is returned, or the READY member ahead of it cancels |
| `READY` | `FULFILLED` | The member checks out the held copy |
| `PENDING` or `READY` | `CANCELLED` | `cancelReservation` |

`FULFILLED` and `CANCELLED` reservations are removed from the item's queue and from the member's list.

## Demo data in `Main`

| Member ID | Name |
|---|---|
| 1001 | Alice (Member A) |
| 1002 | Bob (Member B) |
| 1003 | Cara |
| 1004 | Dan |

| Item ID | Title | Author | Category | Copy IDs |
|---|---|---|---|---|
| 1 | Applying UML and Patterns | Craig Larman | Software Engineering | 501 |
| 2 | Design Patterns | Gamma et al. | Software Engineering | 601, 602 |
| 3 | Dune | Frank Herbert | Fiction | 701 |
| 4 | Clean Code | Robert Martin | Software Engineering | 801, 802, 803 |

The demo runs in five sections:

1. **UC1:** search by title (`uml`), author (`herbert`) and category (`software`), and a search with no match.
2. **UC2:** Alice borrows the only copy of *Applying UML and Patterns*. Bob cannot check out the same copy. Cara borrows five copies, and her sixth checkout is refused.
3. **UC4:** Bob reserves the UML book and is first in the queue. A duplicate reservation, a reservation by the borrower (Alice) and a reservation of an item with free copies are refused.
4. **UC5:** Bob cancels. The reservation becomes `CANCELLED` and the queue is empty. Cancelling it again is refused.
5. **UC5, READY hold:** Bob and Dan reserve, and Alice returns the copy, so it goes on hold for Bob. Bob cancels, so the hold passes to Dan. Alice cannot take the held copy, and Dan checks it out.

## Notes

- The `Checkout(Member, Copy, LocalDate)` constructor is package-private. It lets the tests create a loan in the past to test overdue loans.
- `Member.getCheckouts()` holds active loans only, because `returnItem` removes a closed loan.
- `Checkout.getRenewalCount()` is always 0 for now. It is there for UC6 Renew Item, which is not implemented.
