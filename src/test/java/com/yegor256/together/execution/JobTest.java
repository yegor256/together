/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.together.execution;

import com.yegor256.TogetherFailure;
import com.yegor256.together.support.Shutdown;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Test case for {@link Job}.
 *
 * @since 1.0
 */
final class JobTest {

    @Test
    void executesAction() throws Exception {
        final Job<Integer> job = new Job<>(
            new CountDownLatch(0),
            3,
            thread -> thread * 2
        );
        final List<Integer> results = new ArrayList<>(1);
        job.call().complete(0, results);
        MatcherAssert.assertThat(
            "must execute action result",
            results,
            Matchers.contains(6)
        );
    }

    @Test
    @SuppressWarnings({"PMD.UnitTestContainsTooManyAsserts", "PMD.CloseResource"})
    void waitsForLatchBeforeExecution() throws Exception {
        final CountDownLatch latch = new CountDownLatch(1);
        final ExecutorService service = Executors.newSingleThreadExecutor();
        try {
            final Future<Execution<Integer>> future = service.submit(
                new Job<>(latch, 3, thread -> thread * 2)
            );
            MatcherAssert.assertThat(
                "must wait for latch release",
                future.isDone(),
                Matchers.is(false)
            );
            latch.countDown();
            final List<Integer> results = new ArrayList<>(1);
            future.get().complete(0, results);
            MatcherAssert.assertThat(
                "must execute after latch release",
                results,
                Matchers.contains(6)
            );
        } finally {
            new Shutdown(service).finish();
        }
    }

    @Test
    void capturesFailureWithDurationOnWorker() throws Exception {
        final TogetherFailure failure = Assertions.assertThrows(
            TogetherFailure.class,
            () -> new Job<Integer>(
                new CountDownLatch(0),
                4,
                thread -> {
                    TimeUnit.MILLISECONDS.sleep(50L);
                    throw new IllegalStateException("boom");
                }
            ).call().complete(1, new ArrayList<>(1)),
            "must capture action failure inside execution"
        );
        MatcherAssert.assertThat(
            "must preserve thread, round, and worker duration",
            failure.happenedInRound(1)
                && failure.happenedInThread(4)
                && failure.lastedAtLeast(40L, TimeUnit.MILLISECONDS),
            Matchers.is(true)
        );
    }

    @Test
    void capturesErrorWithDurationOnWorker() throws Exception {
        final AssertionError error = new AssertionError("broken");
        final TogetherFailure failure = Assertions.assertThrows(
            TogetherFailure.class,
            () -> new Job<Integer>(
                new CountDownLatch(0),
                2,
                thread -> {
                    TimeUnit.MILLISECONDS.sleep(50L);
                    throw error;
                }
            ).call().complete(3, new ArrayList<>(1)),
            "must capture action error inside execution"
        );
        MatcherAssert.assertThat(
            "must preserve error cause and worker duration",
            error.equals(failure.getCause())
                && failure.happenedInRound(3)
                && failure.happenedInThread(2)
                && failure.lastedAtLeast(40L, TimeUnit.MILLISECONDS),
            Matchers.is(true)
        );
    }
}
