package com.getmytix.user.dto;

import com.getmytix.common.Role;
import com.getmytix.user.entity.AppUser;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * API contracts as records. WHY DTOs instead of exposing the entity: the entity
 * contains passwordHash - returning it would leak hashes. DTOs also let the DB
 * schema evolve without breaking API clients.
 * Validation annotations run before the controller body (@Valid), so services
 * can assume inputs are sane.
 */
public final class AuthDtos {
    private AuthDtos() { }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72, message = "must be 8-72 characters") String password,
            @NotBlank @Size(max = 100) String fullName) { }
    // Note: no "role" field on register - WHY: letting clients pick their own role
    // would let anyone self-register as ADMIN. Public sign-up is always USER;
    // ADMIN/ORGANIZER accounts are seeded/provisioned by us.

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) { }

    public record UserResponse(Long id, String email, String fullName, Role role) {
        public static UserResponse from(AppUser u) {
            return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole());
        }
    }

    public record AuthResponse(String token, String tokenType, UserResponse user) {
        public static AuthResponse of(String token, AppUser u) {
            return new AuthResponse(token, "Bearer", UserResponse.from(u));
        }
    }
}
