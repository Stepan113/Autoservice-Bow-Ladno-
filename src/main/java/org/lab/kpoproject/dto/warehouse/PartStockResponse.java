package org.lab.kpoproject.dto.warehouse;

import org.lab.kpoproject.entity.Part;

public record PartStockResponse(
        String id, String sku, String name, int quantity) {

    public static PartStockResponse from(final Part part) {
        return new PartStockResponse(
                part.getId(), part.getSku(), part.getName(),
                part.getQuantity());
    }
}
