package org.lab.kpoproject.repository;

import org.lab.kpoproject.entity.WorkType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkTypeRepository extends JpaRepository<WorkType, String> {

    List<WorkType> findAllByOrderByCodeAsc();
}
