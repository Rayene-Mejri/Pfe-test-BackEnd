package com.helpdesk.services;

import com.helpdesk.dto.agent.AgentDetails;
import com.helpdesk.dto.agent.AgentReport;
import com.helpdesk.dto.agent.AgentReportResult;

public interface AgentService {

    /** Crée ou met à jour la fiche d'inventaire du poste. */
    AgentReportResult receive(AgentReport report);

    AgentDetails details(Long equipmentId);
}
