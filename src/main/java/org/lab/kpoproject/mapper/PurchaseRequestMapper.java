package org.lab.kpoproject.mapper;

import org.lab.kpoproject.dto.warehouse.PurchaseRequestItemResponse;
import org.lab.kpoproject.dto.warehouse.PurchaseRequestResponse;
import org.lab.kpoproject.entity.PurchaseRequest;
import org.lab.kpoproject.entity.PurchaseRequestItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PurchaseRequestMapper {

    PurchaseRequestResponse toDto(PurchaseRequest request);

    @Mapping(target = "partId", source = "part.id")
    @Mapping(target = "sku", source = "part.sku")
    @Mapping(target = "name", source = "part.name")
    PurchaseRequestItemResponse toDto(PurchaseRequestItem item);
}
