package org.lab.kpoproject.repository;

import org.lab.kpoproject.entity.RepairRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RepairRequestRepository
        extends JpaRepository<RepairRequest, String> {

    Page<RepairRequest> findAllByOwnerId(String ownerId, Pageable pageable);

    Optional<RepairRequest> findByIdAndOwnerId(String id, String ownerId);
}
