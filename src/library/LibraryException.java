package library;

/** A system operation's precondition failed. */
public class LibraryException extends RuntimeException {
    public LibraryException(String message) { super(message); }
}
