# UML diagrams (`uml_code/PROJ SSDS`)

PlantUML sources for the diagrams in the final report (`CS_4376_Library_Management_FINAL_VERSION.pdf`). Each `.puml` file is plain text that PlantUML turns into an image.

## Files

### Use case diagram

| File | Shows |
|---|---|
| `uc_diagram.puml` | The system boundary, the eight use cases and their actors. Library Member uses UC1–UC7, and Librarian uses UC8. The supporting actors are System Clock (UC2, UC3, UC6) and Notification Service (UC3, UC5). UC3 Return Item and UC5 Cancel Reservation both «include» Handle Reservation Queue. |

### System sequence diagrams (SSDs)

Each SSD shows one use case as messages between the actor and the system as a black box (`:LibrarySystem`), with the error paths as `alt` branches.

| File | Use case | System operation(s) | Implemented in code |
|---|---|---|---|
| `uc1_search_catalog.puml` | UC1 Search Library Catalog | `searchCatalog(searchType, searchTerm)`, `getItemDetails(itemId)` | Yes |
| `uc2_checkout_item.puml` | UC2 Check Out Item | `checkOutItem(memberId, copyId)` | Yes |
| `uc3_return_item.puml` | UC3 Return Item | `returnItem(copyId)`, plus the overdue and item-ready notices | Yes |
| `uc4_reserve_item.puml` | UC4 Reserve Item | `reserveItem(memberId, itemId)` | Yes |
| `uc5_cancel_reservation.puml` | UC5 Cancel Reservation | `viewReservations(memberId)`, `cancelReservation(memberId, reservationId)` | Yes |
| `uc6_renew_item.puml` | UC6 Renew Checked-Out Item | `renewItem(memberId, copyId)` | No |
| `uc7_borrow_act.puml` | UC7 View Borrowing Activity | `viewBorrowingActivity(memberId)` | No |
| `uc8_manage_catalog.puml` | UC8 Manage Catalog (Librarian) | `addCatalogEntry`, `modifyCatalogEntry`, `removeCopy`, `removeCatalogEntry` | No |

### Interaction diagrams (design sequence diagrams)

These show how the `Library` controller and the domain objects work together inside one system operation. They use a plain black-and-white style to match the lecture slides (L15/L16).

| File | Operation | Objects |
|---|---|---|
| `checkOutItem.puml` | `checkOutItem(memberId, copyId)` | `Library`, `Member`, `Copy`, `Item`, `Reservation`, and a new `Checkout` |
| `reserveItem.puml` | `reserveItem(memberId, itemId)` | `Library`, `Item`, `Member`, and a new `Reservation` |
| `returnItem (1).puml` | `returnItem(copyId)` | `Library`, `Checkout`, `Member`, `Copy`, `Item`, `Reservation` |

The ` (1)` in `returnItem (1).puml` is only in the file name. The diagram inside is named `ReturnItem`.

## Viewing the diagrams

Pick one:

- **VS Code:** install the **PlantUML** extension (by jebbs), open a `.puml` file and press **Alt+D** (Option+D on Mac) to preview it.
- **IntelliJ IDEA:** install the **PlantUML Integration** plugin and open a `.puml` file. The preview shows next to the text.
- **Online, nothing to install:** paste the file's text into the PlantUML web server at https://www.plantuml.com/plantuml.
- **Command line:** install PlantUML (`brew install plantuml` on Mac), then from the `project` folder:

  ```bash
  plantuml -tpng "uml_code/PROJ SSDS/"*.puml
  ```

  This writes one `.png` next to each `.puml` file.

The local tools need Java. The use case diagram also needs Graphviz (`brew install graphviz`). The sequence diagrams do not.

## Differences between the diagrams and the code

The code is a partial implementation, so some details differ from the design:

- The SSDs call the system `:LibrarySystem`. In the code it is the `Library` class.
- **UC1:** there is no `getItemDetails` method. `Library.findItem(itemId)` and `Item.getCopies()` give the same details. Items have a category instead of an item type.
- **UC2:** the overdue warning is printed as a `WARNING` line. `checkOutItem` returns only the due date, not the title and copy ID.
- **checkOutItem interaction diagram:** in the `opt` branch the diagram calls `it.getNextReservation()`. The code uses the private helper `readyReservationOf(m, it)`, because `getNextReservation()` returns the first PENDING reservation and the member's held reservation is READY. The code also removes the fulfilled reservation from the item and the member, which the diagram does not show.
- **UC3 and returnItem diagram:** an unknown copy and a copy that is not checked out give the same error (`Copy <id> has no active checkout.`). `returnItem` returns nothing instead of a confirmation, and the notices are printed to the console.
- **UC4:** a duplicate reservation is refused with an error. The SSD returns the existing reservation instead. `reserveItem` returns only the queue position.
- **UC5:** there is no `viewReservations` method. `Member.getReservations()` holds the same list.
- **UC6, UC7, UC8** are designed but not implemented.

The full design-to-code mapping is in the [main README](../README.md#design-to-code-mapping).
