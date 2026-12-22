package com.helpdesk.serviceimpl;

import com.helpdesk.dto.location.LocationRequest;
import com.helpdesk.dto.location.LocationResponse;
import com.helpdesk.entities.Location;
import com.helpdesk.exceptions.BadRequestException;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.mappers.LocationMapper;
import com.helpdesk.repositories.LocationRepository;
import com.helpdesk.services.LocationService;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final LocationMapper locationMapper;

    @Override
    public List<LocationResponse> list() {
        return locationRepository.findAllByOrderByNameAsc().stream().map(locationMapper::toResponse)
                .sorted(Comparator.comparing(LocationResponse::path)).toList();
    }

    @Override
    @Transactional
    public LocationResponse create(LocationRequest request) {
        return save(new Location(), request);
    }

    @Override
    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        return save(find(id), request);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Location location = find(id);
        try {
            locationRepository.delete(location);
            locationRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This location contains equipment or other locations");
        }
    }

    private LocationResponse save(Location location, LocationRequest request) {
        Location parent = request.parentId() == null ? null : find(request.parentId());
        for (Location p = parent; p != null; p = p.getParent()) {
            if (p.getId().equals(location.getId())) {
                throw new BadRequestException("A location cannot be placed inside itself");
            }
        }
        location.setName(request.name().trim());
        location.setType(request.type());
        location.setDescription(Texts.blankToNull(request.description()));
        location.setParent(parent);
        return locationMapper.toResponse(locationRepository.save(location));
    }

    private Location find(Long id) {
        return locationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Location", id));
    }
}
