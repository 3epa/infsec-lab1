package com.itmo.infseclab1.dto;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        int status,
        String error,
        Map<String, String> details,
        Instant timestamp
) {
    public ErrorResponse {
        details = (details == null) ? Map.of() : Map.copyOf(details);
    }
}