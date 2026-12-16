package com.itmo.infseclab1.dto;

import com.itmo.infseclab1.entity.Role;

public record AuthResponse(
        String message,
        String username,
        Role role,
        String token
) {}