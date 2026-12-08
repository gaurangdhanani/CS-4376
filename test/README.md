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

Each test prints `PASS` or `FAIL`, and the run ends with a summary such as `15 passed, 0 failed`. If any test fails, the program exits with code 1.

Lines that start with `NOTICE` are the library's ready-for-pickup messages. They are expected output, not errors.

## Adding a test

1. Write a method in `LibraryTest` that calls `Library` and checks the result with `assertTrue`, `assertFalse`, `assertEquals` or `assertThrows`.
2. Add a `test("name", LibraryTest::yourMethod);` line in `main`.

Each test starts from fresh data created in `setUp()`.
