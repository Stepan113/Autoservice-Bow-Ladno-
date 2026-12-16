package org.lab.kpoproject.repository;

import org.lab.kpoproject.entity.Part;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartRepository extends JpaRepository<Part, String> {

    Page<Part> findAllByOrderBySkuAsc(Pageable pageable);
}
