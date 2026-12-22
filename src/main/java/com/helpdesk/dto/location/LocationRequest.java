package com.helpdesk.dto.location;

import com.helpdesk.enums.LocationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LocationRequest(@NotBlank @Size(max = 120) String name, @NotNull LocationType type,
                              @Size(max = 300) String description, Long parentId) {
}
