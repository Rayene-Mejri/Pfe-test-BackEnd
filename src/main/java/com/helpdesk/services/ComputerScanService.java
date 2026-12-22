package com.helpdesk.services;

import com.helpdesk.dto.agent.AgentReport;
import com.helpdesk.dto.agent.AgentReportResult;
import com.helpdesk.dto.scan.MyComputer;
import com.helpdesk.dto.scan.ScanCreated;
import com.helpdesk.dto.scan.ScanStatus;
import com.helpdesk.security.AuthenticatedUser;
import java.util.List;

public interface ComputerScanService {

    ScanCreated start(AuthenticatedUser user);

    ScanStatus status(Long id, AuthenticatedUser user);

    boolean isUsable(String code);

    /** Enregistre le rapport et attribue le poste à l'utilisateur qui a lancé l'analyse. */
    AgentReportResult receive(String code, AgentReport report);

    List<MyComputer> computersOf(AuthenticatedUser user);
}
