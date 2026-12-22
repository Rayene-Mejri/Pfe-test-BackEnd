package com.helpdesk.dto.scan;

import java.time.Instant;

/** {@code code} n'est communiqué qu'ici, une seule fois. */
public record ScanCreated(Long id, String code, Instant expiresAt) {
}
