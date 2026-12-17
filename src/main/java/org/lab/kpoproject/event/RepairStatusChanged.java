package org.lab.kpoproject.event;

import org.lab.kpoproject.entity.RepairRequestStatus;

public record RepairStatusChanged(
        String requestId, String email, RepairRequestStatus status) {
}
