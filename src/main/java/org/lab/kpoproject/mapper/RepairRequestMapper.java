package org.lab.kpoproject.mapper;

import org.lab.kpoproject.dto.repair.AdminRepairRequestResponse;
import org.lab.kpoproject.dto.repair.RepairRequestInput;
import org.lab.kpoproject.dto.repair.RepairRequestResponse;
import org.lab.kpoproject.dto.report.OrdersReportRow;
import org.lab.kpoproject.entity.RepairRequest;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface RepairRequestMapper {

    RepairRequestResponse toDto(RepairRequest request);

    @Mapping(target = "ownerId", source = "owner.id")
    @Mapping(target = "ownerFio", source = "owner.fio")
    @Mapping(target = "ownerEmail", source = "owner.email")
    AdminRepairRequestResponse toAdminDto(RepairRequest request);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "vehicle", source = "vehicle")
    @Mapping(target = "description", source = "description")
    void update(RepairRequestInput input, @MappingTarget RepairRequest request);

    @Mapping(target = "ownerFio", source = "owner.fio")
    OrdersReportRow toReportRow(RepairRequest request);
}
