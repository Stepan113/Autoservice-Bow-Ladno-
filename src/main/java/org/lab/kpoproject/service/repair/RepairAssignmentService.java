package org.lab.kpoproject.service.repair;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.repair.RepairAssignmentInput;
import org.lab.kpoproject.dto.repair.RepairAssignmentResponse;
import org.lab.kpoproject.dto.repair.WorkTypeResponse;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairWork;
import org.lab.kpoproject.entity.WorkType;
import org.lab.kpoproject.exception.RepairConflictException;
import org.lab.kpoproject.mapper.RepairAssignmentMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.repository.WorkTypeRepository;
import org.lab.kpoproject.service.warehouse.RepairStockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairAssignmentService {

    private final RepairRequestRepository requests;
    private final WorkTypeRepository workTypes;
    private final RepairStockService stock;
    private final RepairAssignmentMapper mapper;

    public List<WorkTypeResponse> listWorkTypes() {
        return workTypes.findAllByOrderByCodeAsc().stream()
                .map(mapper::toDto)
                .toList();
    }

    public RepairAssignmentResponse getAssignments(final String id) {
        final RepairRequest request = requests.findById(id)
                .orElseThrow(EntityNotFoundException::new);
        return mapper.toDto(request);
    }

    @Transactional
    public RepairAssignmentResponse replace(
            final String id, final RepairAssignmentInput input) {
        final RepairRequest request = findOpenRequest(id);
        final RepairAssignmentPlan plan = RepairAssignmentPlan.from(input);
        final var codes = plan.works().keySet();
        final var types = indexWorkTypes(
                workTypes.findAllById(codes), codes.size());
        return replace(request, plan, types);
    }

    @Transactional
    public RepairAssignmentResponse replaceAutomatically(
            final String id, final List<String> workCodes) {
        final RepairRequest request = findOpenRequest(id);
        if (Set.copyOf(workCodes).size() != workCodes.size()) {
            throw new IllegalArgumentException("Duplicate work type");
        }
        final List<WorkType> selected = workCodes.isEmpty() ? List.of() :
                workTypes.findWithPartRequirements(workCodes);
        final var types = indexWorkTypes(selected, workCodes.size());
        final var plan = RepairAssignmentPlan.fromConfiguredWorkTypes(
                workCodes, types);
        return replace(request, plan, types);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void returnUnusedParts(final RepairRequest request) {
        if (request.getStatus().isOpen()) {
            stock.adjust(RepairAssignmentPlan.totals(request), Map.of());
            request.getWorks().forEach(work -> work.getParts().clear());
        }
    }

    private RepairRequest findOpenRequest(final String id) {
        final RepairRequest request = requests.findForUpdate(id)
                .orElseThrow(EntityNotFoundException::new);
        if (!request.getStatus().isOpen()) {
            throw new RepairConflictException(
                    "Назначения можно изменить только в открытой заявке");
        }
        return request;
    }

    private RepairAssignmentResponse replace(
            final RepairRequest request,
            final RepairAssignmentPlan plan,
            final Map<String, WorkType> types) {
        final var partsById = stock.adjust(
                RepairAssignmentPlan.totals(request), plan.totals());
        replaceWorks(request, plan, types, partsById);
        request.setUpdatedAt(Instant.now());
        return mapper.toDto(request);
    }

    private void replaceWorks(
            final RepairRequest request,
            final RepairAssignmentPlan plan,
            final Map<String, WorkType> types,
            final Map<String, Part> parts) {
        if (!request.getWorks().isEmpty()) {
            request.getWorks().clear();
            // Remove the old rows before adding the same work types again.
            requests.flush();
        }
        plan.works().forEach((code, assignments) -> {
            final RepairWork work = request.addWork(types.get(code));
            assignments.forEach((partId, quantity) ->
                    work.addPart(parts.get(partId), quantity));
        });
    }

    private Map<String, WorkType> indexWorkTypes(
            final List<WorkType> types, final int expectedCount) {
        final var result = types.stream()
                .collect(Collectors.toMap(
                        WorkType::getCode, Function.identity()));
        if (result.size() != expectedCount) {
            throw new EntityNotFoundException("Work type not found");
        }
        return result;
    }
}
