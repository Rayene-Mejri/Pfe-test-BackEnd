package com.helpdesk.repositories;

import com.helpdesk.entities.Equipment;
import com.helpdesk.enums.EquipmentSource;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EquipmentRepository extends JpaRepository<Equipment, Long>, JpaSpecificationExecutor<Equipment> {

    @Override
    @EntityGraph(attributePaths = {"location", "assignedUser"})
    Page<Equipment> findAll(Specification<Equipment> spec, Pageable pageable);

    Optional<Equipment> findBySourceAndExternalId(EquipmentSource source, String externalId);

    Optional<Equipment> findBySerialNumberIgnoreCase(String serialNumber);

    List<Equipment> findByAssignedUserIdOrderByBrandAscModelAsc(Long userId);

    @Query("""
            select e.state, count(e) from Equipment e
            where :userId is null or e.assignedUser.id = :userId
            group by e.state""")
    List<Object[]> countByState(@Param("userId") Long userId);
}
