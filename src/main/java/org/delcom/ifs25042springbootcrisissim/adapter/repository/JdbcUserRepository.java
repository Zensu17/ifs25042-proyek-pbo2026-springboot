package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.Role;
import org.delcom.ifs25042springbootcrisissim.domain.entity.User;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IUserRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcUserRepository implements IUserRepository {

    private static final String SELECT_BASE = """
            SELECT id, username, full_name, password_hash, role, avatar_path, created_at
            FROM users
            """;

    private final JdbcHelper jdbcHelper;

    public JdbcUserRepository(JdbcHelper jdbcHelper) {
        this.jdbcHelper = jdbcHelper;
    }

    @Override
    public User save(User user) {
        int updated = jdbcHelper.executeUpdate(
                """
                UPDATE users
                SET full_name = ?, password_hash = ?, avatar_path = ?
                WHERE id = ?
                """,
                user.getFullName(), user.getPasswordHash(), user.getAvatarPath(), user.getId()
        );
        if (updated == 0) {
            jdbcHelper.executeUpdate(
                    """
                    INSERT INTO users (id, username, full_name, password_hash, role, avatar_path, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """,
                    user.getId(), user.getUsername(), user.getFullName(), user.getPasswordHash(),
                    user.getRole().name(), user.getAvatarPath(), user.getCreatedAt()
            );
        }
        return user;
    }

    @Override
    public Optional<User> findById(String id) {
        return jdbcHelper.queryOne(SELECT_BASE + " WHERE id = ?", JdbcUserRepository::mapRow, id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return jdbcHelper.queryOne(
                SELECT_BASE + " WHERE username = ?",
                JdbcUserRepository::mapRow,
                username.trim().toLowerCase()
        );
    }

    @Override
    public List<User> findAll() {
        return jdbcHelper.queryList(SELECT_BASE + " ORDER BY created_at ASC", JdbcUserRepository::mapRow);
    }

    @Override
    public void deleteById(String id) {
        jdbcHelper.executeUpdate("DELETE FROM users WHERE id = ?", id);
    }

    private static User mapRow(ResultSet rs) throws SQLException {
        return new User(
                rs.getString("id"),
                rs.getString("username"),
                rs.getString("full_name"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")),
                rs.getString("avatar_path"),
                rs.getTimestamp("created_at").toInstant()
        );
    }
}

