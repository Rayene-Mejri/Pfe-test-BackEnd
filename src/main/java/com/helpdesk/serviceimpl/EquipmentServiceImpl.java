package com.helpdesk.serviceimpl;

import com.helpdesk.config.SortRules;
import com.helpdesk.dto.HistoryResponse;
import com.helpdesk.dto.PageResponse;
import com.helpdesk.dto.equipment.EquipmentFilter;
import com.helpdesk.dto.equipment.EquipmentRequest;
import com.helpdesk.dto.equipment.EquipmentResponse;
import com.helpdesk.dto.equipment.EquipmentSummary;
import com.helpdesk.entities.Equipment;
import com.helpdesk.entities.EquipmentHistory;
import com.helpdesk.entities.User;
import com.helpdesk.enums.EquipmentState;
import com.helpdesk.enums.HistoryAction;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.mappers.EquipmentMapper;
import com.helpdesk.repositories.EquipmentHistoryRepository;
import com.helpdesk.repositories.EquipmentRepository;
import com.helpdesk.repositories.LocationRepository;
import com.helpdesk.repositories.SearchPatterns;
import com.helpdesk.repositories.UserRepository;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.EquipmentService;
import jakarta.persistence.criteria.Predicate;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EquipmentServiceImpl implements EquipmentService {

    private static final Set<String> SORTS = Set.of("brand", "serialNumber", "hostname", "type", "state", "createdAt", "updatedAt");

    private final EquipmentRepository equipmentRepository;
    private final EquipmentHistoryRepository historyRepository;
    private final LocationRepository locationRepository;
    private final UserRepository userRepository;
    private final EquipmentMapper equipmentMapper;

    @Override
    public PageResponse<EquipmentResponse> search(EquipmentFilter f, Pageable pageable) {
        Specification<Equipment> spec = (root, query, cb) -> {
            List<Predicate> where = new ArrayList<>();
            if (f.q() != null && !f.q().isBlank()) {
                String like = SearchPatterns.contains(f.q());
                where.add(cb.or(Stream.of("brand", "model", "serialNumber", "hostname", "ipAddress", "operatingSystem")
                        .map(field -> cb.like(cb.lower(root.get(field)), like, SearchPatterns.ESCAPE))
                        .toArray(Predicate[]::new)));
            }
            if (f.type() != null) {
                where.add(cb.equal(root.get("type"), f.type()));
            }
            if (f.state() != null) {
                where.add(cb.equal(root.get("state"), f.state()));
            }
            if (f.locationId() != null) {
                where.add(cb.equal(root.get("location").get("id"), f.locationId()));
            }
            if (f.assignedUserId() != null) {
                where.add(cb.equal(root.get("assignedUser").get("id"), f.assignedUserId()));
            }
            return cb.and(where.toArray(Predicate[]::new));
        };
        return PageResponse.of(equipmentRepository.findAll(spec, SortRules.check(pageable, SORTS)), equipmentMapper::toResponse);
    }

    @Override
    public List<EquipmentSummary> assignedTo(AuthenticatedUser user) {
        return equipmentRepository.findByAssignedUserIdOrderByBrandAscModelAsc(user.id()).stream()
                .map(equipmentMapper::toSummary).toList();
    }

    @Override
    public EquipmentResponse get(Long id) {
        return equipmentMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    public EquipmentResponse create(EquipmentRequest request, AuthenticatedUser actor) {
        Equipment equipment = new Equipment();
        apply(equipment, request);
        save(equipment);
        record(equipment, actor, HistoryAction.CREATION, null, null, equipment.getLabel());
        return equipmentMapper.toResponse(equipment);
    }

    @Override
    @Transactional
    public EquipmentResponse update(Long id, EquipmentRequest request, AuthenticatedUser actor) {
        Equipment equipment = find(id);
        if (equipment.getAssignedUser() != null
                && (request.state() == EquipmentState.REFORME || request.state() == EquipmentState.EN_STOCK)) {
            throw new ConflictException("Remove this equipment's assignment first");
        }
        Map<String, Object> before = snapshot(equipment);
        apply(equipment, request);
        save(equipment);
        Map<String, Object> after = snapshot(equipment);
        after.forEach((field, value) -> {
            if (!Objects.equals(before.get(field), value)) {
                HistoryAction action = field.equals("state") ? HistoryAction.STATUT : HistoryAction.MODIFICATION;
                record(equipment, actor, action, field, before.get(field), value);
            }
        });
        return equipmentMapper.toResponse(equipment);
    }

    @Override
    @Transactional
    public EquipmentResponse assign(Long id, Long userId, AuthenticatedUser actor) {
        Equipment equipment = find(id);
        User previous = equipment.getAssignedUser();
        User next = userId == null ? null
                : userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        if (Objects.equals(previous == null ? null : previous.getId(), userId)) {
            return equipmentMapper.toResponse(equipment);
        }
        if (next != null && !next.isEnabled()) {
            throw new ConflictException("This account is disabled");
        }
        if (next != null && equipment.getState() == EquipmentState.REFORME) {
            throw new ConflictException("Retired equipment cannot be assigned");
        }
        equipment.setAssignedUser(next);
        record(equipment, actor, HistoryAction.ATTRIBUTION, "assigned user",
                previous == null ? null : previous.getFullName(), next == null ? null : next.getFullName());

        // Attribuer sort du stock, retirer l'attribution y remet ; panne et maintenance sont conservées.
        EquipmentState oldState = equipment.getState();
        if (next != null && oldState == EquipmentState.EN_STOCK) {
            equipment.setState(EquipmentState.EN_SERVICE);
        } else if (next == null && oldState == EquipmentState.EN_SERVICE) {
            equipment.setState(EquipmentState.EN_STOCK);
        }
        if (oldState != equipment.getState()) {
            record(equipment, actor, HistoryAction.STATUT, "state", oldState, equipment.getState());
        }
        equipmentRepository.flush();
        return equipmentMapper.toResponse(equipment);
    }

    @Override
    public List<HistoryResponse> history(Long id) {
        find(id);
        return historyRepository.findByEquipmentIdOrderByCreatedAtDescIdDesc(id).stream()
                .map(equipmentMapper::toHistory).toList();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Equipment equipment = find(id);
        try {
            equipmentRepository.delete(equipment);
            equipmentRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This equipment is linked to tickets: set its state to Retired instead");
        }
    }

    private void apply(Equipment e, EquipmentRequest r) {
        e.setType(r.type());
        e.setBrand(r.brand().trim());
        e.setModel(r.model().trim());
        e.setSerialNumber(r.serialNumber().trim());
        e.setHostname(Texts.blankToNull(r.hostname()));
        e.setIpAddress(Texts.blankToNull(r.ipAddress()));
        e.setOperatingSystem(Texts.blankToNull(r.operatingSystem()));
        e.setState(r.state());
        e.setLocation(r.locationId() == null ? null : locationRepository.findById(r.locationId())
                .orElseThrow(() -> new ResourceNotFoundException("Location", r.locationId())));
        e.setPurchaseDate(r.purchaseDate());
        e.setWarrantyEnd(r.warrantyEnd());
        e.setNotes(Texts.blankToNull(r.notes()));
    }

    private void save(Equipment equipment) {
        try {
            equipmentRepository.saveAndFlush(equipment);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This serial number already exists");
        }
    }

    private static Map<String, Object> snapshot(Equipment e) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("type", e.getType());
        values.put("brand", e.getBrand());
        values.put("model", e.getModel());
        values.put("serial number", e.getSerialNumber());
        values.put("hostname", e.getHostname());
        values.put("IP address", e.getIpAddress());
        values.put("operating system", e.getOperatingSystem());
        values.put("state", e.getState());
        values.put("location", e.getLocation() == null ? null : e.getLocation().getName());
        values.put("purchase date", e.getPurchaseDate());
        values.put("warranty end", e.getWarrantyEnd());
        values.put("notes", e.getNotes());
        return values;
    }

    private void record(Equipment equipment, AuthenticatedUser actor, HistoryAction action, String field, Object oldValue, Object newValue) {
        EquipmentHistory entry = new EquipmentHistory();
        entry.setEquipment(equipment);
        entry.setActor(userRepository.getReferenceById(actor.id()));
        entry.setAction(action);
        entry.setField(field);
        entry.setOldValue(Texts.forHistory(oldValue));
        entry.setNewValue(Texts.forHistory(newValue));
        historyRepository.save(entry);
    }

    private Equipment find(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Equipment", id));
    }
}
