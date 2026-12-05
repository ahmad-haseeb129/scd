package hadithdb.server;

/**
 * Lock objects for individual records, so an update's "still as you saw it?" check and its save
 * happen as one step (AR-CC-03, AR-CC-04).
 *
 * A fixed set of stripes: two records may share a stripe, which only means one waits briefly for
 * the other. Memory stays constant however many records exist, and nothing has to be cleaned up.
 */
final class RecordLocks {

    static final int STRIPES = 64;

    private final Object[] stripes = new Object[STRIPES];

    RecordLocks() {
        for (int i = 0; i < STRIPES; i++) {
            stripes[i] = new Object();
        }
    }

    /** The lock for record {@code id} of the given kind; the same pair always gets the same lock. */
    Object of(String kind, int id) {
        int hash = 31 * kind.hashCode() + Integer.hashCode(id);
        return stripes[Math.floorMod(hash, STRIPES)];
    }
}
