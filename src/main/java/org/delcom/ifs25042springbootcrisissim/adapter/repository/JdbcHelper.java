package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.exception.DomainException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcHelper {

    @FunctionalInterface
    public interface ConnectionSupplier {
        Connection get() throws SQLException;
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private final ConnectionSupplier connectionSupplier;

    public JdbcHelper(String jdbcUrl, String username, String password) {
        this(() -> DriverManager.getConnection(jdbcUrl, username, password));
    }

    public JdbcHelper(ConnectionSupplier connectionSupplier) {
        this.connectionSupplier = connectionSupplier;
    }

    public <T> T withConnection(SqlWork<T> work) {
        try (Connection conn = connectionSupplier.get()) {
            return work.execute(conn);
        } catch (SQLException ex) {
            throw new DomainException("Kesalahan akses database: " + ex.getMessage(), ex);
        }
    }

    public <T> T inTransaction(SqlWork<T> work) {
        try (Connection conn = connectionSupplier.get()) {
            return executeInTransaction(conn, work);
        } catch (SQLException ex) {
            throw new DomainException("Kesalahan transaksi database: " + ex.getMessage(), ex);
        }
    }

    private static <T> T executeInTransaction(Connection conn, SqlWork<T> work) throws SQLException {
        conn.setAutoCommit(false);
        try {
            T result = work.execute(conn);
            conn.commit();
            return result;
        } catch (SQLException | RuntimeException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    public int executeUpdate(String sql, Object... params) {
        return withConnection(conn -> executeUpdate(conn, sql, params));
    }

    public int executeUpdate(Connection conn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            return ps.executeUpdate();
        }
    }

    public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = queryList(sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.getFirst());
    }

    public <T> List<T> queryList(String sql, RowMapper<T> mapper, Object... params) {
        return withConnection(conn -> {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                bindParams(ps, params);
                try (ResultSet rs = ps.executeQuery()) {
                    List<T> results = new ArrayList<>();
                    while (rs.next()) {
                        results.add(mapper.map(rs));
                    }
                    return results;
                }
            }
        });
    }

    private static void bindParams(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value instanceof Instant instant) {
                ps.setTimestamp(i + 1, Timestamp.from(instant));
            } else {
                ps.setObject(i + 1, value);
            }
        }
    }
}

