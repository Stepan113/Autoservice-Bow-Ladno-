package org.lab.kpoproject.dto.repair;

import lombok.Data;

@Data
public class RepairPartResponse {

    private String partId;
    private String sku;
    private String name;
    private int quantity;
}
