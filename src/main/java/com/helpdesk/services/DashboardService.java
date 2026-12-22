package com.helpdesk.services;

import com.helpdesk.dto.dashboard.DashboardResponse;
import com.helpdesk.security.AuthenticatedUser;

public interface DashboardService {

    DashboardResponse get(AuthenticatedUser user);
}
