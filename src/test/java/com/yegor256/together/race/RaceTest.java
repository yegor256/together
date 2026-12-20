/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.together.race;

import com.yegor256.Together;
import com.yegor256.TogetherFailure;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

/**
 * Test case for {@link Race}.
 *
 * @since 1.0
 */
final class RaceTest {

    @Test
    void runsConfiguredRace() {
        MatcherAssert.assertThat(
            "must execute all rounds",
            new Race<>(
                2,
                thread -> thread
            ).repeated(2).withTimeout(1L, TimeUnit.SECONDS).failFast().asList(),
            Matchers.contains(0, 1, 0, 1)
        );
    }

    @Test
    @SuppressWarnings("PMD.AvoidSynchronizedStatement")
    void returnsTimeoutWhileAWorkerWaitsForTheMonitor()
        throws InterruptedException {
        final Object monitor = new Object();
        final CountDownLatch entered = new CountDownLatch(1);
        final CountDownLatch done = new CountDownLatch(1);
        final AtomicReference<TogetherFailure> failure =
            new AtomicReference<>();
        final long start = System.nanoTime();
        final Thread caller;
        synchronized (monitor) {
            caller = new Thread(
                () -> {
                    try {
                        new Together<Integer>(
                            1,
                            thread -> {
                                entered.countDown();
                                synchronized (monitor) {
                                    return thread;
                                }
                            }
                        ).withTimeout(2L, TimeUnit.SECONDS).asList();
                    } catch (final TogetherFailure ex) {
                        failure.set(ex);
                    } finally {
                        done.countDown();
                    }
                }
            );
            caller.start();
            final boolean started =
                entered.await(2L, TimeUnit.SECONDS);
            final boolean running = done.getCount() == 1L;
            final boolean returned =
                started && done.await(15L, TimeUnit.SECONDS);
            final TogetherFailure thrown = failure.get();
            final boolean failed =
                thrown != null && thrown.causedByTimeout();
            final long took = TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - start
            );
            MatcherAssert.assertThat(
                String.format(
                    "must block in the action and fail by timeout quickly (started=%b, running=%b, returned=%b, timeout=%b, %d ms)",
                    started, running, returned, failed, took
                ),
                RaceTest.passed(started, running, returned, failed, took),
                Matchers.is(true)
            );
            caller.join();
        }
    }

    private static boolean passed(
        final boolean started, final boolean running,
        final boolean returned, final boolean failed, final long took
    ) {
        return RaceTest.both(started, running)
            && RaceTest.both(returned, failed)
            && took < 15_000L;
    }

    private static boolean both(final boolean left, final boolean right) {
        return left && right;
    }
}
