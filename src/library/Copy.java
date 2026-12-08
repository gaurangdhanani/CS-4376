package library;

/** One physical copy of an Item. Information Expert for its own availability. */
public class Copy {
    private final int copyId;
    private final Item item;
    private CopyStatus status = CopyStatus.AVAILABLE;

    public Copy(int copyId, Item item) {
        this.copyId = copyId;
        this.item = item;
    }

    public boolean isAvailable() { return status == CopyStatus.AVAILABLE; }
    public void markCheckedOut() { status = CopyStatus.CHECKED_OUT; }
    public void markAvailable()  { status = CopyStatus.AVAILABLE; }
    public void markOnHold()     { status = CopyStatus.ON_HOLD; }

    public int getCopyId() { return copyId; }
    public Item getItem() { return item; }
    public CopyStatus getStatus() { return status; }

    @Override
    public String toString() { return "Copy#" + copyId + " [" + status + "]"; }
}
