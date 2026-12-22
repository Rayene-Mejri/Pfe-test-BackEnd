package com.helpdesk.repositories;

import com.helpdesk.entities.Location;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationRepository extends JpaRepository<Location, Long> {

    @EntityGraph(attributePaths = "parent")
    List<Location> findAllByOrderByNameAsc();
}
