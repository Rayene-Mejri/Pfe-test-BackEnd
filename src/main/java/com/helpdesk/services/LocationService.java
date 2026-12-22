package com.helpdesk.services;

import com.helpdesk.dto.location.LocationRequest;
import com.helpdesk.dto.location.LocationResponse;
import java.util.List;

public interface LocationService {

    List<LocationResponse> list();

    LocationResponse create(LocationRequest request);

    LocationResponse update(Long id, LocationRequest request);

    void delete(Long id);
}
