package hadithdb.server;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A small thread-safe store of values under random ids, used for state the server must keep
 * between two calls of one client: pending deletions and search results (AR-CC-02).
 *
 * Entries expire after a fixed time and the store holds at most {@code capacity} of them, dropping
 * the oldest first, so an abandoned preview or search can never make the server grow without bound.
 */
final class ExpiringStore<T> {

    private final Duration timeToLive;
    private final int capacity;
    private final Clock clock;
    private final Map<String, Entry<T>> entries = new LinkedHashMap<>();

    ExpiringStore(Duration timeToLive, int capacity, Clock clock) {
        if (timeToLive.isNegative() || timeToLive.isZero() || capacity < 1) {
            throw new IllegalArgumentException("A positive lifetime and capacity are required.");
        }
        this.timeToLive = timeToLive;
        this.capacity = capacity;
        this.clock = clock;
    }

    /** Stores {@code value} and returns the new id it can be read back with. */
    synchronized String put(T value) {
        removeExpired();
        while (entries.size() >= capacity) {
            Iterator<String> oldest = entries.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        String id = UUID.randomUUID().toString();
        entries.put(id, new Entry<>(value, clock.instant().plus(timeToLive)));
        return id;
    }

    /** The value under {@code id}, or null if it was never stored, has expired or was dropped. */
    synchronized T get(String id) {
        Entry<T> entry = id == null ? null : entries.get(id);
        if (entry == null) {
            return null;
        }
        if (expired(entry)) {
            entries.remove(id);
            return null;
        }
        return entry.value;
    }

    /** Like {@link #get}, but the entry is removed, so it can be used only once. */
    synchronized T take(String id) {
        T value = get(id);
        if (value != null) {
            entries.remove(id);
        }
        return value;
    }

    synchronized int size() {
        removeExpired();
        return entries.size();
    }

    private void removeExpired() {
        entries.values().removeIf(this::expired);
    }

    private boolean expired(Entry<T> entry) {
        return !clock.instant().isBefore(entry.expires);
    }

    private static final class Entry<T> {
        private final T value;
        private final Instant expires;

        private Entry(T value, Instant expires) {
            this.value = value;
            this.expires = expires;
        }
    }
}
