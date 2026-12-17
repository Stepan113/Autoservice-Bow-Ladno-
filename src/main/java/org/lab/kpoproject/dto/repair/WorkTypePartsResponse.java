package org.lab.kpoproject.dto.repair;

import java.util.List;

public record WorkTypePartsResponse(
        String workCode, boolean configured, List<PartRequirement> parts) {

    public record PartRequirement(String partId, int quantity) {
    }
}
