package com.helpdesk.serviceimpl;

import com.helpdesk.dto.agent.AgentReport;
import com.helpdesk.dto.agent.AgentReportResult;
import com.helpdesk.dto.scan.MyComputer;
import com.helpdesk.dto.scan.ScanCreated;
import com.helpdesk.dto.scan.ScanStatus;
import com.helpdesk.entities.ComputerScan;
import com.helpdesk.entities.Equipment;
import com.helpdesk.entities.EquipmentDetails;
import com.helpdesk.entities.User;
import com.helpdesk.enums.EquipmentSource;
import com.helpdesk.exceptions.ConflictException;
import com.helpdesk.exceptions.ResourceNotFoundException;
import com.helpdesk.repositories.ComputerScanRepository;
import com.helpdesk.repositories.EquipmentDetailsRepository;
import com.helpdesk.repositories.EquipmentRepository;
import com.helpdesk.repositories.UserRepository;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.AgentService;
import com.helpdesk.services.ComputerScanService;
import com.helpdesk.services.EquipmentService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComputerScanServiceImpl implements ComputerScanService {

    private static final Duration LIFETIME = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ComputerScanRepository scanRepository;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentDetailsRepository detailsRepository;
    private final UserRepository userRepository;
    private final AgentService agentService;
    private final EquipmentService equipmentService;

    @Override
    @Transactional
    public ScanCreated start(AuthenticatedUser user) {
        // Une seule analyse à la fois par utilisateur : la précédente est annulée.
        scanRepository.deleteByUser(user.id());
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        ComputerScan scan = new ComputerScan();
        scan.setUserId(user.id());
        scan.setCodeHash(hash(code));
        scan.setExpiresAt(Instant.now().plus(LIFETIME));
        scanRepository.save(scan);
        return new ScanCreated(scan.getId(), code, scan.getExpiresAt());
    }

    @Override
    public ScanStatus status(Long id, AuthenticatedUser user) {
        ComputerScan scan = scanRepository.findByIdAndUserId(id, user.id())
                .orElseThrow(() -> new ResourceNotFoundException("Scan", id));
        return new ScanStatus(scan.getCompletedAt() != null, scan.getExpiresAt().isBefore(Instant.now()));
    }

    @Override
    public boolean isUsable(String code) {
        return code != null && scanRepository.existsByCodeHashAndCompletedAtIsNullAndExpiresAtAfter(hash(code), Instant.now());
    }

    @Override
    @Transactional
    public AgentReportResult receive(String code, AgentReport report) {
        if (scanRepository.complete(hash(code), Instant.now()) == 0) {
            throw new InsufficientAuthenticationException("Scan code already used or expired");
        }
        User user = scanRepository.findByCodeHash(hash(code)).flatMap(s -> userRepository.findById(s.getUserId()))
                .filter(User::isEnabled)
                .orElseThrow(() -> new InsufficientAuthenticationException("Account disabled"));
        AgentReportResult result = agentService.receive(report);
        User owner = equipmentRepository.getReferenceById(result.equipmentId()).getAssignedUser();
        if (owner != null && !owner.getId().equals(user.getId())) {
            // Tout est annulé : un utilisateur ne modifie pas le poste d'un autre.
            throw new ConflictException("This computer is assigned to someone else. Contact the IT team.");
        }
        equipmentService.assign(result.equipmentId(), user.getId(),
                new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole()));
        return result;
    }

    @Override
    public List<MyComputer> computersOf(AuthenticatedUser user) {
        return equipmentRepository.findByAssignedUserIdOrderByBrandAscModelAsc(user.id()).stream()
                .filter(e -> e.getSource() == EquipmentSource.AGENT_WINDOWS)
                .map(this::toMyComputer).toList();
    }

    private MyComputer toMyComputer(Equipment e) {
        return new MyComputer(e.getId(), e.getType(), e.getBrand(), e.getModel(), e.getSerialNumber(), e.getHostname(),
                e.getIpAddress(), e.getOperatingSystem(), e.getLastSeenAt(),
                detailsRepository.findById(e.getId()).map(EquipmentDetails::getDetails).orElse(null));
    }

    private static String hash(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(code.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
