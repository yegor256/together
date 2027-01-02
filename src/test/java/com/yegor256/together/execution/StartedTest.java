/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.together.execution;

import com.yegor256.TogetherFailure;
import com.yegor256.together.policy.Deadline;
import com.yegor256.together.support.Shutdown;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Test case for {@link Started}.
 *
 * @since 1.0
 */
@SuppressWarnings("PMD.UnnecessaryLocalRule")
final class StartedTest {

    @Test
    void failsWhenTimedOut() {
        final Started<Integer> started = new Started<>(
            new CountDownLatch(1),
            new ExecutorCompletionService<>(Executors.newSingleThreadExecutor()),
            new HashMap<>()
        );
        started.start();
        final TogetherFailure failure = Assertions.assertThrows(
            TogetherFailure.class,
            () -> started.next(0, new Deadline(1L, TimeUnit.MILLISECONDS), 0),
            "must fail on timeout"
        );
        MatcherAssert.assertThat(
            "must mark timeout",
            failure.causedByTimeout(),
            Matchers.is(true)
        );
    }

    @Test
    void excludesCollectorDelayFromImmediateFailureDuration() throws Exception {
        MatcherAssert.assertThat(
            "must not include collector pause in worker failure duration",
            StartedTest.failWithDelay(0L, 100L)
                .lastedAtLeast(50L, TimeUnit.MILLISECONDS),
            Matchers.is(false)
        );
    }

    @Test
    void capturesWorkerDurationWithoutCollectorDelay() throws Exception {
        final TogetherFailure failure = StartedTest.failWithDelay(60L, 300L);
        MatcherAssert.assertThat(
            "must report worker work while excluding collector delay",
            failure.lastedAtLeast(40L, TimeUnit.MILLISECONDS)
                && !failure.lastedAtLeast(250L, TimeUnit.MILLISECONDS),
            Matchers.is(true)
        );
    }

    @Test
    void preservesFailureDetailsAfterCollectorDelay() throws Exception {
        final TogetherFailure failure = StartedTest.failWithDelay(0L, 100L);
        MatcherAssert.assertThat(
            "must preserve round, thread, and root cause after collector delay",
            failure.happenedInRound(2)
                && failure.happenedInThread(0)
                && "boom".equals(failure.getCause().getMessage()),
            Matchers.is(true)
        );
    }

    @Test
    @SuppressWarnings("PMD.CloseResource")
    void keepsCollectorClockForTimeoutDuration() {
        final ExecutorService service = Executors.newSingleThreadExecutor();
        try {
            final CountDownLatch latch = new CountDownLatch(1);
            final Started<Integer> started = new Started<>(
                latch,
                new ExecutorCompletionService<>(service),
                new HashMap<>()
            );
            started.start();
            final TogetherFailure failure = Assertions.assertThrows(
                TogetherFailure.class,
                () -> started.next(
                    0, new Deadline(30L, TimeUnit.MILLISECONDS), 0
                ),
                "must fail on timeout"
            );
            MatcherAssert.assertThat(
                "must record collector clock duration for timeout",
                failure.causedByTimeout()
                    && failure.lastedAtLeast(20L, TimeUnit.MILLISECONDS),
                Matchers.is(true)
            );
        } finally {
            new Shutdown(service).finish();
        }
    }

    @SuppressWarnings("PMD.CloseResource")
    private static TogetherFailure failWithDelay(
        final long work, final long delay
    ) throws Exception {
        final CountDownLatch latch = new CountDownLatch(1);
        final ExecutorService service = Executors.newSingleThreadExecutor();
        try {
            final AtomicReference<Started<Integer>> ref =
                new AtomicReference<>();
            final BlockingQueue<Future<Execution<Integer>>> queue =
                new LinkedBlockingQueue<Future<Execution<Integer>>>() {
                    @Override
                    public Future<Execution<Integer>> take()
                        throws InterruptedException {
                        final Future<Execution<Integer>> done = super.take();
                        while (ref.get().elapsed() < delay) {
                            TimeUnit.MILLISECONDS.sleep(5L);
                        }
                        return done;
                    }
                };
            final ExecutorCompletionService<Execution<Integer>> completion =
                new ExecutorCompletionService<>(service, queue);
            final Map<Integer, Future<Execution<Integer>>> futures =
                new HashMap<>();
            futures.put(
                0,
                completion.submit(
                    new Job<>(
                        latch,
                        0,
                        thread -> {
                            if (work > 0L) {
                                TimeUnit.MILLISECONDS.sleep(work);
                            }
                            throw new IllegalStateException("boom");
                        }
                    )
                )
            );
            final Started<Integer> started =
                new Started<>(latch, completion, futures);
            ref.set(started);
            started.start();
            return Assertions.assertThrows(
                TogetherFailure.class,
                () -> started.next(2).complete(2, new ArrayList<>(1)),
                "must propagate worker failure"
            );
        } finally {
            new Shutdown(service).finish();
        }
    }
}
