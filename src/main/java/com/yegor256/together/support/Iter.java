/*
 * SPDX-FileCopyrightText: Copyright (c) 2024-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.together.support;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Iterator with informative {@link #toString()}.
 *
 * @param <T> Type of result
 * @since 1.0
 */
public final class Iter<T> implements Iterator<T> {

    /**
     * Items.
     */
    private final List<T> items;

    /**
     * Current position.
     */
    private int position;

    /**
     * Ctor.
     *
     * @param all Items
     */
    public Iter(final Collection<T> all) {
        this.items = new ArrayList<>(all);
        this.position = 0;
    }

    @Override
    public boolean hasNext() {
        return this.position < this.items.size();
    }

    @Override
    public T next() {
        if (!this.hasNext()) {
            throw new NoSuchElementException("There are no more items");
        }
        this.position = this.position + 1;
        return this.items.get(this.position - 1);
    }

    @Override
    public String toString() {
        return this.items.toString();
    }
}
