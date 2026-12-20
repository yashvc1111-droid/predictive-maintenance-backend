package com.example.pdm.dto;

import com.example.pdm.entity.Role;

public record AuthResponse(String token, String tokenType, String username, Role role, long expiresInMs) {
}
