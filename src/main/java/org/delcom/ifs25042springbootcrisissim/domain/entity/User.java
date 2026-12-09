package org.delcom.ifs25042springbootcrisissim.domain.entity;

import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class User {

    private final String id;
    private final String username;
    private String fullName;
    private String passwordHash;
    private final Role role;
    private String avatarPath;
    private final Instant createdAt;

    public User(String username, String fullName, String passwordHash, Role role) {
        this(UUID.randomUUID().toString(), username, fullName, passwordHash, role, null, Instant.now());
    }

    public User(String id, String username, String fullName, String passwordHash,
                Role role, String avatarPath, Instant createdAt) {
        if (id == null || id.isBlank()) {
            throw new ValidationException("ID user tidak boleh kosong.");
        }
        if (username == null || username.trim().length() < 3) {
            throw new ValidationException("Username minimal 3 karakter.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new ValidationException("Password hash tidak boleh kosong.");
        }
        if (role == null) {
            throw new ValidationException("Role user wajib diisi.");
        }
        this.id = id.trim();
        this.username = username.trim().toLowerCase();
        this.fullName = fullName.trim();
        this.passwordHash = passwordHash;
        this.role = role;
        this.avatarPath = avatarPath;
        this.createdAt = Objects.requireNonNullElseGet(createdAt, Instant::now);
    }

    public void updateProfile(String fullName, String avatarPath) {
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong.");
        }
        this.fullName = fullName.trim();
        this.avatarPath = avatarPath;
    }

    public void changePasswordHash(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new ValidationException("Password hash baru tidak boleh kosong.");
        }
        this.passwordHash = newPasswordHash;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public String getAvatarPath() {
        return avatarPath;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

