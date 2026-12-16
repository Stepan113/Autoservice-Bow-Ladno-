package org.lab.kpoproject.mapper;

import org.lab.kpoproject.dto.RepairRequestInput;
import org.lab.kpoproject.dto.RepairRequestResponse;
import org.lab.kpoproject.entity.RepairRequest;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface RepairRequestMapper {

    RepairRequestResponse toDto(RepairRequest request);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "vehicle", source = "vehicle")
    @Mapping(target = "description", source = "description")
    void update(RepairRequestInput input, @MappingTarget RepairRequest request);
}
