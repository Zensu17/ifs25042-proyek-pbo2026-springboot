package org.delcom.ifs25042springbootcrisissim.adapter.repository;

import org.delcom.ifs25042springbootcrisissim.domain.entity.AbstractDisasterIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.EarthquakeIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.FloodIncident;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatus;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentStatusFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentType;
import org.delcom.ifs25042springbootcrisissim.domain.entity.IncidentTypeFilter;
import org.delcom.ifs25042springbootcrisissim.domain.entity.SortOption;
import org.delcom.ifs25042springbootcrisissim.domain.entity.WildfireIncident;
import org.delcom.ifs25042springbootcrisissim.domain.repository.IIncidentRepository;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcIncidentRepository implements IIncidentRepository {

    private static final String SELECT_JOIN = """
            SELECT i.id, i.user_id, i.title, i.description, i.location, i.incident_type, i.status,
                   i.affected_people, i.severity_score, i.cover_image_path, i.created_at,
                   f.water_level_cm, f.flooded_area_sqkm,
                   e.magnitude, e.depth_km,
                   w.wind_speed_kmh, w.hotspot_count
            FROM incidents i
            LEFT JOIN incident_floods f ON i.id = f.incident_id
            LEFT JOIN incident_earthquakes e ON i.id = e.incident_id
            LEFT JOIN incident_wildfires w ON i.id = w.incident_id
            """;

    private final JdbcHelper jdbcHelper;

    public JdbcIncidentRepository(JdbcHelper jdbcHelper) {
        this.jdbcHelper = jdbcHelper;
    }

    @Override
    public AbstractDisasterIncident save(AbstractDisasterIncident incident) {
        saveAll(List.of(incident));
        return incident;
    }

    @Override
    public List<AbstractDisasterIncident> saveAll(List<AbstractDisasterIncident> incidents) {
        jdbcHelper.inTransaction(conn -> {
            for (AbstractDisasterIncident incident : incidents) {
                upsertIncident(conn, incident);
            }
            return null;
        });
        return incidents;
    }

    @Override
    public Optional<AbstractDisasterIncident> findById(String id) {
        return jdbcHelper.queryOne(SELECT_JOIN + " WHERE i.id = ?", JdbcIncidentRepository::mapRow, id);
    }

    @Override
    public List<AbstractDisasterIncident> findAll() {
        return jdbcHelper.queryList(
                SELECT_JOIN + " ORDER BY i.created_at DESC",
                JdbcIncidentRepository::mapRow
        );
    }

    @Override
    public List<AbstractDisasterIncident> findByUserId(String userId, IncidentStatusFilter statusFilter,
                                                       IncidentTypeFilter typeFilter, SortOption sortOption) {
        StringBuilder sql = new StringBuilder(SELECT_JOIN).append(" WHERE i.user_id = ?");
        List<Object> params = new ArrayList<>();
        params.add(userId);

        if (statusFilter == IncidentStatusFilter.ACTIVE) {
            sql.append(" AND i.status IN ('REPORTED', 'ACTIVE')");
        } else if (statusFilter == IncidentStatusFilter.CONTAINED) {
            sql.append(" AND i.status = 'CONTAINED'");
        } else if (statusFilter == IncidentStatusFilter.RESOLVED) {
            sql.append(" AND i.status = 'RESOLVED'");
        }

        if (typeFilter != IncidentTypeFilter.ALL) {
            sql.append(" AND i.incident_type = ?");
            params.add(typeFilter.name());
        }

        String orderClause = switch (sortOption) {
            case NEWEST_FIRST -> " ORDER BY i.created_at DESC";
            case OLDEST_FIRST -> " ORDER BY i.created_at ASC";
            case SEVERITY_DESC -> " ORDER BY i.severity_score DESC, i.created_at DESC";
            case AFFECTED_DESC -> " ORDER BY i.affected_people DESC, i.created_at DESC";
        };
        sql.append(orderClause);

        return jdbcHelper.queryList(sql.toString(), JdbcIncidentRepository::mapRow, params.toArray());
    }

    @Override
    public void deleteById(String id) {
        jdbcHelper.executeUpdate("DELETE FROM incidents WHERE id = ?", id);
    }

    private void upsertIncident(Connection conn, AbstractDisasterIncident incident) throws SQLException {
        int updated = jdbcHelper.executeUpdate(
                conn,
                """
                UPDATE incidents
                SET title = ?, description = ?, location = ?, status = ?,
                    affected_people = ?, severity_score = ?, cover_image_path = ?
                WHERE id = ?
                """,
                incident.getTitle(), incident.getDescription(), incident.getLocation(),
                incident.getStatus().name(), incident.getAffectedPeople(), incident.getSeverityScore(),
                incident.getCoverImagePath(), incident.getId()
        );
        if (updated == 0) {
            jdbcHelper.executeUpdate(
                    conn,
                    """
                    INSERT INTO incidents
                    (id, user_id, title, description, location, incident_type, status,
                     affected_people, severity_score, cover_image_path, created_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    incident.getId(), incident.getUserId(), incident.getTitle(), incident.getDescription(),
                    incident.getLocation(), incident.getIncidentType().name(), incident.getStatus().name(),
                    incident.getAffectedPeople(), incident.getSeverityScore(),
                    incident.getCoverImagePath(), incident.getCreatedAt()
            );
        }

        if (incident instanceof FloodIncident flood) {
            upsertChild(
                    conn,
                    "UPDATE incident_floods SET water_level_cm = ?, flooded_area_sqkm = ? WHERE incident_id = ?",
                    "INSERT INTO incident_floods (water_level_cm, flooded_area_sqkm, incident_id) VALUES (?, ?, ?)",
                    flood.getWaterLevelCm(), flood.getFloodedAreaSqKm(), flood.getId()
            );
        } else if (incident instanceof EarthquakeIncident quake) {
            upsertChild(
                    conn,
                    "UPDATE incident_earthquakes SET magnitude = ?, depth_km = ? WHERE incident_id = ?",
                    "INSERT INTO incident_earthquakes (magnitude, depth_km, incident_id) VALUES (?, ?, ?)",
                    quake.getMagnitude(), quake.getDepthKm(), quake.getId()
            );
        } else if (incident instanceof WildfireIncident fire) {
            upsertChild(
                    conn,
                    "UPDATE incident_wildfires SET wind_speed_kmh = ?, hotspot_count = ? WHERE incident_id = ?",
                    "INSERT INTO incident_wildfires (wind_speed_kmh, hotspot_count, incident_id) VALUES (?, ?, ?)",
                    fire.getWindSpeedKmh(), fire.getHotspotCount(), fire.getId()
            );
        }
    }

    private void upsertChild(Connection conn, String updateSql, String insertSql, Object... params)
            throws SQLException {
        int updated = jdbcHelper.executeUpdate(conn, updateSql, params);
        if (updated == 0) {
            jdbcHelper.executeUpdate(conn, insertSql, params);
        }
    }

    private static AbstractDisasterIncident mapRow(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        String userId = rs.getString("user_id");
        String title = rs.getString("title");
        String description = rs.getString("description");
        String location = rs.getString("location");
        IncidentType type = IncidentType.valueOf(rs.getString("incident_type"));
        IncidentStatus status = IncidentStatus.valueOf(rs.getString("status"));
        int affectedPeople = rs.getInt("affected_people");
        double severityScore = rs.getDouble("severity_score");
        String coverImagePath = rs.getString("cover_image_path");
        Instant createdAt = rs.getTimestamp("created_at").toInstant();

        return switch (type) {
            case FLOOD -> new FloodIncident(
                    id, userId, title, description, location, status, affectedPeople, severityScore,
                    coverImagePath, createdAt, rs.getDouble("water_level_cm"), rs.getDouble("flooded_area_sqkm")
            );
            case EARTHQUAKE -> new EarthquakeIncident(
                    id, userId, title, description, location, status, affectedPeople, severityScore,
                    coverImagePath, createdAt, rs.getDouble("magnitude"), rs.getDouble("depth_km")
            );
            case WILDFIRE -> new WildfireIncident(
                    id, userId, title, description, location, status, affectedPeople, severityScore,
                    coverImagePath, createdAt, rs.getDouble("wind_speed_kmh"), rs.getInt("hotspot_count")
            );
        };
    }
}
