package com.example.pdm.service;

import com.example.pdm.dto.AuthResponse;
import com.example.pdm.dto.LoginRequest;
import com.example.pdm.dto.RegisterRequest;
import com.example.pdm.dto.UserResponse;
import com.example.pdm.entity.Role;
import com.example.pdm.entity.User;
import com.example.pdm.exception.DuplicateResourceException;
import com.example.pdm.repository.UserRepository;
import com.example.pdm.security.JwtService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /**
     * Registration is public, so it must not let anyone make themselves ADMIN.
     * Anonymous callers always become VIEWER; only a logged-in ADMIN may create ADMIN/TECHNICIAN accounts.
     */
    @Transactional
    public UserResponse register(RegisterRequest request, boolean callerIsAdmin) {
        Role role = request.role() == null ? Role.VIEWER : request.role();
        if (role != Role.VIEWER && !callerIsAdmin) {
            throw new AccessDeniedException("Only an ADMIN can create ADMIN or TECHNICIAN accounts");
        }
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username '" + request.username() + "' is already taken");
        }
        User user = new User(request.username(), passwordEncoder.encode(request.password()), role);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        // Throws BadCredentialsException (-> 401) when the username or password is wrong
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = userRepository.findByUsername(request.username()).orElseThrow();
        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        return new AuthResponse(token, "Bearer", user.getUsername(), user.getRole(), jwtService.getExpirationMs());
    }
}
