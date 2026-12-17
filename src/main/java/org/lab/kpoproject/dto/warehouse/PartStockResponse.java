package org.lab.kpoproject.dto.warehouse;

import lombok.Data;

@Data
public class PartStockResponse {

    private String id;
    private String sku;
    private String name;
    private int quantity;
}
