package org.lab.kpoproject.repository;

import org.lab.kpoproject.entity.PurchaseRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PurchaseRequestRepository
        extends JpaRepository<PurchaseRequest, String> {

    @EntityGraph(attributePaths = "items.part")
    Optional<PurchaseRequest> findWithItemsById(String id);
}
