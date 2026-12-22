package com.helpdesk.dto.location;

import com.helpdesk.enums.LocationType;

/** {@code path} : chemin complet, par exemple « Siège / Datacenter A / Baie 12 ». */
public record LocationResponse(Long id, String name, LocationType type, String description, Long parentId, String path) {
}
