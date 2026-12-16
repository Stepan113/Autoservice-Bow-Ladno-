package org.lab.kpoproject.repository;

import org.lab.kpoproject.entity.Role;
import org.lab.kpoproject.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByEmail(String email);

    boolean existsByRole(Role role);
}
