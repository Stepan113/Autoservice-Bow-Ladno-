package org.lab.kpoproject.repository;

import jakarta.persistence.LockModeType;
import org.lab.kpoproject.entity.RepairRequest;
import org.lab.kpoproject.entity.RepairRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RepairRequestRepository
        extends JpaRepository<RepairRequest, String> {

    Page<RepairRequest> findAllByOwnerId(String ownerId, Pageable pageable);

    Optional<RepairRequest> findByIdAndOwnerId(String id, String ownerId);

    @EntityGraph(attributePaths = "owner")
    @Query("""
            select r from RepairRequest r left join r.owner owner
            where (:status is null or r.status = :status)
              and (:ownerId is null or owner.id = :ownerId)
            """)
    Page<RepairRequest> findForAdmin(
            @Param("status") RepairRequestStatus status,
            @Param("ownerId") String ownerId,
            Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    @Query("select r from RepairRequest r")
    List<RepairRequest> findForReport(Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    @Query("""
            select r from RepairRequest r
            where r.createdAt >= :from and r.createdAt < :to
            """)
    List<RepairRequest> findForReportBetween(
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RepairRequest r where r.id = :id")
    Optional<RepairRequest> findForUpdate(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RepairRequest> findForUpdateByIdAndOwnerId(
            String id, String ownerId);
}
