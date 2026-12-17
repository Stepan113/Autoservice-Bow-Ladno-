package org.lab.kpoproject.dto.repair;

import org.lab.kpoproject.entity.RepairRequest;

import java.util.List;

public record RepairAssignmentResponse(
        String repairRequestId, List<RepairWorkResponse> works) {

    public static RepairAssignmentResponse from(final RepairRequest request) {
        return new RepairAssignmentResponse(request.getId(),
                request.getWorks().stream().map(RepairWorkResponse::from)
                        .toList());
    }
}
