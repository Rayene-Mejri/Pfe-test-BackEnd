package com.helpdesk.controllers;

import com.helpdesk.dto.agent.AgentReport;
import com.helpdesk.dto.agent.AgentReportResult;
import com.helpdesk.services.AgentService;
import com.helpdesk.services.ComputerScanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Routes des agents : protégées par une clé ou un code à usage unique (voir SecurityConfig), pas par un compte. */
@Tag(name = "Windows agent")
@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final ComputerScanService scanService;

    @Operation(summary = "Receive a computer's report (X-Agent-Key header required)")
    @PostMapping("/reports")
    public AgentReportResult receive(@Valid @RequestBody AgentReport report) {
        return agentService.receive(report);
    }

    @Operation(summary = "Receive a scan started by a user (X-Scan-Code header required)")
    @PostMapping("/scans")
    public AgentReportResult receiveScan(@RequestHeader("X-Scan-Code") String code, @Valid @RequestBody AgentReport report) {
        return scanService.receive(code, report);
    }
}
