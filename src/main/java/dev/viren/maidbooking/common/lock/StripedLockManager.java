package dev.viren.maidbooking.common.lock;

import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * A fixed set of locks shared by key hash, so memory stays bounded however many bookings exist
 * (a {@code ConcurrentHashMap<key, Lock>} would grow forever). Two keys may share a stripe; that only costs a little
 * parallelism, never correctness.
 *
 * <p>Used per booking so pay and cancel on the same booking never interleave. Alternative: compare-and-set on the
 * visit status ({@code AtomicReference}), or optimistic {@code @Version} locking once there is a database.
 */
@Component
public class StripedLockManager {

    private static final int DEFAULT_STRIPES = 1024;

    private final ReentrantLock[] locks;

    public StripedLockManager() {
        this(DEFAULT_STRIPES);
    }

    public StripedLockManager(int stripes) {
        if (stripes <= 0) {
            throw new IllegalArgumentException("stripes must be positive");
        }
        locks = new ReentrantLock[stripes];
        for (int i = 0; i < stripes; i++) {
            locks[i] = new ReentrantLock();
        }
    }

    public <T> T withLock(String key, Supplier<T> action) {
        ReentrantLock lock = locks[Math.floorMod(key.hashCode(), locks.length)];
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }
}
