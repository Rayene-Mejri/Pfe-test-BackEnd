package com.helpdesk.enums;

import java.util.Set;

public enum TicketStatus {
    OUVERT, EN_COURS, EN_ATTENTE, RESOLU, FERME;

    /** Transitions possibles pour un technicien ou un administrateur. FERME est définitif. */
    public Set<TicketStatus> nextForStaff() {
        return switch (this) {
            case OUVERT -> Set.of(EN_COURS, EN_ATTENTE, RESOLU, FERME);
            case EN_COURS -> Set.of(OUVERT, EN_ATTENTE, RESOLU);
            case EN_ATTENTE -> Set.of(EN_COURS, RESOLU, FERME);
            case RESOLU -> Set.of(OUVERT, EN_COURS, FERME);
            case FERME -> Set.of();
        };
    }

    /** Le demandeur peut annuler un ticket ouvert, puis valider ou refuser une résolution. */
    public Set<TicketStatus> nextForRequester() {
        return switch (this) {
            case OUVERT -> Set.of(FERME);
            case RESOLU -> Set.of(OUVERT, FERME);
            default -> Set.of();
        };
    }
}
