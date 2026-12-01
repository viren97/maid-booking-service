package dev.viren.maidbooking.common.lock;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class StripedLockManagerTest {

    private final StripedLockManager locks = new StripedLockManager(16);

    @Test
    void withLock_returnsActionResult() {
        assertThat(locks.withLock("booking-1", () -> 42)).isEqualTo(42);
    }

    @Test
    void withLock_sameKeyFromManyThreads_neverRunsConcurrently() throws Exception {
        int threads = 32;
        int incrementsPerThread = 1_000;
        int[] counter = {0};   // deliberately not thread-safe: only the lock protects it
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < incrementsPerThread; i++) {
                        locks.withLock("booking-1", () -> ++counter[0]);
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(counter[0]).isEqualTo(threads * incrementsPerThread);
    }

    @Test
    void withLock_releasesLockWhenActionThrows() {
        try {
            locks.withLock("booking-1", () -> {
                throw new IllegalStateException("boom");
            });
        } catch (IllegalStateException expected) {
            // fall through
        }

        assertThat(locks.withLock("booking-1", () -> "acquired again")).isEqualTo("acquired again");
    }
}
