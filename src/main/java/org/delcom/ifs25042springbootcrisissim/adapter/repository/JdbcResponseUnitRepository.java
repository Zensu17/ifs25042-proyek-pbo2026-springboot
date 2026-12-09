package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.LogisticsConvoy;
import org.delcom.ifs25042springbootcrisissim.domain.entity.MedicalTeam;
import org.delcom.ifs25042springbootcrisissim.domain.entity.ResponseUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SearchAndRescueUnit;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.UnitType;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IResponseUnitRepository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class JdbcResponseUnitRepository implements IResponseUnitRepository {

    private static final String SELECT_BASE = """
            SELECT id, user_id, unit_name, unit_type, status, assigned_incident_id, capacity, created_at
            FROM response_units
            """;

    private final JdbcHelper jdbcHelper;

    public JdbcResponseUnitRepository(JdbcHelper jdbcHelper) {
        this.jdbcHelper = jdbcHelper;
    }

    @Override
    public ResponseUnit save(ResponseUnit unit) {
        saveAll(List.of(unit));
        return unit;
    }

    @Override
    public List<ResponseUnit> saveAll(List<ResponseUnit> units) {
        jdbcHelper.inTransaction(conn -> {
            for (ResponseUnit unit : units) {
                upsertUnit(conn, unit);
            }
            return null;
        });
        return units;
    }

    @Override
    public Optional<ResponseUnit> findById(String id) {
        return jdbcHelper.queryOne(SELECT_BASE + " WHERE id = ?", JdbcResponseUnitRepository::mapRow, id);
    }

    @Override
    public List<ResponseUnit> findAll() {
        return jdbcHelper.queryList(
                SELECT_BASE + " ORDER BY created_at DESC",
                JdbcResponseUnitRepository::mapRow
        );
    }

    @Override
    public List<ResponseUnit> findByUserId(String userId) {
        return jdbcHelper.queryList(
                SELECT_BASE + " WHERE user_id = ? ORDER BY created_at DESC",
                JdbcResponseUnitRepository::mapRow,
                userId
        );
    }

    @Override
    public List<ResponseUnit> findByAssignedIncidentId(String incidentId) {
        return jdbcHelper.queryList(
                SELECT_BASE + " WHERE assigned_incident_id = ?",
                JdbcResponseUnitRepository::mapRow,
                incidentId
        );
    }

    @Override
    public void deleteById(String id) {
        jdbcHelper.executeUpdate("DELETE FROM response_units WHERE id = ?", id);
    }

    private void upsertUnit(Connection conn, ResponseUnit unit) throws SQLException {
        int updated = jdbcHelper.executeUpdate(
                conn,
                """
                UPDATE response_units
                SET unit_name = ?, status = ?, assigned_incident_id = ?, capacity = ?
                WHERE id = ?
                """,
                unit.getUnitName(), unit.getStatus().name(), unit.getAssignedIncidentId(),
                unit.getCapacity(), unit.getId()
        );
        if (updated == 0) {
            jdbcHelper.executeUpdate(
                    conn,
                    """
                    INSERT INTO response_units
                    (id, user_id, unit_name, unit_type, status, assigned_incident_id, capacity, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    unit.getId(), unit.getUserId(), unit.getUnitName(), unit.getUnitType().name(),
                    unit.getStatus().name(), unit.getAssignedIncidentId(), unit.getCapacity(), unit.getCreatedAt()
            );
        }
    }

    private static ResponseUnit mapRow(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String userId = rs.getString("user_id");
        String unitName = rs.getString("unit_name");
        UnitType type = UnitType.valueOf(rs.getString("unit_type"));
        UnitStatus status = UnitStatus.valueOf(rs.getString("status"));
        String assignedIncidentId = rs.getString("assigned_incident_id");
        int capacity = rs.getInt("capacity");
        Instant createdAt = rs.getTimestamp("created_at").toInstant();

        return switch (type) {
            case MEDICAL -> new MedicalTeam(id, userId, unitName, status, assignedIncidentId, capacity, createdAt);
            case SAR -> new SearchAndRescueUnit(id, userId, unitName, status, assignedIncidentId, capacity, createdAt);
            case LOGISTICS -> new LogisticsConvoy(id, userId, unitName, status, assignedIncidentId, capacity, createdAt);
        };
    }
}

