package org.lab.kpoproject.dto.warehouse;

import lombok.Data;

@Data
public class PurchaseRequestItemResponse {

    private String partId;
    private String sku;
    private String name;
    private int quantity;
}
