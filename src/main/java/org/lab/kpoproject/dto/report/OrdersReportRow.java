package org.lab.kpoproject.dto.report;

import org.jspecify.annotations.Nullable;
import org.lab.kpoproject.entity.RepairRequestStatus;

import java.time.Instant;

public record OrdersReportRow(
        String id,
        Instant createdAt,
        Instant updatedAt,
        RepairRequestStatus status,
        String vehicle,
        @Nullable String ownerFio) {
}
