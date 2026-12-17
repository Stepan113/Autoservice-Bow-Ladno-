package org.lab.kpoproject.unit.validation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.lab.kpoproject.utils.Pagination;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaginationTest {

    @ParameterizedTest
    @CsvSource({"0, 1, 0", "2, 100, 200", "2147483647, 1, 2147483647"})
    void acceptsValidPages(
            final int page, final int size, final long offset) {
        final var result = Pagination.of(page, size);

        assertThat(result.getPageNumber()).isEqualTo(page);
        assertThat(result.getPageSize()).isEqualTo(size);
        assertThat(result.getOffset()).isEqualTo(offset);
    }

    @ParameterizedTest
    @CsvSource({"-1, 20", "0, 0", "0, 101", "2147483647, 2"})
    void rejectsNegativePageInvalidSizeAndOffsetOverflow(
            final int page, final int size) {
        assertThatThrownBy(() -> Pagination.of(page, size))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
