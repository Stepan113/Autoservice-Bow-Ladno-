package org.lab.kpoproject.mapper;

import org.lab.kpoproject.dto.warehouse.PartStockResponse;
import org.lab.kpoproject.entity.Part;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PartMapper {

    PartStockResponse toDto(Part part);
}
