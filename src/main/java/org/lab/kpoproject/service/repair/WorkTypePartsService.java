package org.lab.kpoproject.service.repair;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.repair.WorkTypePartsInput;
import org.lab.kpoproject.dto.repair.WorkTypePartsResponse;
import org.lab.kpoproject.dto.repair.WorkTypePartsResponse.PartRequirement;
import org.lab.kpoproject.entity.WorkType;
import org.lab.kpoproject.repository.PartRepository;
import org.lab.kpoproject.repository.WorkTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkTypePartsService {

    private final WorkTypeRepository workTypes;
    private final PartRepository parts;

    public WorkTypePartsResponse get(final String code) {
        final WorkType workType = workTypes
                .findWithPartRequirements(List.of(code)).stream()
                .findFirst()
                .orElseThrow(EntityNotFoundException::new);
        return toResponse(workType);
    }

    @Transactional
    public WorkTypePartsResponse replace(
            final String code, final WorkTypePartsInput input) {
        final WorkType workType = workTypes.findForUpdate(code)
                .orElseThrow(EntityNotFoundException::new);
        final var quantities = RepairAssignmentPlan.partQuantities(
                input.getParts());
        final var knownParts = parts.findAllById(quantities.keySet());
        if (knownParts.size() != quantities.size()) {
            throw new EntityNotFoundException("Part not found");
        }
        // Remove the previous rows before inserting the same part IDs.
        workType.getPartRequirements().clear();
        workTypes.flush();
        workType.configureParts(quantities);
        return toResponse(workType);
    }

    private WorkTypePartsResponse toResponse(final WorkType workType) {
        final var requirements = workType.getPartRequirements().stream()
                .map(part -> new PartRequirement(
                        part.getPartId(), part.getQuantity()))
                .toList();
        return new WorkTypePartsResponse(
                workType.getCode(), workType.isPartsConfigured(), requirements);
    }
}
