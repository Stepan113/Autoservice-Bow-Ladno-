package org.lab.kpoproject.dto.repair;

import org.lab.kpoproject.entity.RepairWork;

import java.util.List;

public record RepairWorkResponse(
        String workCode, String name, List<RepairPartResponse> parts) {

    static RepairWorkResponse from(final RepairWork work) {
        final var type = work.getWorkType();
        return new RepairWorkResponse(type.getCode(), type.getName(),
                work.getParts().stream().map(RepairPartResponse::from)
                        .toList());
    }
}
