package org.lab.kpoproject.dto.warehouse;

import org.lab.kpoproject.entity.PurchaseRequestItem;

public record PurchaseRequestItemResponse(
        String partId, String sku, String name, int quantity) {

    static PurchaseRequestItemResponse from(final PurchaseRequestItem item) {
        final var part = item.getPart();
        return new PurchaseRequestItemResponse(part.getId(), part.getSku(),
                part.getName(), item.getQuantity());
    }
}
