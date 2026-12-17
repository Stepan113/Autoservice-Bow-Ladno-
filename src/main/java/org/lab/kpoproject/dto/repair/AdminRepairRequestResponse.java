package org.lab.kpoproject.dto.repair;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.lab.kpoproject.entity.RepairRequestStatus;

import java.time.Instant;

@Getter
@AllArgsConstructor
public final class AdminRepairRequestResponse {

    private final String id;
    private final String vehicle;
    private final String description;
    private final RepairRequestStatus status;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final @Nullable String ownerId;
    private final @Nullable String ownerFio;
    private final @Nullable String ownerEmail;
}
