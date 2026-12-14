/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.together.race;

import com.yegor256.Together;
import com.yegor256.TogetherFailure;
import java.util.concurrent.TimeUnit;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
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
    void returnsTimeoutWhileAWorkerWaitsForTheMonitor() {
        final Object monitor = new Object();
        final long start = System.nanoTime();
        final TogetherFailure failure;
        synchronized (monitor) {
            failure = Assertions.assertThrows(
                TogetherFailure.class,
                () -> new Together<Integer>(
                    1,
                    thread -> {
                        synchronized (monitor) {
                            return thread;
                        }
                    }
                ).withTimeout(2_000L, TimeUnit.MILLISECONDS).asList(),
                "must fail by timeout, not by a shutdown that never ends"
            );
        }
        final boolean timedout = failure.causedByTimeout();
        final long took = TimeUnit.NANOSECONDS.toMillis(
            System.nanoTime() - start
        );
        MatcherAssert.assertThat(
            String.format(
                "must fail by timeout quickly (timeout=%b, %d ms)",
                timedout, took
            ),
            timedout && took < 15_000L,
            Matchers.is(true)
        );
    }
}
