package com.getmytix.user.service;

import com.getmytix.common.BusinessException;
import com.getmytix.common.JwtUtil;
import com.getmytix.common.NotFoundException;
import com.getmytix.common.Role;
import com.getmytix.user.dto.AuthDtos.*;
import com.getmytix.user.entity.AppUser;
import com.getmytix.user.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication business logic. Controllers stay thin (HTTP in/out); every rule
 * (duplicate email, wrong password) lives here where it is unit-testable without HTTP.
 */
@Service
public class AuthService {

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    // Constructor injection (not @Autowired fields): dependencies are explicit,
    // final, and easy to mock in tests.
    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        // 409 Conflict (not 400): the request is well-formed, it clashes with state.
        if (users.existsByEmailIgnoreCase(email)) {
            throw BusinessException.conflict("An account with this email already exists");
        }
        AppUser user = new AppUser(email, passwordEncoder.encode(req.password()),
                req.fullName().trim(), Role.USER);
        users.save(user);
        return AuthResponse.of(jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole()), user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        AppUser user = users.findByEmailIgnoreCase(req.email().trim())
                // Same message for "no such user" and "wrong password" - WHY: telling
                // attackers which emails exist helps them target real accounts.
                .orElseThrow(() -> BusinessException.badRequest("Invalid email or password"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw BusinessException.badRequest("Invalid email or password");
        }
        return AuthResponse.of(jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole()), user);
    }

    @Transactional(readOnly = true)
    public UserResponse me(Long userId) {
        return users.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }
}
