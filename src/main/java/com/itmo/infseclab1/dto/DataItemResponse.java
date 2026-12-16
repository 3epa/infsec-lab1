package com.itmo.infseclab1.dto;

import java.time.Instant;

public record DataItemResponse(
        Long id,
        String title,
        String content,
        String author,
        Instant createdAt
) {}