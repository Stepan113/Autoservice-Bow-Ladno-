package org.lab.kpoproject.service.repair;

import org.lab.kpoproject.utils.Pagination;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

final class RepairRequestPagination {

    private static final Sort NEWEST_FIRST =
            Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private RepairRequestPagination() {
    }

    static PageRequest of(final int page, final int size) {
        return Pagination.of(page, size).withSort(NEWEST_FIRST);
    }
}
