package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEvent;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentEventType;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentEventRepository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class JdbcIncidentEventRepository implements IIncidentEventRepository {

    private static final String SELECT_BASE = """
            SELECT id, incident_id, actor_user_id, event_type, summary, occurred_at
            FROM incident_events
            """;

    private final JdbcHelper jdbcHelper;

    public JdbcIncidentEventRepository(JdbcHelper jdbcHelper) {
        this.jdbcHelper = jdbcHelper;
    }

    @Override
    public IncidentEvent save(IncidentEvent event) {
        int updated = jdbcHelper.executeUpdate(
                """
                UPDATE incident_events
                SET incident_id = ?, actor_user_id = ?, event_type = ?, summary = ?, occurred_at = ?
                WHERE id = ?
                """,
                event.getIncidentId(), event.getActorUserId(), event.getType().name(), event.getSummary(),
                event.getOccurredAt(), event.getId()
        );
        if (updated == 0) {
            jdbcHelper.executeUpdate(
                    """
                    INSERT INTO incident_events (id, incident_id, actor_user_id, event_type, summary, occurred_at)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    event.getId(), event.getIncidentId(), event.getActorUserId(), event.getType().name(),
                    event.getSummary(), event.getOccurredAt()
            );
        }
        return event;
    }

    @Override
    public Optional<IncidentEvent> findById(String id) {
        return jdbcHelper.queryOne(SELECT_BASE + " WHERE id = ?", JdbcIncidentEventRepository::mapRow, id);
    }

    @Override
    public List<IncidentEvent> findAll() {
        return jdbcHelper.queryList(SELECT_BASE + " ORDER BY occurred_at DESC, id ASC",
                JdbcIncidentEventRepository::mapRow);
    }

    @Override
    public List<IncidentEvent> findByIncidentId(String incidentId) {
        return jdbcHelper.queryList(
                SELECT_BASE + " WHERE incident_id = ? ORDER BY occurred_at DESC, id ASC",
                JdbcIncidentEventRepository::mapRow, incidentId);
    }

    @Override
    public void deleteById(String id) {
        jdbcHelper.executeUpdate("DELETE FROM incident_events WHERE id = ?", id);
    }

    @Override
    public void deleteByIncidentId(String incidentId) {
        jdbcHelper.executeUpdate("DELETE FROM incident_events WHERE incident_id = ?", incidentId);
    }

    private static IncidentEvent mapRow(ResultSet rs) throws SQLException {
        return new IncidentEvent(
                rs.getString("id"),
                rs.getString("incident_id"),
                rs.getString("actor_user_id"),
                IncidentEventType.valueOf(rs.getString("event_type")),
                rs.getString("summary"),
                rs.getTimestamp("occurred_at").toInstant()
        );
    }
}