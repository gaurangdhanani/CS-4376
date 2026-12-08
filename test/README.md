# Running the JUnit tests

The tests are in `test/library/LibraryTest.java` and are written in JUnit 5. There is one `@Nested` group per use case:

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

## IntelliJ IDEA

1. Open the `project` folder.
2. Right-click `src` and choose **Mark Directory as → Sources Root**.
3. Right-click `test` and choose **Mark Directory as → Test Sources Root**.
4. Open `LibraryTest.java`. If `org.junit` shows in red, click it, press **Alt+Enter** (Option+Enter on Mac), and choose **Add 'JUnit 5' to classpath**.
5. Click the green arrow next to `class LibraryTest` and choose **Run 'LibraryTest'**.

The results panel shows a tree with one group per use case. Click a test to see its printed output.

## VS Code

1. Install the **Extension Pack for Java**.
2. Open the `project` folder. If VS Code doesn't pick up the source folders, open the Command Palette and run **Java: Configure Classpath**. Add `src` and `test` as source paths.
3. Open the **Testing** view (the beaker icon). When VS Code asks to enable a test framework, choose **JUnit Jupiter**.
4. Click **Run Tests**. The output appears in the **Test Results** panel.

## Notes

- Lines that start with `NOTICE` are the library's ready-for-pickup messages. They are part of the expected output.
- Reservation numbers keep counting up across tests, because every reservation in a run gets a new ID.
- JUnit does not run the tests in a fixed order. Each test starts from fresh data in `setUp()`, so the order does not matter.
