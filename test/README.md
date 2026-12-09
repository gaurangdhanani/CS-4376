# Running the JUnit tests

The tests are in `test/library/LibraryTest.java` and are written in JUnit 5 (Jupiter). There is one `@Nested` group per use case:

- UC1 Search Library Catalog
- UC2 Check Out Item
- UC4 Reserve Item
- UC5 Cancel Reservation
- Return Item (supports UC5)

There are 15 tests in all. Each test checks its results with JUnit assertions. It also prints what it did and what the system answered, so the console doubles as a demo:

```
- five-loan limit
  Alice checks out copies 201-205 -> 5 active loans
  Alice checks out copy 206 -> rejected: Alice already has 5 active loans.
```

The test class is in the same `library` package as the code, so it can use package-private members.

## Test data

`setUp()` runs before every test and builds a fresh `Library`:

| Member ID | Name |
|---|---|
| 1 | Alice |
| 2 | Bob |
| 3 | Cara |

| Item ID | Title | Author | Category | Copy IDs |
|---|---|---|---|---|
| 10 | Applying UML and Patterns | Craig Larman | Software Engineering | 101 |
| 20 | Design Patterns | Gamma et al. | Software Engineering | 201–206 |

## The tests

| Group | Test | What it checks |
|---|---|---|
| UC1 | search by title, author and category | Title, author and category searches find the right items, in any letter case. A search with no match returns an empty list. |
| UC1 | blank term or unknown search type is rejected | A blank term and the type `isbn` both throw `LibraryException`. |
| UC2 | check out an available copy | The due date is today + 14 days, the copy is `CHECKED_OUT` and Alice has one loan. |
| UC2 | same copy cannot be checked out twice | Bob cannot check out the copy Alice has (NFR5). |
| UC2 | five-loan limit | Alice's sixth checkout is refused and the copy stays available (FR11). |
| UC2 | unknown member or copy is rejected | Member 99 and copy 999 are refused. |
| UC2 | copy on hold goes only to its holder | After a return puts the copy on hold for Bob, Cara cannot take it. Bob can, and his reservation becomes `FULFILLED`. |
| UC4 | reserve an unavailable item and get a queue position | Bob is position 1 and Cara position 2. Bob's reservation is `PENDING` and next in the queue. |
| UC4 | available, duplicate or already-borrowed item cannot be reserved | Reserving an item with a free copy, reserving twice, and reserving an item you are borrowing are all refused. |
| UC5 | cancel a pending reservation | The reservation becomes `CANCELLED` and leaves the queue and the member. Cancelling it again is refused. |
| UC5 | cannot cancel another member's reservation | Alice cannot cancel Bob's reservation, and it stays `PENDING`. |
| UC5 | cancel a ready hold with nobody waiting -> copy available | The held copy becomes `AVAILABLE`. |
| UC5 | cancel a ready hold with someone waiting -> hold passes on | Cara's reservation becomes `READY` and the copy stays `ON_HOLD`. |
| Return | return with nobody waiting -> copy available | The copy becomes `AVAILABLE`, the loan is gone, and returning it again is refused. |
| Return | late loan reports days late | A loan that started 17 days ago is overdue by 3 days. |

## IntelliJ IDEA

1. Open the `project` folder.
2. Right-click `src` and choose **Mark Directory as → Sources Root**.
3. Right-click `test` and choose **Mark Directory as → Test Sources Root**.
4. Open `LibraryTest.java`. If `org.junit` shows in red, click it, press **Alt+Enter** (Option+Enter on Mac), and choose **Add 'JUnit 5' to classpath**.
5. Click the green arrow next to `class LibraryTest` and choose **Run 'LibraryTest'**.

The results panel shows a tree with one group per use case. Click a test to see its printed output.

## VS Code

The project includes `.vscode/settings.json`, which tells VS Code that `src` and `test` are source folders and that JUnit lives in `lib/`.

1. Install the **Extension Pack for Java** from the Extensions view.
2. Open the `project` folder itself, not its parent, with **File → Open Folder**.
3. Open the **Testing** view (the beaker icon in the left bar). Click **Enable Java Tests** and choose **JUnit Jupiter**. VS Code downloads the JUnit jar into `lib/`. This happens once per computer, and `lib/` is not committed.
4. Click the **Run Tests** button (▶▶) at the top of the Testing view. You can also click ▶ next to one use-case group to run just that group.
5. Open the **Test Results** panel to see each test's printed output.

VS Code puts its compiled classes in `bin/`. It also copies this README there, so `bin/README.md` is a copy, not a separate file.

## Command line

Run these from the `project` folder. You need JDK 17 or newer.

1. Download the JUnit console launcher once (skip this if `lib/` already has it, for example after setting up VS Code):

   ```bash
   mkdir -p lib && curl -L -o lib/junit-platform-console-standalone-6.1.3.jar https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/6.1.3/junit-platform-console-standalone-6.1.3.jar
   ```

2. Compile the code and the tests:

   ```bash
   javac -d out -cp lib/junit-platform-console-standalone-6.1.3.jar src/library/*.java test/library/LibraryTest.java
   ```

3. Run the tests:

   ```bash
   java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp out --select-class library.LibraryTest
   ```

The output is a tree of the groups and tests, followed by a summary that ends with `15 tests successful` and `0 tests failed`.

## Notes

- Lines that start with `NOTICE` are the library's ready-for-pickup messages. They are part of the expected output.
- Reservation numbers keep counting up across tests, because every reservation in a run gets a new ID.
- JUnit does not run the tests in a fixed order. Each test starts from fresh data in `setUp()`, so the order does not matter.
