package org.lab.kpoproject.service;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.lab.kpoproject.dto.AdminRepairRequestResponse;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.lab.kpoproject.mapper.RepairRequestMapper;
import org.lab.kpoproject.repository.RepairRequestRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminRepairRequestService {

    private final RepairRequestRepository requests;
    private final RepairRequestMapper mapper;

    public Page<AdminRepairRequestResponse> getPage(
            final @Nullable RepairRequestStatus status,
            final @Nullable String ownerId,
            final int page,
            final int size) {
        return requests.findForAdmin(
                        status, ownerId, RepairRequestPagination.of(page, size))
                .map(mapper::toAdminDto);
    }

    public AdminRepairRequestResponse getById(final String id) {
        final RepairRequest request = requests.findById(id)
                .orElseThrow(EntityNotFoundException::new);
        return mapper.toAdminDto(request);
    }
}
