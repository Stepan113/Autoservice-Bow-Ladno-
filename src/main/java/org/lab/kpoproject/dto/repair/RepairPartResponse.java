package org.lab.kpoproject.dto.repair;

import org.lab.kpoproject.entity.RepairPartAssignment;

public record RepairPartResponse(
        String partId, String sku, String name, int quantity) {

    static RepairPartResponse from(final RepairPartAssignment assignment) {
        final var part = assignment.getPart();
        return new RepairPartResponse(part.getId(), part.getSku(),
                part.getName(), assignment.getQuantity());
    }
}
