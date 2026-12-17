package org.lab.kpoproject.repository;

import jakarta.persistence.LockModeType;
import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmail(String email);

    boolean existsByRole(Role role);

    Page<User> findAllByRoleOrderByFioAscIdAsc(Role role, Pageable pageable);

    List<User> findAllByIdInAndRole(Collection<String> ids, Role role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findForUpdate(@Param("id") String id);
}
