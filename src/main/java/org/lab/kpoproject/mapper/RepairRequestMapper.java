package org.lab.kpoproject.mapper;

import org.lab.kpoproject.dto.repair.AdminRepairRequestResponse;
import org.lab.kpoproject.dto.repair.RepairRequestInput;
import org.lab.kpoproject.dto.repair.RepairRequestResponse;
import org.lab.kpoproject.dto.report.OrdersReportRow;
import org.lab.kpoproject.entity.RepairRequest;

public final class RepairRequestMapper {

    private RepairRequestMapper() {
    }

    public static RepairRequestResponse toDto(final RepairRequest request) {
        return new RepairRequestResponse(
                request.getId(), request.getVehicle(), request.getDescription(),
                request.getStatus(), request.getCreatedAt(),
                request.getUpdatedAt());
    }

    public static AdminRepairRequestResponse toAdminDto(
            final RepairRequest request) {
        final var owner = request.getOwner();
        return new AdminRepairRequestResponse(
                request.getId(), request.getVehicle(), request.getDescription(),
                request.getStatus(), request.getCreatedAt(),
                request.getUpdatedAt(), owner == null ? null : owner.getId(),
                owner == null ? null : owner.getFio(),
                owner == null ? null : owner.getEmail());
    }

    public static void update(
            final RepairRequestInput input, final RepairRequest request) {
        request.setVehicle(input.getVehicle());
        request.setDescription(input.getDescription());
    }

    public static OrdersReportRow toReportRow(final RepairRequest request) {
        final var owner = request.getOwner();
        return new OrdersReportRow(
                request.getId(), request.getCreatedAt(), request.getUpdatedAt(),
                request.getStatus(), request.getVehicle(),
                owner == null ? null : owner.getFio());
    }
}
