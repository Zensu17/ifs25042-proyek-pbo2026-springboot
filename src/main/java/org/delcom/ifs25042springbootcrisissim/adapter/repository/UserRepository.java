package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IUserRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class UserRepository extends InMemoryRepository<User, String> implements IUserRepository {

    public UserRepository() {
        super(User::getId);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String normalized = username.trim().toLowerCase();
        return findAll().stream()
                .filter(u -> u.getUsername().equals(normalized))
                .findFirst();
    }

    @Override
    public List<User> findAll() {
        return super.findAll().stream()
                .sorted(Comparator.comparing(User::getCreatedAt))
                .toList();
    }
}

