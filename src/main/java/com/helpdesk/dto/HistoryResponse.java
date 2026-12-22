package com.helpdesk.dto;

import com.helpdesk.dto.user.UserSummary;
import com.helpdesk.enums.HistoryAction;
import java.time.Instant;

public record HistoryResponse(Long id, HistoryAction action, String field, String oldValue, String newValue,
                              UserSummary actor, Instant createdAt) {
}
