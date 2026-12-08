# Running the JUnit tests

The tests are in `test/library/LibraryTest.java` and use JUnit 5. There are 15 tests covering UC1 search, UC2 checkout, UC4 reserve, UC5 cancel, and return.

The test class is in the same `library` package as the code, so it can use package-private members.

## IntelliJ IDEA

1. Open the `project` folder.
2. Right-click `src` and choose **Mark Directory as → Sources Root**.
3. Right-click `test` and choose **Mark Directory as → Test Sources Root**.
4. Open `LibraryTest.java`. If `org.junit` shows in red, click it, press **Alt+Enter** (Option+Enter on Mac), and choose **Add 'JUnit 5' to classpath**.
5. Click the green arrow next to `class LibraryTest` and choose **Run 'LibraryTest'**.

## VS Code

1. Install the **Extension Pack for Java**.
2. Open the `project` folder. If VS Code doesn't pick up the source folders, open the Command Palette and run **Java: Configure Classpath**. Add `src` and `test` as source paths.
3. Open the **Testing** view (the beaker icon). When VS Code asks to enable a test framework, choose **JUnit Jupiter**.
4. Click **Run Tests**.

## Command line

Download `junit-platform-console-standalone-1.11.4.jar` from Maven Central into a `lib` folder:
https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.4/

Then, from the `project` folder:

```bash
javac -d out -cp lib/junit-platform-console-standalone-1.11.4.jar src/library/*.java test/library/*.java
```

```bash
java -jar lib/junit-platform-console-standalone-1.11.4.jar -cp out --select-class library.LibraryTest
```

It should report `15 tests successful`.
