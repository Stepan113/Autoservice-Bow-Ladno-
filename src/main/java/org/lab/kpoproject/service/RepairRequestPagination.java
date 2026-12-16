package org.lab.kpoproject.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

final class RepairRequestPagination {

    private static final Sort NEWEST_FIRST =
            Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private RepairRequestPagination() {
    }

    static PageRequest of(final int page, final int size) {
        if (page < 0 || size < 1 || size > 100 ||
                (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        return PageRequest.of(page, size, NEWEST_FIRST);
    }
}
