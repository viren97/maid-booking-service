package dev.viren.maidbooking.payment.idempotency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.viren.maidbooking.common.error.DomainException;
import dev.viren.maidbooking.common.error.ErrorCode;
import dev.viren.maidbooking.payment.idempotency.IdempotencyStore.Claim;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class InMemoryIdempotencyStoreTest {

    private final InMemoryIdempotencyStore store = new InMemoryIdempotencyStore();

    @Test
    void claim_newKey_isNew() {
        assertThat(store.claim("k1", "fp")).isInstanceOf(Claim.New.class);
    }

    @Test
    void claim_completedKeySameFingerprint_returnsThePayment() {
        store.claim("k1", "fp");
        store.complete("k1", "p1");

        assertThat(store.claim("k1", "fp")).isEqualTo(new Claim.Completed("p1"));
    }

    @Test
    void claim_sameKeyDifferentFingerprint_throwsKeyReused() {
        store.claim("k1", "fp");
        store.complete("k1", "p1");

        assertCode(() -> store.claim("k1", "other"), ErrorCode.IDEMPOTENCY_KEY_REUSED);
    }

    @Test
    void claim_whileFirstRequestStillRunning_throwsInProgress() {
        store.claim("k1", "fp");

        assertCode(() -> store.claim("k1", "fp"), ErrorCode.REQUEST_IN_PROGRESS);
    }

    @Test
    void release_unfinishedKey_canBeClaimedAgain() {
        store.claim("k1", "fp");

        store.release("k1");

        assertThat(store.claim("k1", "fp")).isInstanceOf(Claim.New.class);
    }

    @Test
    void release_completedKey_keepsTheResult() {
        store.claim("k1", "fp");
        store.complete("k1", "p1");

        store.release("k1");

        assertThat(store.claim("k1", "fp")).isEqualTo(new Claim.Completed("p1"));
    }

    @Test
    void claim_thirtyThreadsSameKey_exactlyOneIsNew() throws Exception {
        int threads = 30;
        AtomicInteger fresh = new AtomicInteger();
        AtomicInteger inProgress = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    try {
                        store.claim("k1", "fp");
                        fresh.incrementAndGet();
                    } catch (DomainException e) {
                        inProgress.incrementAndGet();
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

        assertThat(fresh.get()).isEqualTo(1);
        assertThat(inProgress.get()).isEqualTo(threads - 1);
    }

    private static void assertCode(org.assertj.core.api.ThrowableAssert.ThrowingCallable action, ErrorCode code) {
        assertThatThrownBy(action).isInstanceOfSatisfying(DomainException.class, ex -> assertThat(ex.code()).isEqualTo(code));
    }
}
