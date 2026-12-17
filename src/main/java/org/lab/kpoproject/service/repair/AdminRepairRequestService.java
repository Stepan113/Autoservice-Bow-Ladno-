package org.lab.kpoproject.service.repair;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.lab.kpoproject.dto.repair.AdminRepairRequestInput;
import org.lab.kpoproject.dto.repair.AdminRepairRequestResponse;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.event.RepairStatusChanged;
import org.lab.kpoproject.exception.InvalidRepairStatusTransitionException;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminRepairRequestService {

    private final RepairRequestRepository requests;
    private final RepairAssignmentService assignments;
    private final ApplicationEventPublisher events;

    public Page<AdminRepairRequestResponse> getPage(
            final @Nullable RepairRequestStatus status,
            final @Nullable String ownerId,
            final int page,
            final int size) {
        return requests.findForAdmin(
                        status, ownerId, RepairRequestPagination.of(page, size))
                .map(RepairRequestMapper::toAdminDto);
    }

    public AdminRepairRequestResponse getById(final String id) {
        final RepairRequest request = requests.findById(id)
                .orElseThrow(EntityNotFoundException::new);
        return RepairRequestMapper.toAdminDto(request);
    }

    @Transactional
    public AdminRepairRequestResponse update(
            final String id, final AdminRepairRequestInput input) {
        final RepairRequest request = lockRequest(id);
        final RepairRequestStatus current = request.getStatus();
        final RepairRequestStatus next = input.getStatus();
        if (!current.canChangeTo(next)) {
            throw new InvalidRepairStatusTransitionException(current, next);
        }
        if (next == RepairRequestStatus.CANCELLED) {
            assignments.returnUnusedParts(request);
        }
        RepairRequestMapper.update(input, request);
        request.setStatus(next);
        request.setUpdatedAt(Instant.now());
        if (current != next && request.getOwner() != null) {
            events.publishEvent(new RepairStatusChanged(
                    id, request.getOwner().getEmail(), next));
        }
        return RepairRequestMapper.toAdminDto(request);
    }

    @Transactional
    public void delete(final String id) {
        final RepairRequest request = lockRequest(id);
        assignments.returnUnusedParts(request);
        requests.delete(request);
    }

    private RepairRequest lockRequest(final String id) {
        return requests.findForUpdate(id)
                .orElseThrow(EntityNotFoundException::new);
    }
}
