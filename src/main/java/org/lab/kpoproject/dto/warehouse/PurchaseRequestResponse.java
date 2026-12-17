package org.lab.kpoproject.dto.warehouse;

import org.lab.kpoproject.entity.PurchaseRequest;

import java.time.Instant;
import java.util.List;

public record PurchaseRequestResponse(
        String id, Instant createdAt, List<PurchaseRequestItemResponse> items) {

    public static PurchaseRequestResponse from(final PurchaseRequest request) {
        return new PurchaseRequestResponse(request.getId(),
                request.getCreatedAt(),
                request.getItems().stream()
                        .map(PurchaseRequestItemResponse::from)
                        .toList());
    }
}
