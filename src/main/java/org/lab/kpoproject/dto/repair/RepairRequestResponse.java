package org.lab.kpoproject.dto.repair;

import lombok.Data;
import org.lab.kpoproject.entity.RepairRequestStatus;

import java.time.Instant;

@Data
public class RepairRequestResponse {

    private String id;
    private String vehicle;
    private String description;
    private RepairRequestStatus status;
    private Instant createdAt;
    private Instant updatedAt;
}
