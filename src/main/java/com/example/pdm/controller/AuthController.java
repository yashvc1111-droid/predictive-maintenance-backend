package com.example.pdm.controller;

import com.example.pdm.dto.AuthResponse;
import com.example.pdm.dto.LoginRequest;
import com.example.pdm.dto.RegisterRequest;
import com.example.pdm.dto.UserResponse;
import com.example.pdm.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** Public. Without an ADMIN token the new account is always a VIEWER. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request, Authentication authentication) {
        boolean callerIsAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return authService.register(request, callerIsAdmin);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
