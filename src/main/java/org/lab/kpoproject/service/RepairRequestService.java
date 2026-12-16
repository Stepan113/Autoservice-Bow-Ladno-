package org.lab.kpoproject.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.lab.kpoproject.dto.RepairRequestInput;
import org.lab.kpoproject.dto.RepairRequestResponse;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.User;
import org.lab.kpoproject.exception.TokenIsntValidException;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.lab.kpoproject.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairRequestService {

    private static final Sort NEWEST_FIRST =
            Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final RepairRequestRepository requests;
    private final UserRepository users;
    private final RepairRequestMapper mapper;

    @Transactional
    public RepairRequestResponse create(
            final User principal, final RepairRequestInput input) {
        final User owner = lockOwner(principal);
        final Instant now = Instant.now();
        final RepairRequest request = new RepairRequest();
        request.setOwner(owner);
        request.setCreatedAt(now);
        request.setUpdatedAt(now);
        mapper.update(input, request);
        return mapper.toDto(requests.save(request));
    }

    public Page<RepairRequestResponse> getPage(
            final User principal, final int page, final int size) {
        if (page < 0 || size < 1 || size > 100 ||
                (long) page * size > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        final PageRequest pageable = PageRequest.of(page, size, NEWEST_FIRST);
        return requests.findAllByOwnerId(principal.getId(), pageable)
                .map(mapper::toDto);
    }

    public RepairRequestResponse getById(
            final User principal, final String id) {
        return mapper.toDto(findOwnRequest(principal.getId(), id));
    }

    @Transactional
    public RepairRequestResponse update(
            final User principal, final String id,
            final RepairRequestInput input) {
        final RepairRequest request = lockOwnRequest(principal, id);
        mapper.update(input, request);
        request.setUpdatedAt(Instant.now());
        return mapper.toDto(request);
    }

    @Transactional
    public void delete(final User principal, final String id) {
        requests.delete(lockOwnRequest(principal, id));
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
