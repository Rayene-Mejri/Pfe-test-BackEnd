package com.helpdesk.entities;

import com.helpdesk.enums.EquipmentSource;
import com.helpdesk.enums.EquipmentState;
import com.helpdesk.enums.EquipmentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "equipment")
public class Equipment extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EquipmentType type;

    @Column(nullable = false)
    private String brand;

    @Column(nullable = false)
    private String model;

    @Column(nullable = false)
    private String serialNumber;

    private String hostname;

    private String ipAddress;

    private String operatingSystem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EquipmentState state = EquipmentState.EN_STOCK;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private Location location;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_user_id")
    private User assignedUser;

    private LocalDate purchaseDate;

    private LocalDate warrantyEnd;

    private String notes;

    /** Origine de la fiche : saisie manuelle ou future synchronisation automatique. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EquipmentSource source = EquipmentSource.MANUEL;

    private String externalId;

    /** Dernière remontée d'un agent. */
    private Instant lastSeenAt;

    @Version
    private long version;

    public String getLabel() {
        return brand + " " + model + " (" + serialNumber + ")";
    }
}
