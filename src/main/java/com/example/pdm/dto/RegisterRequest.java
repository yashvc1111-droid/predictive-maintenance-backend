package com.example.pdm.dto;

import com.example.pdm.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** role is optional: anonymous callers always get VIEWER; only an ADMIN may create other roles. */
public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Size(min = 8, max = 100) String password,
        Role role) {
}
