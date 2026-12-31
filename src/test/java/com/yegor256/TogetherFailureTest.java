/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import com.yegor256.together.failure.FailureContext;
import com.yegor256.together.failure.FailureKind;
import java.util.concurrent.TimeUnit;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

/**
 * Test case for {@link TogetherFailure}.
 *
 * @since 1.0
 */
final class TogetherFailureTest {

    /**
     * Error text.
     */
    private static final String TEXT = "boom";

    /**
     * Failure context.
     */
    private static final FailureContext CONTEXT =
        new FailureContext(2, 7, 15L);

    @Test
    void recognizesTimeout() {
        MatcherAssert.assertThat(
            "must recognize timeout",
            new TogetherFailure(
                TogetherFailureTest.CONTEXT,
                new FailureKind(
                    true, TogetherFailureTest.TEXT
                ),
                new IllegalStateException(TogetherFailureTest.TEXT)
            ).causedByTimeout(),
            Matchers.is(true)
        );
    }

    @Test
    void recognizesRound() {
        MatcherAssert.assertThat(
            "must recognize round",
            new TogetherFailure(
                TogetherFailureTest.CONTEXT,
                new FailureKind(
                    true, TogetherFailureTest.TEXT
                ),
                new IllegalStateException(TogetherFailureTest.TEXT)
            ).happenedInRound(2),
            Matchers.is(true)
        );
    }

    @Test
    void recognizesThread() {
        MatcherAssert.assertThat(
            "must recognize thread",
            new TogetherFailure(
                TogetherFailureTest.CONTEXT,
                new FailureKind(
                    true, TogetherFailureTest.TEXT
                ),
                new IllegalStateException(TogetherFailureTest.TEXT)
            ).happenedInThread(7),
            Matchers.is(true)
        );
    }

    @Test
    void comparesElapsedTime() {
        MatcherAssert.assertThat(
            "must compare elapsed time",
            new TogetherFailure(
                TogetherFailureTest.CONTEXT,
                new FailureKind(
                    true, TogetherFailureTest.TEXT
                ),
                new IllegalStateException(TogetherFailureTest.TEXT)
            ).lastedAtLeast(10L, TimeUnit.MILLISECONDS),
            Matchers.is(true)
        );
    }

    @Test
    void rejectsDifferentFailureLocation() {
        final TogetherFailure failure = new TogetherFailure(
            TogetherFailureTest.CONTEXT,
            new FailureKind(false, (String) null),
            new IllegalStateException(TogetherFailureTest.TEXT)
        );
        MatcherAssert.assertThat(
            "must reject different round and thread",
            failure.causedByTimeout()
                || failure.happenedInRound(3)
                || failure.happenedInThread(8)
                || failure.lastedAtLeast(16L, TimeUnit.MILLISECONDS),
            Matchers.is(false)
        );
    }

    @Test
    void keepsMessageAfterSerialization() throws Exception {
        MatcherAssert.assertThat(
            "must keep the message after a serialization round trip",
            new RoundTrip(
                new TogetherFailure(
                    new FailureContext(4, 9, 21L),
                    new FailureKind(false, "broken"),
                    new IllegalStateException("broken")
                )
            ).restored().getMessage(),
            Matchers.equalTo("Round #4 failed in thread #9 after 21ms: broken")
        );
    }

    @Test
    void keepsCauseAfterSerialization() throws Exception {
        MatcherAssert.assertThat(
            "must keep the cause after a serialization round trip",
            new RoundTrip(
                new TogetherFailure(
                    new FailureContext(1, 3, 8L),
                    new FailureKind(false, "crashed"),
                    new IllegalStateException("crashed")
                )
            ).restored().getCause().getMessage(),
            Matchers.equalTo("crashed")
        );
    }

    @Test
    void keepsTimeoutAfterSerialization() throws Exception {
        MatcherAssert.assertThat(
            "must keep the timeout flag after a serialization round trip",
            new RoundTrip(
                new TogetherFailure(
                    new FailureContext(6, 2, 30L),
                    new FailureKind(true, "late"),
                    new IllegalStateException("late")
                )
            ).restored().causedByTimeout(),
            Matchers.is(true)
        );
    }

    @Test
    void keepsRoundAfterSerialization() throws Exception {
        MatcherAssert.assertThat(
            "must keep the round after a serialization round trip",
            new RoundTrip(
                new TogetherFailure(
                    new FailureContext(5, 11, 40L),
                    new FailureKind(false, "lost"),
                    new IllegalStateException("lost")
                )
            ).restored().happenedInRound(5),
            Matchers.is(true)
        );
    }

    @Test
    void keepsThreadAfterSerialization() throws Exception {
        MatcherAssert.assertThat(
            "must keep the thread after a serialization round trip",
            new RoundTrip(
                new TogetherFailure(
                    new FailureContext(3, 13, 50L),
                    new FailureKind(false, "stuck"),
                    new IllegalStateException("stuck")
                )
            ).restored().happenedInThread(13),
            Matchers.is(true)
        );
    }

    @Test
    void keepsDurationAfterSerialization() throws Exception {
        MatcherAssert.assertThat(
            "must keep the duration after a serialization round trip",
            new RoundTrip(
                new TogetherFailure(
                    new FailureContext(8, 1, 75L),
                    new FailureKind(false, "slow"),
                    new IllegalStateException("slow")
                )
            ).restored().lastedAtLeast(75L, TimeUnit.MILLISECONDS),
            Matchers.is(true)
        );
    }
}
