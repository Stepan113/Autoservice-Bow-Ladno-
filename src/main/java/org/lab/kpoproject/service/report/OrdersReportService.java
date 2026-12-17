package org.lab.kpoproject.service.report;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.lab.kpoproject.dto.report.OrdersReportRow;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrdersReportService {

    private static final int MAX_ROWS = 1000;
    private static final Sort NEWEST_FIRST =
            Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final RepairRequestRepository requests;
    private final RepairRequestMapper mapper;

    public List<OrdersReportRow> rows(
            final @Nullable Instant from, final @Nullable Instant to,
            final int limit) {
        if (limit < 1 || limit > MAX_ROWS) {
            throw new IllegalArgumentException("Invalid report limit");
        }
        final var page = PageRequest.of(0, limit, NEWEST_FIRST);
        final var selected = selectRequests(from, to, page);
        return selected.stream().map(mapper::toReportRow).toList();
    }

    private List<RepairRequest> selectRequests(
            final @Nullable Instant from, final @Nullable Instant to,
            final PageRequest page) {
        if (from == null && to == null) {
            return requests.findForReport(page);
        }
        if (from == null || to == null || !from.isBefore(to)) {
            throw new IllegalArgumentException("Invalid report period");
        }
        return requests.findForReportBetween(from, to, page);
    }
}
