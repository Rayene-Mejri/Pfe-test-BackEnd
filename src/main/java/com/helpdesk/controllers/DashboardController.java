package com.helpdesk.controllers;

import com.helpdesk.dto.dashboard.DashboardResponse;
import com.helpdesk.security.AuthenticatedUser;
import com.helpdesk.services.DashboardService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public DashboardResponse get(@AuthenticationPrincipal AuthenticatedUser user) {
        return dashboardService.get(user);
    }
}
