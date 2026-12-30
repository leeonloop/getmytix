package com.getmytix.user.entity;

import com.getmytix.common.Role;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * A registered account. Table is "app_users" because USER is a reserved word in
 * several databases (including H2/Postgres) and would need quoting everywhere.
 * WHY only a password HASH is stored: if the DB leaks, BCrypt hashes cannot be
 * reversed into passwords (unlike encryption, there is no key to steal).
 */
@Entity
@Table(name = "app_users")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING) // STRING not ORDINAL: reordering the enum must not corrupt data
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AppUser() { } // JPA needs a no-arg constructor

    public AppUser(String email, String passwordHash, String fullName, Role role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
}
