package com.helpdesk.dto.ticket;

import com.helpdesk.dto.user.UserSummary;
import java.time.Instant;

public record CommentResponse(Long id, String content, boolean internal, UserSummary author, Instant createdAt) {
}
