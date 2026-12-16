package org.lab.kpoproject.service;

import org.springframework.data.domain.PageRequest;

final class Pagination {

    private Pagination() {
    }

    static PageRequest of(final int page, final int size) {
        if (page < 0 || size < 1 || size > 100 ||
                (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        return PageRequest.of(page, size);
    }
}
