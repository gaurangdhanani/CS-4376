# Running the tests

The tests are in `test/library/LibraryTest.java`. They are plain Java with a small built-in runner, so you need only the JDK: nothing to download.

There are 15 tests, covering UC1 search, UC2 checkout, UC4 reserve, UC5 cancel, and return.

From the `project` folder:

```bash
javac -d out src/library/*.java test/library/*.java
```

```bash
java -cp out library.LibraryTest
```

The output is grouped by use case (UC1, UC2, UC4, UC5, then Return). Each test prints what it did and what the system answered, for example:

```
=== UC2 Check Out Item ===

- five-loan limit
  Alice checks out copies 201-205 -> 5 active loans
  Alice checks out copy 206 -> rejected: Alice already has 5 active loans.
```

The run ends with `15 of 15 tests behaved as expected.` A broken check prints `!! FAILED: ...` under its test, and the program exits with code 1.

Lines that start with `NOTICE` are the library's ready-for-pickup messages. They are part of the expected output.

Reservation numbers keep counting up across tests, because every reservation in a run gets a new ID.

## Adding a test

1. Write a method in `LibraryTest` that calls `Library` and prints what happened with `out(...)`, and checks the result with `assertTrue`, `assertFalse`, `assertEquals` or `expectRejected`.
2. Add a `test("name", LibraryTest::yourMethod);` line under the right `section(...)` in `main`.

Each test starts from fresh data created in `setUp()`.
