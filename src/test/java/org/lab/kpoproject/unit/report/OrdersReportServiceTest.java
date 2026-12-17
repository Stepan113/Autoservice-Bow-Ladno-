package org.lab.kpoproject.unit.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.lab.kpoproject.dto.report.OrdersReportRow;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.service.report.OrdersReportService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OrdersReportServiceTest {

    private static final Instant FROM = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-02-01T00:00:00Z");
    private static final Sort SORT =
            Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final RepairRequestRepository requests =
            mock(RepairRequestRepository.class);
    private final RepairRequestMapper mapper = mock(RepairRequestMapper.class);
    private final OrdersReportService service =
            new OrdersReportService(requests, mapper);

    @Test
    void latestReportRequestsNewestRowsWithMaximumAllowedLimit() {
        final var page = PageRequest.of(0, 1000, SORT);
        final var request = new RepairRequest();
        final var row = new OrdersReportRow("id", FROM, TO,
                RepairRequestStatus.NEW, "Lada", null);
        when(requests.findForReport(page)).thenReturn(List.of(request));
        when(mapper.toReportRow(request)).thenReturn(row);

        assertThat(service.rows(null, null, 1000)).containsExactly(row);
    }

    @Test
    void dateRangePassesBothBoundsToQuery() {
        final var page = PageRequest.of(0, 1, SORT);

        assertThat(service.rows(FROM, TO, 1)).isEmpty();
        verify(requests).findForReportBetween(FROM, TO, page);
    }

    @ParameterizedTest
    @MethodSource("invalidPeriods")
    void incompleteEqualOrInvertedDatesDoNotQueryDatabase(
            final Instant from, final Instant to) {
        assertThatThrownBy(() -> service.rows(from, to, 10))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(requests);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 1001})
    void invalidLimitDoesNotQueryDatabase(final int limit) {
        assertThatThrownBy(() -> service.rows(null, null, limit))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(requests);
    }

    private static Stream<Arguments> invalidPeriods() {
        return Stream.of(Arguments.of(null, TO), Arguments.of(FROM, null),
                Arguments.of(FROM, FROM), Arguments.of(TO, FROM));
    }
}
