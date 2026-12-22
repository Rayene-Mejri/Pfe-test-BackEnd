package com.helpdesk.repositories;

import com.helpdesk.entities.User;
import com.helpdesk.enums.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    /** L'e-mail doit être passé en minuscules, comme il est stocké. */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    List<User> findByEnabledTrueOrderByLastNameAscFirstNameAsc();
}
