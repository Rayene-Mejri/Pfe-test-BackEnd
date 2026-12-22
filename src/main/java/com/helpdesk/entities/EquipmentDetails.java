package com.helpdesk.entities;

import com.helpdesk.dto.agent.AgentDetails;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Table à part : la liste de l'inventaire ne charge pas ces données volumineuses. */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "equipment_details")
public class EquipmentDetails {

    @Id
    private Long equipmentId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private AgentDetails details;
}
