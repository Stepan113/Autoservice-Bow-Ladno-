package org.lab.kpoproject.mapper;

import org.lab.kpoproject.dto.repair.RepairAssignmentResponse;
import org.lab.kpoproject.dto.repair.RepairPartResponse;
import org.lab.kpoproject.dto.repair.RepairWorkResponse;
import org.lab.kpoproject.dto.repair.WorkTypeResponse;
import org.lab.kpoproject.entity.RepairPartAssignment;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairWork;
import org.lab.kpoproject.entity.WorkType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface RepairAssignmentMapper {

    @Mapping(target = "repairRequestId", source = "id")
    RepairAssignmentResponse toDto(RepairRequest request);

    @Mapping(target = "workCode", source = "workType.code")
    @Mapping(target = "name", source = "workType.name")
    RepairWorkResponse toDto(RepairWork work);

    @Mapping(target = "partId", source = "part.id")
    @Mapping(target = "sku", source = "part.sku")
    @Mapping(target = "name", source = "part.name")
    RepairPartResponse toDto(RepairPartAssignment assignment);

    WorkTypeResponse toDto(WorkType workType);
}
