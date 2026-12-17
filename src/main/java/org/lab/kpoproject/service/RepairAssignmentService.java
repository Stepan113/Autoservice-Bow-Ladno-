package org.lab.kpoproject.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.RepairAssignmentInput;
import org.lab.kpoproject.dto.RepairAssignmentResponse;
import org.lab.kpoproject.dto.WorkTypeResponse;
import org.lab.kpoproject.entity.Part;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairWork;
import org.lab.kpoproject.entity.WorkType;
import org.lab.kpoproject.exception.RepairConflictException;
import org.lab.kpoproject.mapper.RepairAssignmentMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.repository.WorkTypeRepository;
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
        final RepairRequest request = requests.findForUpdate(id)
                .orElseThrow(EntityNotFoundException::new);
        if (!request.getStatus().isOpen()) {
            throw new RepairConflictException(
                    "Назначения можно изменить только в открытой заявке");
        }
        final RepairAssignmentPlan plan = RepairAssignmentPlan.from(input);
        final var workTypeByCode = findWorkTypes(plan.works().keySet());
        final var partsById = stock.adjust(
                RepairAssignmentPlan.totals(request), plan.totals());
        replaceWorks(request, plan, workTypeByCode, partsById);
        request.setUpdatedAt(Instant.now());
        return mapper.toDto(request);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void returnUnusedParts(final RepairRequest request) {
        if (request.getStatus().isOpen()) {
            stock.adjust(RepairAssignmentPlan.totals(request), Map.of());
            request.getWorks().forEach(work -> work.getParts().clear());
        }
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

    private Map<String, WorkType> findWorkTypes(final Set<String> codes) {
        final var result = workTypes.findAllById(codes).stream()
                .collect(Collectors.toMap(
                        WorkType::getCode, Function.identity()));
        if (result.size() != codes.size()) {
            throw new EntityNotFoundException("Work type not found");
        }
        return result;
    }
}
