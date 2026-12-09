package org.delcom.ifs25042springbootcrisissim.usecase;

import org.delcom.ifs25042springbootcrisissim.domain.PasswordHasher;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.exception.EntityNotFoundException;
import org.delcom.ifs25042springbootcrisissim.domain.exception.ValidationException;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IUserRepository;

import java.util.List;
import java.util.Objects;

public class UserUseCase {

    private final IUserRepository userRepository;

    public UserUseCase(IUserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository wajib diisi");
    }

    public User getById(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User tidak ditemukan."));
    }

    public User updateProfile(String userId, String fullName, String avatarPath) {
        User user = getById(userId);
        String resolvedAvatar = avatarPath != null ? avatarPath : user.getAvatarPath();
        user.updateProfile(fullName, resolvedAvatar);
        return userRepository.save(user);
    }

    public User changePassword(String userId, String currentPassword, String newPassword) {
        User user = getById(userId);
        if (!PasswordHasher.verify(currentPassword, user.getPasswordHash())) {
            throw new ValidationException("Password saat ini tidak sesuai.");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new ValidationException("Password baru minimal 8 karakter.");
        }
        user.changePasswordHash(PasswordHasher.hash(newPassword));
        return userRepository.save(user);
    }

    public User clearAvatar(String userId) {
        User user = getById(userId);
        user.updateProfile(user.getFullName(), null);
        return userRepository.save(user);
    }

    public List<User> listAllUsers(User requester) {
        if (requester == null || !requester.isAdmin()) {
            throw new ValidationException("Hanya ADMIN yang dapat melihat daftar seluruh user.");
        }
        return userRepository.findAll();
    }

    public User deleteUser(User requester, String targetUserId) {
        if (requester == null || !requester.isAdmin()) {
            throw new ValidationException("Hanya ADMIN yang dapat menghapus akun pengguna.");
        }
        if (targetUserId == null || targetUserId.isBlank()) {
            throw new ValidationException("ID pengguna wajib diisi.");
        }
        if (requester.getId().equals(targetUserId)) {
            throw new ValidationException("Anda tidak dapat menghapus akun Anda sendiri yang sedang aktif.");
        }
        User target = getById(targetUserId);
        if (target.isAdmin()) {
            throw new ValidationException("Akun dengan peran ADMIN tidak dapat dihapus.");
        }
        userRepository.deleteById(targetUserId);
        return target;
    }
}

