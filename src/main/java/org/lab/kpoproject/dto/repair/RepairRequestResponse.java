package org.lab.kpoproject.dto.repair;

import org.lab.kpoproject.entity.RepairRequestStatus;

import java.time.Instant;

public record RepairRequestResponse(
        String id, String vehicle, String description,
        RepairRequestStatus status, Instant createdAt, Instant updatedAt) {
}
