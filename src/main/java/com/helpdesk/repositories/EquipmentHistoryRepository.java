package com.helpdesk.repositories;

import com.helpdesk.entities.EquipmentHistory;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipmentHistoryRepository extends JpaRepository<EquipmentHistory, Long> {

    @EntityGraph(attributePaths = "actor")
    List<EquipmentHistory> findByEquipmentIdOrderByCreatedAtDescIdDesc(Long equipmentId);
}
