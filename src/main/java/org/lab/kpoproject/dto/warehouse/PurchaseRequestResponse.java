package org.lab.kpoproject.dto.warehouse;

import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
public class PurchaseRequestResponse {

    private String id;
    private Instant createdAt;
    private List<PurchaseRequestItemResponse> items;
}
