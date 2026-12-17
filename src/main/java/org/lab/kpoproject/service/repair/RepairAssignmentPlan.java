package org.lab.kpoproject.service.repair;

import org.lab.kpoproject.dto.repair.RepairAssignmentInput;
import org.lab.kpoproject.dto.repair.RepairWorkInput;
import org.lab.kpoproject.dto.warehouse.PartQuantityInput;
import org.lab.kpoproject.entity.RepairPartAssignment;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairWork;
import org.lab.kpoproject.entity.WorkType;
import org.lab.kpoproject.exception.RepairConflictException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

record RepairAssignmentPlan(Map<String, Map<String, Integer>> works) {

    static RepairAssignmentPlan from(final RepairAssignmentInput input) {
        final Map<String, Map<String, Integer>> works = new LinkedHashMap<>();
        for (final RepairWorkInput work : input.getWorks()) {
            if (works.containsKey(work.getWorkCode())) {
                throw new IllegalArgumentException("Duplicate work type");
            }
            works.put(work.getWorkCode(), partQuantities(work.getParts()));
        }
        return new RepairAssignmentPlan(works);
    }

    static RepairAssignmentPlan fromConfiguredWorkTypes(
            final List<String> codes, final Map<String, WorkType> types) {
        final Map<String, Map<String, Integer>> works = new LinkedHashMap<>();
        for (final String code : codes) {
            final WorkType type = types.get(code);
            if (!type.isPartsConfigured()) {
                throw new RepairConflictException(
                        "Не настроены детали для вида работ " + code);
            }
            final Map<String, Integer> quantities = new LinkedHashMap<>();
            type.getPartRequirements().forEach(part ->
                    quantities.put(part.getPartId(), part.getQuantity()));
            works.put(code, quantities);
        }
        return new RepairAssignmentPlan(works);
    }

    Map<String, Long> stockChanges(final RepairRequest request) {
        final Map<String, Long> changes = reservedQuantities(request);
        for (final var parts : works.values()) {
            parts.forEach((id, count) ->
                    changes.merge(id, -count.longValue(), Long::sum));
        }
        return changes;
    }

    static Map<String, Long> reservedQuantities(final RepairRequest request) {
        final Map<String, Long> quantities = new LinkedHashMap<>();
        for (final RepairWork work : request.getWorks()) {
            for (final RepairPartAssignment part : work.getParts()) {
                quantities.merge(part.getPart().getId(),
                        (long) part.getQuantity(), Long::sum);
            }
        }
        return quantities;
    }

    static Map<String, Integer> partQuantities(
            final List<PartQuantityInput> parts) {
        final Map<String, Integer> quantities = new LinkedHashMap<>();
        for (final PartQuantityInput part : parts) {
            final int count = part.getQuantity().intValueExact();
            if (quantities.putIfAbsent(part.getPartId(), count) != null) {
                throw new IllegalArgumentException("Duplicate part in work");
            }
        }
        return quantities;
    }
}
