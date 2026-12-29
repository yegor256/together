/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import com.yegor256.together.failure.FailureContext;
import com.yegor256.together.failure.FailureKind;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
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
            TogetherFailureTest.roundTrip(false).getMessage(),
            Matchers.equalTo("Round #2 failed in thread #7 after 15ms: boom")
        );
    }

    @Test
    void keepsCauseAfterSerialization() throws Exception {
        MatcherAssert.assertThat(
            "must keep the cause after a serialization round trip",
            TogetherFailureTest.roundTrip(false).getCause().getMessage(),
            Matchers.equalTo(TogetherFailureTest.TEXT)
        );
    }

    @Test
    void keepsDiagnosticsAfterSerialization() throws Exception {
        final TogetherFailure failure = TogetherFailureTest.roundTrip(true);
        MatcherAssert.assertThat(
            "must keep round, thread, duration and timeout after a serialization round trip",
            failure.causedByTimeout()
                && failure.happenedInRound(2)
                && failure.happenedInThread(7)
                && failure.lastedAtLeast(15L, TimeUnit.MILLISECONDS),
            Matchers.is(true)
        );
    }

    private static TogetherFailure roundTrip(final boolean timeout)
        throws IOException, ClassNotFoundException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(
                new TogetherFailure(
                    TogetherFailureTest.CONTEXT,
                    new FailureKind(timeout, TogetherFailureTest.TEXT),
                    new IllegalStateException(TogetherFailureTest.TEXT)
                )
            );
        }
        try (
            ObjectInputStream input = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray())
            )
        ) {
            return (TogetherFailure) input.readObject();
        }
    }
}
