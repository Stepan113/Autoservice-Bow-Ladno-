package org.lab.kpoproject.service.repair;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.repair.RepairRequestInput;
import org.lab.kpoproject.dto.repair.RepairRequestResponse;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairRequestService {

    private final RepairRequestRepository requests;
    private final UserRepository users;
    private final RepairAssignmentService assignments;

    @Transactional
    public RepairRequestResponse create(
            final User principal, final RepairRequestInput input) {
        final User owner = lockOwner(principal);
        final Instant now = Instant.now();
        final RepairRequest request = new RepairRequest();
        request.setOwner(owner);
        request.setCreatedAt(now);
        request.setUpdatedAt(now);
        RepairRequestMapper.update(input, request);
        return RepairRequestMapper.toDto(requests.save(request));
    }

    public Page<RepairRequestResponse> getPage(
            final User principal, final int page, final int size) {
        return requests.findAllByOwnerId(
                        principal.getId(),
                        RepairRequestPagination.of(page, size))
                .map(RepairRequestMapper::toDto);
    }

    public RepairRequestResponse getById(
            final User principal, final String id) {
        return RepairRequestMapper.toDto(findOwnRequest(principal.getId(), id));
    }

    @Transactional
    public RepairRequestResponse update(
            final User principal, final String id,
            final RepairRequestInput input) {
        final RepairRequest request = lockOwnRequest(principal, id);
        RepairRequestMapper.update(input, request);
        request.setUpdatedAt(Instant.now());
        return RepairRequestMapper.toDto(request);
    }

    @Transactional
    public void delete(final User principal, final String id) {
        final RepairRequest request = lockOwnRequest(principal, id);
        assignments.returnUnusedParts(request);
        requests.delete(request);
    }

    private RepairRequest findOwnRequest(
            final String ownerId, final String id) {
        return requests.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(EntityNotFoundException::new);
    }

    private RepairRequest lockOwnRequest(
            final User principal, final String id) {
        final User owner = lockOwner(principal);
        return requests.findForUpdateByIdAndOwnerId(id, owner.getId())
                .orElseThrow(EntityNotFoundException::new);
    }

    private User lockOwner(final User principal) {
        return users.findForUpdate(principal.getId())
                .filter(user -> user.getAuthVersion() ==
                        principal.getAuthVersion())
                .orElseThrow(() -> new TokenIsntValidException(
                        "Token is no longer valid"));
    }
}
