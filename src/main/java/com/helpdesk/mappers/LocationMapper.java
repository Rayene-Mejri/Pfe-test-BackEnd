package com.helpdesk.mappers;

import com.helpdesk.dto.location.LocationResponse;
import com.helpdesk.entities.Location;
import org.springframework.stereotype.Component;

@Component
public class LocationMapper {

    public LocationResponse toResponse(Location l) {
        if (l == null) {
            return null;
        }
        StringBuilder path = new StringBuilder(l.getName());
        for (Location p = l.getParent(); p != null; p = p.getParent()) {
            path.insert(0, p.getName() + " / ");
        }
        return new LocationResponse(l.getId(), l.getName(), l.getType(), l.getDescription(),
                l.getParent() == null ? null : l.getParent().getId(), path.toString());
    }
}
