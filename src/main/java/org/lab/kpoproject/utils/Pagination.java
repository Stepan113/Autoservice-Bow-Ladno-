package org.lab.kpoproject.utils;

import org.springframework.data.domain.PageRequest;

public final class Pagination {

    private Pagination() {
    }

    public static PageRequest of(final int page, final int size) {
        if (page < 0 || size < 1 || size > 100 ||
                (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        return PageRequest.of(page, size);
    }
}
