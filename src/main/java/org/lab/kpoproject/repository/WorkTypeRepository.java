package org.lab.kpoproject.repository;

import jakarta.persistence.LockModeType;
import org.lab.kpoproject.entity.WorkType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WorkTypeRepository extends JpaRepository<WorkType, String> {

    List<WorkType> findAllByOrderByCodeAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select w from WorkType w where w.code = :code")
    Optional<WorkType> findForUpdate(@Param("code") String code);

    @Query("""
            select distinct w from WorkType w
            left join fetch w.partRequirements
            where w.code in :codes
            """)
    List<WorkType> findWithPartRequirements(
            @Param("codes") Collection<String> codes);
}
