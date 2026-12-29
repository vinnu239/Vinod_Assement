package com.example.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.registration.domain.Learner;
import com.example.registration.domain.RosterSnapshot;
import com.example.registration.service.EnrollmentStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Each scenario is repeated {@link #REPETITIONS} times with all threads released at the same
 * instant, so a missing lock is detected reliably rather than by chance.
 */
class EnrollmentConcurrencyTest {

    private static final int CAPACITY = 10;
    private static final int LEARNER_COUNT = 60;
    private static final int REPETITIONS = 50;
    private static final int THREADS = 16;

    @Test
    @DisplayName("concurrent enrollments never exceed capacity or duplicate a learner")
    void concurrentEnrollmentsRespectCapacity() throws Exception {
        for (int run = 0; run < REPETITIONS; run++) {
            ServiceFixture fixture = new ServiceFixture(CAPACITY);
            List<String> ids = registerLearners(fixture);

            runConcurrently(ids, fixture.service::enroll);

            RosterSnapshot snapshot = fixture.service.snapshot();
            assertEquals(CAPACITY, snapshot.enrolled().size());
            assertEquals(LEARNER_COUNT - CAPACITY, snapshot.waitlist().size());
            assertNoDuplicatesAcrossRoster(snapshot);
        }
    }

    @Test
    @DisplayName("the same learner requesting concurrently is recorded exactly once")
    void duplicateConcurrentRequestsCreateOneRecord() throws Exception {
        for (int run = 0; run < REPETITIONS; run++) {
            ServiceFixture fixture = new ServiceFixture(CAPACITY);
            List<String> repeated = Collections.nCopies(40, "alice");

            runConcurrently(repeated, fixture.service::enroll);

            assertEquals(List.of("alice"), fixture.service.snapshot().enrolled());
            assertTrue(fixture.service.snapshot().waitlist().isEmpty());
        }
    }

    @Test
    @DisplayName("concurrent drops promote the earliest waitlisted learners, in FIFO order, exactly once")
    void concurrentDropsPromoteInFifoOrder() throws Exception {
        for (int run = 0; run < REPETITIONS; run++) {
            ServiceFixture fixture = new ServiceFixture(CAPACITY);
            List<String> ids = registerLearners(fixture);
            ids.forEach(fixture.service::enroll); // sequential: fixes the queue order
            List<String> droppers = fixture.service.snapshot().enrolled();
            List<String> waitlistBefore = fixture.service.snapshot().waitlist();

            runConcurrently(droppers, fixture.service::drop);

            RosterSnapshot snapshot = fixture.service.snapshot();
            assertEquals(new HashSet<>(waitlistBefore.subList(0, CAPACITY)), new HashSet<>(snapshot.enrolled()));
            assertEquals(waitlistBefore.subList(CAPACITY, waitlistBefore.size()), snapshot.waitlist());
            assertTrue(Collections.disjoint(droppers, snapshot.enrolled()));
            assertNoDuplicatesAcrossRoster(snapshot);
        }
    }

    @Test
    @DisplayName("mixed concurrent enrolls and drops keep capacity and roster invariants")
    void mixedOperationsKeepInvariants() throws Exception {
        for (int run = 0; run < REPETITIONS; run++) {
            ServiceFixture fixture = new ServiceFixture(CAPACITY);
            List<String> ids = registerLearners(fixture);
            ids.subList(0, CAPACITY).forEach(fixture.service::enroll);
            List<String> tasks = new ArrayList<>(ids); // later learners enroll, early learners drop

            runConcurrently(tasks, id -> {
                if (ids.indexOf(id) < CAPACITY) {
                    fixture.service.drop(id);
                } else {
                    EnrollmentStatus ignored = fixture.service.enroll(id).status();
                }
            });

            RosterSnapshot snapshot = fixture.service.snapshot();
            assertTrue(snapshot.enrolled().size() <= CAPACITY);
            assertEquals(CAPACITY, snapshot.enrolled().size()); // 50 waiting learners always refill 10 seats
            assertNoDuplicatesAcrossRoster(snapshot);
        }
    }

    private static List<String> registerLearners(ServiceFixture fixture) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < LEARNER_COUNT; i++) {
            String id = "learner-" + i;
            fixture.learners.save(new Learner(id, Set.of(ServiceFixture.PREREQUISITE)));
            ids.add(id);
        }
        return ids;
    }

    /** Releases all tasks at the same instant to maximise contention. */
    private static void runConcurrently(List<String> ids, Consumer<String> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            CountDownLatch startSignal = new CountDownLatch(1);
            List<Future<Object>> futures = new ArrayList<>();
            for (String id : ids) {
                Callable<Object> task = () -> {
                    startSignal.await();
                    action.accept(id);
                    return null;
                };
                futures.add(pool.submit(task));
            }
            startSignal.countDown();
            for (Future<Object> future : futures) {
                future.get(10, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static void assertNoDuplicatesAcrossRoster(RosterSnapshot snapshot) {
        Set<String> all = new HashSet<>(snapshot.enrolled());
        all.addAll(snapshot.waitlist());
        assertEquals(snapshot.enrolled().size() + snapshot.waitlist().size(), all.size());
    }
}
