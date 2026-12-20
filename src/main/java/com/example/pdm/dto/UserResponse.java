package com.example.pdm.dto;

import com.example.pdm.entity.Role;
import com.example.pdm.entity.User;

/** Never includes the password hash. */
public record UserResponse(Long id, String username, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole());
    }
}
