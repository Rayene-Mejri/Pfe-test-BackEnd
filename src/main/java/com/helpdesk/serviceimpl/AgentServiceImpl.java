package com.helpdesk.serviceimpl;

import com.helpdesk.dto.agent.AgentDetails;
import com.helpdesk.dto.agent.AgentReport;
import com.helpdesk.dto.agent.AgentReportResult;
import com.helpdesk.entities.Equipment;
import com.helpdesk.entities.EquipmentDetails;
import com.helpdesk.entities.EquipmentHistory;
import com.helpdesk.enums.EquipmentSource;
import com.helpdesk.enums.EquipmentState;
import com.helpdesk.enums.HistoryAction;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.repositories.EquipmentDetailsRepository;
import com.helpdesk.repositories.EquipmentHistoryRepository;
import com.helpdesk.repositories.EquipmentRepository;
import com.helpdesk.services.AgentService;
import java.time.Instant;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements AgentService {

    private final EquipmentRepository equipmentRepository;
    private final EquipmentDetailsRepository detailsRepository;
    private final EquipmentHistoryRepository historyRepository;

    @Override
    @Transactional
    public AgentReportResult receive(AgentReport report) {
        Equipment equipment = equipmentRepository
                .findBySourceAndExternalId(EquipmentSource.AGENT_WINDOWS, report.machineId())
                .or(() -> equipmentRepository.findBySerialNumberIgnoreCase(report.serialNumber().trim()))
                .orElse(null);
        boolean created = equipment == null;
        if (created) {
            equipment = create(report);
        } else if (equipment.getSource() == EquipmentSource.AGENT_WINDOWS
                && !report.machineId().equals(equipment.getExternalId())) {
            // Deux postes différents ne doivent pas s'écraser l'un l'autre.
            throw new ConflictException("Another computer already uses this serial number");
        }

        // Une fiche saisie à la main est rattachée au poste ; type, marque, modèle et état restent ceux du technicien.
        equipment.setSource(EquipmentSource.AGENT_WINDOWS);
        equipment.setExternalId(report.machineId());
        if (!created) {
            record(equipment, "hostname", equipment.getHostname(), report.hostname());
            record(equipment, "operating system", equipment.getOperatingSystem(), Texts.blankToNull(report.operatingSystem()));
        }
        equipment.setHostname(report.hostname());
        equipment.setOperatingSystem(Texts.blankToNull(report.operatingSystem()));
        // Hors historique : l'adresse d'un portable change sans cesse (DHCP).
        equipment.setIpAddress(Texts.blankToNull(report.ipAddress()));
        equipment.setLastSeenAt(Instant.now());
        equipmentRepository.saveAndFlush(equipment);
        detailsRepository.save(new EquipmentDetails(equipment.getId(), report.details()));
        if (created) {
            save(equipment, HistoryAction.CREATION, null, null, equipment.getLabel());
        }
        return new AgentReportResult(equipment.getId(), created);
    }

    @Override
    @Transactional(readOnly = true)
    public AgentDetails details(Long equipmentId) {
        return detailsRepository.findById(equipmentId).map(EquipmentDetails::getDetails)
                .orElseThrow(() -> new ResourceNotFoundException("Agent report for equipment", equipmentId));
    }

    private static Equipment create(AgentReport report) {
        Equipment equipment = new Equipment();
        equipment.setType(report.type());
        equipment.setBrand(report.brand().trim());
        equipment.setModel(report.model().trim());
        equipment.setSerialNumber(report.serialNumber().trim());
        equipment.setState(EquipmentState.EN_SERVICE);
        return equipment;
    }

    private void record(Equipment equipment, String field, String oldValue, String newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            save(equipment, HistoryAction.MODIFICATION, field, oldValue, newValue);
        }
    }

    private void save(Equipment equipment, HistoryAction action, String field, String oldValue, String newValue) {
        EquipmentHistory entry = new EquipmentHistory();
        entry.setEquipment(equipment);
        entry.setAction(action);
        entry.setField(field);
        entry.setOldValue(Texts.forHistory(oldValue));
        entry.setNewValue(Texts.forHistory(newValue));
        historyRepository.save(entry);
    }
}
