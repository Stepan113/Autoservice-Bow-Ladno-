package org.lab.kpoproject.dto.repair;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminRepairRequestResponse extends RepairRequestResponse {

    private String ownerId;
    private String ownerFio;
    private String ownerEmail;
}
