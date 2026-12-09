package org.delcom.ifs25042springbootcrisissim.usecase;

import org.delcom.ifs25042springbootcrisissim.domain.PasswordHasher;
import org.delcom.ifs25042springbootcrisissim.domain.entity.Role;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IUserRepository;

import java.util.Objects;

public class AuthUseCase {

    private final IUserRepository userRepository;

    public AuthUseCase(IUserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository wajib diisi");
    }

    public User login(String username, String rawPassword) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new ValidationException("Username dan password wajib diisi.");
        }
        String normalized = username.trim().toLowerCase();
        User user = userRepository.findByUsername(normalized)
                .orElseThrow(() -> new ValidationException("Username atau password salah."));
        if (!PasswordHasher.verify(rawPassword, user.getPasswordHash())) {
            throw new ValidationException("Username atau password salah.");
        }
        if (PasswordHasher.needsUpgrade(user.getPasswordHash())) {
            user.changePasswordHash(PasswordHasher.hash(rawPassword));
            userRepository.save(user);
        }
        return user;
    }

    public User register(String username, String fullName, String rawPassword) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username wajib diisi.");
        }
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new ValidationException("Password minimal 8 karakter.");
        }
        String normalized = username.trim().toLowerCase();
        if (userRepository.findByUsername(normalized).isPresent()) {
            throw new ValidationException("Username '" + normalized + "' sudah digunakan.");
        }
        User newUser = new User(normalized, fullName, PasswordHasher.hash(rawPassword), Role.USER);
        return userRepository.save(newUser);
    }

    public User seedRootAdmin(String username, String rawPassword) {
        String normalized = username.trim().toLowerCase();
        return userRepository.findByUsername(normalized)
                .orElseGet(() -> userRepository.save(
                        new User(normalized, "Administrator", PasswordHasher.hash(rawPassword), Role.ADMIN)
                ));
    }
}

