package com.helpdesk.entities;

import com.helpdesk.enums.Role;
import com.helpdesk.enums.UserSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    /** Toujours stocké en minuscules. */
    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    private String phone;

    private String department;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private boolean enabled = true;

    /** Accès technicien demandé à l'inscription, en attente de validation. */
    @Column(nullable = false)
    private boolean technicianRequested;

    /** Incrémenté à chaque changement de mot de passe : invalide les JWT déjà émis. */
    @Column(nullable = false)
    private int tokenVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserSource source = UserSource.LOCAL;

    /** Identifiant dans l'annuaire d'origine (objectGUID Active Directory). */
    private String externalId;

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean isStaff() {
        return role != Role.UTILISATEUR;
    }
}
