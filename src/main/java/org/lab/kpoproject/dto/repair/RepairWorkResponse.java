package org.lab.kpoproject.dto.repair;

import lombok.Data;

import java.util.List;

@Data
public class RepairWorkResponse {

    private String workCode;
    private String name;
    private List<RepairPartResponse> parts;
}
