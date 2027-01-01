/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Serialization round trip of a failure.
 *
 * @since 1.0
 */
final class RoundTrip {

    /**
     * Failure to serialize.
     */
    private final TogetherFailure origin;

    /**
     * Ctor.
     *
     * @param failure Failure to serialize
     */
    RoundTrip(final TogetherFailure failure) {
        this.origin = failure;
    }

    /**
     * The failure read back from its serialized form.
     *
     * @return Deserialized failure
     * @throws IOException If serialization fails
     * @throws ClassNotFoundException If a serialized class is absent
     */
    TogetherFailure restored() throws IOException, ClassNotFoundException {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes)) {
            output.writeObject(this.origin);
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
