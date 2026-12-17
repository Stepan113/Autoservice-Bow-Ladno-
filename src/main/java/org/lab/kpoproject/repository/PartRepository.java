package org.lab.kpoproject.repository;

import jakarta.persistence.LockModeType;
import org.lab.kpoproject.entity.Part;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PartRepository extends JpaRepository<Part, String> {

    Page<Part> findAllByOrderBySkuAsc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Part p where p.id in :ids order by p.id")
    List<Part> findAllForUpdate(@Param("ids") Collection<String> ids);
}
