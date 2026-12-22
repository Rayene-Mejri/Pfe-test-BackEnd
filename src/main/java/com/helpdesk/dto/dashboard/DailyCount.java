package com.helpdesk.dto.dashboard;

import java.time.LocalDate;

public record DailyCount(LocalDate date, long created, long resolved) {
}
