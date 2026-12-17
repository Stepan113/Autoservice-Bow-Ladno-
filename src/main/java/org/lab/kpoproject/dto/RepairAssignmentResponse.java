package org.lab.kpoproject.dto;

import lombok.Data;

import java.util.List;

@Data
public class RepairAssignmentResponse {

    private String repairRequestId;
    private List<RepairWorkResponse> works;
}
