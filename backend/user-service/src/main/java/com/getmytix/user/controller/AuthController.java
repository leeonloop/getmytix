package com.getmytix.user.controller;

import com.getmytix.user.dto.AuthDtos.*;
import com.getmytix.user.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** Thin HTTP layer: validate input, delegate to the service, set the status code. */
@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    /** Principal name is the user id from the JWT (see JwtAuthenticationFilter). */
    @GetMapping("/users/me")
    public UserResponse me(Authentication authentication) {
        return authService.me(Long.valueOf(authentication.getName()));
    }
}
